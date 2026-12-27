package com.originhooks.app.xposed.handlers

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.os.UserHandle
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.util.Log
import com.originhooks.app.R
import io.github.libxposed.api.XposedInterface
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * "Bluetooth devices in island" (ported from ZeroXWare BluetoothIsland + IslandCards.Bluetooth).
 *
 * When a Bluetooth device connects, shows an Origin Island card with the device name and
 * battery percentage for a few seconds. Battery change broadcasts update the card while it is
 * visible, and disconnecting the shown device removes it.
 *
 * Instead of ZeroXWare's OriginOS 7 native StatusBarNotification policy pipeline (which does not
 * exist on OriginOS 5), this posts a synthetic notification directly through
 * `SuperXCapsuleDataController.addAtomIslandElementToShow` using the same `notification.superx.island`
 * bundle format as IslandAllAppsHook. This works on both OriginOS 5 and OriginOS 6.
 *
 * Merged into "Origin Island System Events": this class is owned by [IslandSystemEventsHook]
 * and gated by both the `island_system_events` feature toggle and the per-event
 * `island_sys_bluetooth` switch. It is no longer a standalone feature.
 */
class IslandBluetoothHook(
    private val module: XposedInterface,
    private val enabledProvider: () -> Boolean,
) {
    @Volatile private var enabled: Boolean = false
    @Volatile private var appContext: Context? = null
    @Volatile private var controllerRef: WeakReference<Any>? = null
    @Volatile private var controllerCls: Class<*>? = null
    @Volatile private var pluginCl: ClassLoader? = null
    @Volatile private var showingAddress: String? = null
    @Volatile private var cardPosted: Boolean = false
    @Volatile private var pendingCard: CardData? = null

    private val installed = Collections.synchronizedSet(
        Collections.newSetFromMap(WeakHashMap<ClassLoader, Boolean>()),
    )
    private val receiverRegistered = AtomicBoolean(false)
    private val nodeSeq = AtomicInteger(8100)
    private val linkedAt = ConcurrentHashMap<String, Long>()
    private val pendingShows = ConcurrentHashMap<String, Runnable>()
    private val mainHandler = Handler(Looper.getMainLooper())

    private data class CardData(val address: String, val name: String, val level: Int)

    private val hideRunnable = Runnable {
        showingAddress = null
        cardPosted = false
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            reloadConfig()
            val action = intent.action ?: return
            val device = runCatching {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            }.getOrNull() ?: return
            val address = runCatching { device.address }.getOrNull() ?: return
            when (action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val last = linkedAt[address]
                    val now = SystemClock.uptimeMillis()
                    if (last != null && now - last < AGAIN_MS) return
                    linkedAt[address] = now
                    val runnable = Runnable {
                        pendingShows.remove(address)
                        onDeviceConnected(device, address)
                    }
                    pendingShows.remove(address)?.let { mainHandler.removeCallbacks(it) }
                    pendingShows[address] = runnable
                    mainHandler.postDelayed(runnable, CONNECT_SETTLE_MS)
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    pendingShows.remove(address)?.let { mainHandler.removeCallbacks(it) }
                    if (showingAddress == address) {
                        removeCard()
                        showingAddress = null
                        cardPosted = false
                        pendingCard = null
                    }
                }
                ACTION_BATTERY_LEVEL_CHANGED -> {
                    val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
                    if (level in 0..100 && showingAddress == address && pendingCard != null) {
                        val current = pendingCard ?: return
                        val updated = current.copy(level = level)
                        pendingCard = updated
                        showCard(updated, retry = 0)
                    }
                }
            }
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
            return
        }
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
            module.log(Log.INFO, TAG, "IslandBluetooth hook installed ($hooked hooks)")
            resolveContext()?.let {
                appContext = it
                scheduleStartReceiver(it)
            }
            findControllerFromDependency()
        }
    }

    fun onRemotePrefsChanged() {
        reloadConfig()
        if (!enabled) {
            mainHandler.post { clearAll() }
        }
    }

    fun cleanupForHotReload() {
        enabled = false
        runCatching { clearAll() }
        mainHandler.removeCallbacksAndMessages(null)
        appContext?.let { ctx ->
            if (receiverRegistered.compareAndSet(true, false)) {
                runCatching { ctx.unregisterReceiver(receiver) }
            }
        }
        controllerRef = null
    }

    private fun reloadConfig() {
        enabled = runCatching { enabledProvider() }.getOrDefault(false)
    }

    private fun clearAll() {
        pendingCard = null
        if (showingAddress != null || cardPosted) {
            removeCard()
        }
        showingAddress = null
        cardPosted = false
        mainHandler.removeCallbacks(hideRunnable)
    }

    private fun captureController(instance: Any?, context: Context?) {
        if (instance != null) controllerRef = WeakReference(instance)
        if (context != null) {
            appContext = runCatching { context.applicationContext ?: context }.getOrNull() ?: context
        } else if (appContext == null) {
            resolveContext()?.let { appContext = it }
        }
        appContext?.let { scheduleStartReceiver(it) }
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

    private fun scheduleStartReceiver(context: Context) {
        if (receiverRegistered.get()) return
        val app = context.applicationContext ?: context
        mainHandler.post {
            if (!receiverRegistered.compareAndSet(false, true)) return@post
            runCatching {
                val filter = IntentFilter().apply {
                    addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                    addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                    addAction(ACTION_BATTERY_LEVEL_CHANGED)
                }
                @Suppress("DEPRECATION")
                app.registerReceiver(receiver, filter, null, mainHandler, Context.RECEIVER_EXPORTED)
                module.log(Log.INFO, TAG, "Bluetooth receiver registered")
            }.onFailure {
                receiverRegistered.set(false)
                module.log(Log.WARN, TAG, "RECEIVER_ERROR ${it.message}")
            }
        }
    }

    private fun onDeviceConnected(device: BluetoothDevice, address: String) {
        reloadConfig()
        if (!enabled) return
        val name = runCatching { device.alias }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: address
        val level = runCatching {
            device.javaClass.getMethod("getBatteryLevel").invoke(device) as? Int
        }.getOrNull() ?: -1
        val data = CardData(address, name, level)
        pendingCard = data
        showingAddress = address
        showCard(data, retry = 0)
    }

    private fun showCard(data: CardData, retry: Int) {
        if (!enabled) {
            pendingCard = null
            return
        }
        val controller = controllerRef?.get() ?: findControllerFromDependency()
        val context = appContext ?: resolveContext()?.also { appContext = it }
        if (controller == null || context == null) {
            if (retry < MAX_RETRY && pendingCard == data) {
                mainHandler.postDelayed({
                    if (enabled && pendingCard == data) showCard(data, retry + 1)
                }, RETRY_MS)
            }
            return
        }
        runCatching {
            val sbn = buildCard(context, data)
            invokeAddAtomIsland(controller, sbn)
            cardPosted = true
            mainHandler.removeCallbacks(hideRunnable)
            mainHandler.postDelayed(hideRunnable, SHOWN_MS + HIDE_GRACE_MS)
            module.log(Log.INFO, TAG, "Showed Bluetooth card for ${data.name}")
        }.onFailure {
            module.log(Log.WARN, TAG, "SHOW_ERROR ${it.message}")
            if (retry < MAX_RETRY && pendingCard == data) {
                mainHandler.postDelayed({
                    if (enabled && pendingCard == data) showCard(data, retry + 1)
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

    private fun buildCard(context: Context, data: CardData): StatusBarNotification {
        val icon = Icon.createWithResource(MODULE_PACKAGE, R.drawable.ic_island_bluetooth)
        val title = formatTitle(data)
        val right = formatRight(data)
        val click = runCatching {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            PendingIntent.getActivity(
                context,
                CARD_ID,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }.getOrNull()

        val leftInfo = Bundle().apply {
            putParcelable("island.superx.leftInfo.icon", icon)
        }
        val rightInfo = Bundle().apply {
            putCharSequence("island.superx.rightInfo.content", right)
        }
        val island = Bundle().apply {
            putInt("island.superx.leftTemplate", 1)
            putInt("island.superx.rightTemplate", 4)
            putParcelable("island.superx.leftInfo", leftInfo)
            putParcelable("island.superx.rightInfo", rightInfo)
            if (click != null) {
                putParcelable("island.superx.clickResp", click)
                putInt("island.superx.islandClick", 1)
            }
            putBoolean("island.superx.forceShow", true)
            putInt("island.superx.showTime", SHOW_TIME_SEC)
            putInt("island.superx.islandType", 1)
            putString("island.superx.business", BUSINESS_NAME)
        }
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(right)
            .setContentIntent(click)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setShortCriticalText(title)
            .build()
        val extras = notification.extras
        extras.putParcelable(KEY_SUPERX_ISLAND, island)
        extras.putInt(KEY_SUPERX_DISPLAYS, DISPLAYS_ISLAND_AND_STATUSBAR)
        extras.putInt(KEY_SUPERX_NEW_NODE, nodeSeq.incrementAndGet())
        return createSbn(context, notification)
    }

    private fun buildRemoval(context: Context): StatusBarNotification {
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(Icon.createWithResource(MODULE_PACKAGE, R.drawable.ic_island_bluetooth))
            .build()
        val extras = notification.extras
        extras.putParcelable(KEY_SUPERX_ISLAND, Bundle())
        extras.putInt(KEY_SUPERX_DISPLAYS, 0)
        extras.putInt(KEY_SUPERX_NEW_NODE, nodeSeq.incrementAndGet())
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

    private fun formatTitle(data: CardData): String {
        return truncate(data.name, 24) ?: MODULE_PACKAGE
    }

    private fun formatRight(data: CardData): String {
        val name = truncate(data.name, 16) ?: ""
        val hasLevel = data.level in 0..100
        return if (hasLevel) {
            if (name.isEmpty()) "${data.level}%" else "$name · ${data.level}%"
        } else {
            if (name.isEmpty()) "Connected" else name
        }
    }

    private fun truncate(value: String, max: Int): String? {
        val clean = value.trim()
        if (clean.isEmpty()) return null
        return if (clean.length <= max) clean else clean.substring(0, max - 1) + "…"
    }

    companion object {
        private const val TAG = "OriginHooks/IslandBluetooth"
        private const val CLASS_SUPERX_CAPSULE_CONTROLLER =
            "com.vivo.systemuiplugin.superx.statusbar.SuperXCapsuleDataController"
        private const val ACTION_BATTERY_LEVEL_CHANGED =
            "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
        private const val MODULE_PACKAGE = "io.github.doctor1911.originhooks"
        private const val CHANNEL_ID = "originhooks_island"
        private const val CARD_TAG = "originhooks_bluetooth"
        private const val CARD_ID = 20290
        private const val KEY_SUPERX_ISLAND = "notification.superx.island"
        private const val KEY_SUPERX_DISPLAYS = "notification.superx.displays"
        private const val KEY_SUPERX_NEW_NODE = "notification.superx.newNode"
        private const val DISPLAYS_ISLAND_AND_STATUSBAR = 272
        private const val BUSINESS_NAME = "ORIGINHOOKS_BLUETOOTH"
        private const val SHOW_TIME_SEC = 5
        private const val SHOWN_MS = 5000L
        private const val HIDE_GRACE_MS = 500L
        private const val CONNECT_SETTLE_MS = 1200L
        private const val AGAIN_MS = 15000L
        private const val RETRY_MS = 400L
        private const val MAX_RETRY = 20
    }
}
