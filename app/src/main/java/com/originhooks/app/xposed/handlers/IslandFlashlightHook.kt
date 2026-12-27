package com.originhooks.app.xposed.handlers

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.graphics.drawable.Icon
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.originhooks.app.R
import io.github.libxposed.api.XposedInterface
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * "Flashlight card in Origin Island" (ported from ZeroXWare Torch + IslandCards + TorchCard).
 *
 * When the flashlight is turned on, shows a persistent Origin Island card ("Фонарик") with a
 * "Выкл." capsule button that turns the torch off. Tapping the island expands a custom torch
 * card: tap the glyph to toggle, drag vertically for brightness/reach, drag horizontally for
 * the beam angle.
 *
 * Like IslandBluetoothHook, the card is posted as a synthetic StatusBarNotification through
 * `SuperXCapsuleDataController.addAtomIslandElementToShow` (works on OriginOS 5/6). The
 * expanded view is replaced in `CapsuleContentView.setContentView` with TorchCardView.
 *
 * Merged into "Origin Island System Events": this class is owned by [IslandSystemEventsHook]
 * and gated by both the `island_system_events` feature toggle and the per-event
 * `island_sys_flashlight` switch. It is no longer a standalone feature.
 */
class IslandFlashlightHook(
    private val module: XposedInterface,
    private val enabledProvider: () -> Boolean,
) {
    @Volatile private var enabled: Boolean = false
    @Volatile private var appContext: Context? = null
    @Volatile private var controllerRef: WeakReference<Any>? = null
    @Volatile private var controllerCls: Class<*>? = null
    @Volatile private var pluginCl: ClassLoader? = null
    @Volatile private var torch: FlashlightTorch? = null
    @Volatile private var torchOn: Boolean = false
    @Volatile private var cardPosted: Boolean = false

    private val installed = Collections.synchronizedSet(
        Collections.newSetFromMap(WeakHashMap<ClassLoader, Boolean>()),
    )
    private val receiverRegistered = AtomicBoolean(false)
    private val callbackRegistered = AtomicBoolean(false)
    private val observerRegistered = AtomicBoolean(false)
    private val nodeSeq = AtomicInteger(8200)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val debounceRepost = Runnable { repostIfShown() }

    private val levelObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            scheduleRepost()
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            reloadConfig()
            when (intent.action) {
                ACTION_TORCH_OFF -> {
                    val t = torch ?: return
                    runCatching { t.set(false, 0) }
                }
                ACTION_TORCH_SHOW -> {
                    // Expansion is handled by tapping the island card itself.
                }
            }
        }
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, on: Boolean) {
            val t = torch ?: return
            if (cameraId != t.id) return
            torchOn = on
            mainHandler.post {
                if (on) {
                    if (enabled) postCard(update = cardPosted)
                } else {
                    removeCard()
                }
            }
        }

        override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
            val t = torch ?: return
            if (cameraId != t.id) return
            scheduleRepost()
        }
    }

    fun install(classLoader: ClassLoader) {
        if (!installed.add(classLoader)) return
        reloadConfig()
        val capsuleCls = runCatching {
            Class.forName(CLASS_SUPERX_CAPSULE_CONTROLLER, false, classLoader)
        }.getOrNull()
        if (capsuleCls == null) {
            module.log(Log.WARN, TAG, "CLASS_MISSING $CLASS_SUPERX_CAPSULE_CONTROLLER")
        } else {
            controllerCls = capsuleCls
            pluginCl = classLoader
            var hooked = 0
            runCatching {
                for (ctor in capsuleCls.declaredConstructors) {
                    ctor.isAccessible = true
                    module.hook(ctor)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            val res = chain.proceed()
                            val ctx = chain.args.firstOrNull { it is Context } as? Context
                            captureController(chain.thisObject, ctx)
                            res
                        }
                    hooked++
                }
            }.onFailure { module.log(Log.WARN, TAG, "CTOR_HOOK_ERROR ${it.message}") }

            runCatching {
                val method = capsuleCls.getDeclaredMethod(
                    "addAtomIslandElementToShow",
                    StatusBarNotification::class.java,
                )
                method.isAccessible = true
                module.hook(method)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept { chain ->
                        val ctx = runCatching {
                            capsuleCls.getDeclaredField("mContext").apply { isAccessible = true }
                                .get(chain.thisObject) as? Context
                        }.getOrNull()
                        captureController(chain.thisObject, ctx)
                        chain.proceed()
                    }
                hooked++
            }.onFailure { module.log(Log.WARN, TAG, "METHOD_HOOK_ERROR ${it.message}") }

            if (hooked > 0) {
                module.log(Log.INFO, TAG, "IslandFlashlight controller hook installed ($hooked hooks)")
                resolveContext()?.let { ensureStarted(it) }
                findControllerFromDependency()
            }
        }

        // Expanded card replacement (CapsuleContentView lives in SystemUIPlugin).
        val contentCls = runCatching {
            Class.forName(CLASS_CAPSULE_CONTENT_VIEW, false, classLoader)
        }.getOrNull()
        if (contentCls == null) {
            module.log(Log.WARN, TAG, "CLASS_MISSING $CLASS_CAPSULE_CONTENT_VIEW")
            return
        }
        val setContentView = runCatching {
            contentCls.getDeclaredMethod("setContentView", View::class.java)
        }.getOrNull()
        if (setContentView == null) {
            module.log(Log.WARN, TAG, "METHOD_MISSING setContentView(View)")
            return
        }
        runCatching {
            setContentView.isAccessible = true
            module.hook(setContentView)
                .setPriority(Integer.MAX_VALUE)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    val host = chain.thisObject as? View
                    val original = chain.getArg(0) as? View
                    if (host != null && original != null && original !is TorchCardView &&
                        enabled && isExpanded(host)
                    ) {
                        val mentions = mentions(original, TORCH_TITLE)
                        var replacement: View? = null
                        if (mentions) {
                            replacement = shownTorch(host) ?: TorchCardView(host.context)
                        }
                        val lp = host.layoutParams
                        if (lp != null) {
                            val wantedWidth = if (mentions) {
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            } else {
                                ViewGroup.LayoutParams.MATCH_PARENT
                            }
                            if (lp.width != wantedWidth) {
                                lp.width = wantedWidth
                                host.layoutParams = lp
                            }
                        }
                        if (replacement != null) {
                            chain.proceed(arrayOf(replacement))
                        } else {
                            chain.proceed()
                        }
                    } else {
                        chain.proceed()
                    }
                }
            module.log(Log.INFO, TAG, "IslandFlashlight expanded card hook installed")
        }.onFailure { module.log(Log.WARN, TAG, "CONTENT_HOOK_ERROR ${it.message}") }
    }

    fun onRemotePrefsChanged() {
        reloadConfig()
        if (!enabled) {
            mainHandler.post { removeCard() }
        } else {
            mainHandler.post {
                if (torchOn && !cardPosted) postCard(update = false)
            }
        }
    }

    fun cleanupForHotReload() {
        enabled = false
        runCatching { removeCard() }
        cardPosted = false
        mainHandler.removeCallbacksAndMessages(null)
        appContext?.let { ctx ->
            if (receiverRegistered.compareAndSet(true, false)) {
                runCatching { ctx.unregisterReceiver(receiver) }
            }
            if (observerRegistered.compareAndSet(true, false)) {
                runCatching { ctx.contentResolver.unregisterContentObserver(levelObserver) }
            }
        }
        torch?.let { t ->
            if (callbackRegistered.compareAndSet(true, false)) {
                runCatching { t.stopListening(torchCallback) }
            }
        }
        controllerRef = null
    }

    private fun reloadConfig() {
        enabled = runCatching { enabledProvider() }.getOrDefault(false)
    }

    private fun captureController(instance: Any?, context: Context?) {
        if (instance != null) controllerRef = WeakReference(instance)
        val ctx = context ?: resolveContext()
        if (ctx != null) ensureStarted(ctx)
    }

    private fun ensureStarted(context: Context) {
        val app = runCatching { context.applicationContext ?: context }.getOrNull() ?: context
        if (appContext == null) appContext = app
        if (torch == null) {
            val t = runCatching { FlashlightTorch(app) }.getOrNull() ?: return
            if (t.id == null) return
            torch = t
        }
        val t = torch ?: return
        scheduleRegisterReceiver(app)
        scheduleRegisterCallback(t, app)
        scheduleRegisterObserver(t, app)
    }

    @SuppressLint("PrivateApi")
    private fun resolveContext(): Context? {
        pluginCl?.let { cl ->
            runCatching {
                val cuCls = Class.forName("com.vivo.systemuiplugin.common.utils.ContextUtils", false, cl)
                val inst = cuCls.getMethod("getInstance").invoke(null)
                (cuCls.getMethod("getSystemUIContext").invoke(inst) as? Context)?.let { return it }
            }
        }
        return runCatching {
            val at = Class.forName("android.app.ActivityThread")
            (at.getMethod("currentApplication").invoke(null) as? Context)?.applicationContext
        }.getOrNull()
    }

    private fun scheduleRegisterReceiver(context: Context) {
        if (receiverRegistered.get()) return
        val app = context.applicationContext ?: context
        mainHandler.post {
            if (!receiverRegistered.compareAndSet(false, true)) return@post
            runCatching {
                val filter = IntentFilter().apply {
                    addAction(ACTION_TORCH_OFF)
                    addAction(ACTION_TORCH_SHOW)
                }
                @Suppress("DEPRECATION")
                app.registerReceiver(receiver, filter, null, mainHandler, Context.RECEIVER_EXPORTED)
                module.log(Log.INFO, TAG, "Flashlight receiver registered")
            }.onFailure {
                receiverRegistered.set(false)
                module.log(Log.WARN, TAG, "RECEIVER_ERROR ${it.message}")
            }
        }
    }

    private fun scheduleRegisterCallback(t: FlashlightTorch, context: Context) {
        if (callbackRegistered.get()) return
        mainHandler.post {
            if (!callbackRegistered.compareAndSet(false, true)) return@post
            runCatching {
                t.listen(torchCallback, mainHandler)
                module.log(Log.INFO, TAG, "Flashlight torch callback registered (levels=${t.levels}, stepless=${t.stepless})")
            }.onFailure {
                callbackRegistered.set(false)
                module.log(Log.WARN, TAG, "CALLBACK_ERROR ${it.message}")
            }
        }
    }

    private fun scheduleRegisterObserver(t: FlashlightTorch, context: Context) {
        if (observerRegistered.get()) return
        mainHandler.post {
            if (!observerRegistered.compareAndSet(false, true)) return@post
            runCatching {
                val app = context.applicationContext ?: context
                app.contentResolver.registerContentObserver(
                    Settings.Global.getUriFor(t.levelSetting),
                    false,
                    levelObserver,
                )
            }.onFailure {
                observerRegistered.set(false)
                module.log(Log.WARN, TAG, "OBSERVER_ERROR ${it.message}")
            }
        }
    }

    private fun scheduleRepost() {
        mainHandler.removeCallbacks(debounceRepost)
        mainHandler.postDelayed(debounceRepost, LEVEL_SETTLE_MS)
    }

    private fun repostIfShown() {
        reloadConfig()
        if (!enabled || !cardPosted || !torchOn) return
        postCard(update = true)
    }

    private fun postCard(update: Boolean, retry: Int = 0) {
        if (!enabled) return
        val t = torch ?: appContext?.let { ensureStarted(it); torch } ?: return
        val controller = controllerRef?.get() ?: findControllerFromDependency()
        val context = appContext ?: resolveContext()?.also { appContext = it }
        if (controller == null || context == null) {
            if (retry < MAX_RETRY && enabled && torchOn) {
                mainHandler.postDelayed({
                    if (enabled && torchOn) postCard(update, retry + 1)
                }, RETRY_MS)
            }
            return
        }
        runCatching {
            val sbn = buildCard(context, t, update)
            invokeAddAtomIsland(controller, sbn)
            cardPosted = true
        }.onFailure {
            module.log(Log.WARN, TAG, "SHOW_ERROR ${it.message}")
            if (retry < MAX_RETRY && enabled && torchOn) {
                mainHandler.postDelayed({
                    if (enabled && torchOn) postCard(update, retry + 1)
                }, RETRY_MS)
            }
        }
    }

    private fun removeCard() {
        if (!cardPosted) return
        val controller = controllerRef?.get() ?: findControllerFromDependency() ?: return
        val context = appContext ?: resolveContext() ?: return
        runCatching {
            val sbn = buildRemoval(context)
            invokeAddAtomIsland(controller, sbn)
            cardPosted = false
        }.onFailure { module.log(Log.WARN, TAG, "REMOVE_ERROR ${it.message}") }
    }

    private fun findControllerFromDependency(): Any? {
        val cl = pluginCl ?: return null
        return runCatching {
            val cls = controllerCls ?: Class.forName(CLASS_SUPERX_CAPSULE_CONTROLLER, false, cl)
            val ldCls = Class.forName("com.vivo.systemuiplugin.LocalDependency", false, cl)
            val inst = ldCls.getMethod("get", Class::class.java).invoke(null, cls)
            if (inst != null && cls.isInstance(inst)) {
                controllerRef = WeakReference(inst)
                inst
            } else null
        }.getOrNull()
    }

    private fun invokeAddAtomIsland(controller: Any, sbn: StatusBarNotification) {
        val cls = controllerCls ?: controller.javaClass
        val method = cls.getDeclaredMethod("addAtomIslandElementToShow", StatusBarNotification::class.java)
        method.isAccessible = true
        method.invoke(controller, sbn)
    }

    private fun broadcast(context: Context, action: String): PendingIntent {
        val intent = Intent(action).setPackage(context.packageName)
        return PendingIntent.getBroadcast(
            context,
            CARD_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildCard(context: Context, t: FlashlightTorch, update: Boolean): StatusBarNotification {
        val icon = Icon.createWithResource(MODULE_PACKAGE, R.drawable.ic_island_flashlight)
        val off = broadcast(context, ACTION_TORCH_OFF)
        val show = broadcast(context, ACTION_TORCH_SHOW)
        val levels = t.levels
        var level = runCatching {
            Settings.Global.getInt(context.contentResolver, t.levelSetting, levels)
        }.getOrDefault(levels)
        if (t.stepless) level = t.level(level)
        val progress = level.coerceIn(1, levels)

        val baseInfos = Bundle().apply {
            putParcelable("notification.superx.baseInfos.icon", icon)
            putCharSequence("notification.superx.baseInfos.title", TORCH_TITLE)
            putCharSequence("notification.superx.baseInfos.content", TORCH_TITLE)
        }
        val infos = Bundle().apply {
            putString("notification.superx.infos.coreInfo", TORCH_TITLE)
            putString("notification.superx.infos.describe", TORCH_TITLE)
            putParcelable("notification.superx.infos.image", icon)
        }
        val leftInfo = Bundle().apply {
            putParcelable("island.superx.leftInfo.icon", icon)
            putCharSequence("island.superx.leftInfo.content", TORCH_TITLE)
        }
        val rightInfo = Bundle().apply {
            putCharSequence("island.superx.rightInfo.capsuleContent", "Выкл.")
            putInt("island.superx.rightInfo.capsuleBgColor", 0x33ffffff)
            putParcelable("island.superx.rightInfo.clickResp", off)
        }
        val island = Bundle().apply {
            putInt("island.superx.template", 1)
            putInt("island.superx.leftTemplate", 1)
            putInt("island.superx.rightTemplate", 6)
            putParcelable("island.superx.leftInfo", leftInfo)
            putParcelable("island.superx.rightInfo", rightInfo)
            putString("island.superx.scene", "PROGRESS")
            putParcelable("island.superx.clickResp", show)
            putBundle("island.superx.baseInfos", baseInfos)
            putBundle("island.superx.infos", infos)
            putBoolean("island.superx.forceShow", true)
            putInt("island.superx.islandType", 1)
            putString("island.superx.business", BUSINESS_NAME)
        }

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(icon)
            .setContentTitle(TORCH_TITLE)
            .setContentText(TORCH_TITLE)
            .setContentIntent(show)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .build()
        val extras = notification.extras
        extras.putString(Notification.EXTRA_TEMPLATE, PROGRESS_STYLE)
        extras.putInt("progress_style_business_type", 1)
        extras.putString("island.superx.landingInfo", "com.android.systemui")
        extras.putParcelable("island.superx.leftInfo.icon", icon)
        extras.putParcelable(KEY_SUPERX_ISLAND, island)
        extras.putInt(KEY_SUPERX_DISPLAYS, DISPLAYS_ISLAND_AND_STATUSBAR)
        extras.putInt(KEY_SUPERX_NEW_NODE, nodeSeq.incrementAndGet())
        extras.putInt("notification.superx.operation", if (update || cardPosted) 1 else 0)
        extras.putBoolean("notification.superx.showNotify", false)
        extras.putBoolean("notification.superx.islandNotify", true)
        extras.putInt("notification.superx.template", 1)
        extras.putString("notification.superx.scene", "PROGRESS")
        extras.putParcelable("notification.superx.clickResp", show)
        extras.putBundle("notification.superx.baseInfos", baseInfos)
        extras.putBundle("notification.superx.infos", infos)
        return createSbn(context, notification)
    }

    private fun buildRemoval(context: Context): StatusBarNotification {
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(Icon.createWithResource(MODULE_PACKAGE, R.drawable.ic_island_flashlight))
            .build()
        val extras = notification.extras
        extras.putParcelable(KEY_SUPERX_ISLAND, Bundle())
        extras.putInt(KEY_SUPERX_DISPLAYS, 0)
        extras.putInt(KEY_SUPERX_NEW_NODE, nodeSeq.incrementAndGet())
        extras.putInt("notification.superx.operation", 2)
        return createSbn(context, notification)
    }

    private fun createSbn(context: Context, notification: Notification): StatusBarNotification {
        val uid = Process.myUid()
        val ctor = StatusBarNotification::class.java.getDeclaredConstructor(
            String::class.java,
            String::class.java,
            Int::class.javaPrimitiveType,
            String::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Notification::class.java,
            UserHandle::class.java,
            Long::class.javaPrimitiveType,
        )
        ctor.isAccessible = true
        return ctor.newInstance(
            MODULE_PACKAGE,
            MODULE_PACKAGE,
            CARD_ID,
            CARD_TAG,
            uid,
            0,
            0,
            notification,
            UserHandle.getUserHandleForUid(uid),
            System.currentTimeMillis(),
        ) as StatusBarNotification
    }

    private fun isExpanded(view: View): Boolean {
        if (view.id == View.NO_ID) return false
        return runCatching {
            view.resources.getResourceEntryName(view.id) == EXPANDED
        }.getOrDefault(false)
    }

    private fun shownTorch(host: View): TorchCardView? {
        val content = runCatching {
            host.javaClass.getMethod("getContentView").invoke(host)
        }.getOrNull() as? TorchCardView ?: return null
        return if (content.parent === host) content else null
    }

    private fun mentions(view: View, text: String): Boolean {
        val desc = view.contentDescription
        if (desc != null && desc.contains(text, ignoreCase = true)) return true
        if (view is TextView) {
            val value = view.text
            if (value != null && value.contains(text, ignoreCase = true)) return true
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                if (mentions(view.getChildAt(i), text)) return true
            }
        }
        return false
    }

    companion object {
        private const val TAG = "OriginHooks/IslandFlashlight"
        private const val CLASS_SUPERX_CAPSULE_CONTROLLER =
            "com.vivo.systemuiplugin.superx.statusbar.SuperXCapsuleDataController"
        private const val CLASS_CAPSULE_CONTENT_VIEW = "com.vivo.island.view.CapsuleContentView"
        private const val ACTION_TORCH_OFF = "com.android.systemui.action.ZEROXWARE_FLASHLIGHT_OFF"
        private const val ACTION_TORCH_SHOW = "com.android.systemui.action.ZEROXWARE_FLASHLIGHT_SHOW"
        private const val MODULE_PACKAGE = "io.github.doctor1911.originhooks"
        private const val CHANNEL_ID = "zeroxware_flashlight"
        private const val CARD_TAG = "zeroxware_flashlight"
        private const val CARD_ID = 20297
        private const val TORCH_TITLE = "Фонарик"
        private const val EXPANDED = "cap_expanded"
        private const val PROGRESS_STYLE = "android.app.Notification\$ProgressStyle"
        private const val KEY_SUPERX_ISLAND = "notification.superx.island"
        private const val KEY_SUPERX_DISPLAYS = "notification.superx.displays"
        private const val KEY_SUPERX_NEW_NODE = "notification.superx.newNode"
        private const val DISPLAYS_ISLAND_AND_STATUSBAR = 272
        private const val BUSINESS_NAME = "ORIGINHOOKS_FLASHLIGHT"
        private const val LEVEL_SETTLE_MS = 150L
        private const val RETRY_MS = 400L
        private const val MAX_RETRY = 20
    }
}
