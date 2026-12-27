package com.originhooks.app.xposed.handlers

import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.Application
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Icon
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import com.originhooks.app.data.HookPreferences
import com.originhooks.app.model.FeatureRegistry
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Field
import java.util.Collections
import java.util.Locale
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * System Events on Atomic Island (`com.android.systemui` + `com.vivo.systemuiplugin`,
 * Dual OriginOS 5 + OriginOS 6 + OriginOS 7).
 *
 * Adapted from NeOrigin's `SystemEventsIslandHook` (https://github.com/NeFaniZzz/NeOrigin,
 * Copyright (c) 2026 NeFaniZzz — NeOrigin Non-Commercial License).
 *
 * Displays live Atomic Island capsules for:
 * - Charging & FlashCharge status (progress ring + charge type)
 * - Bluetooth / TWS earphone connection + battery percentage (ZeroXWare rich card,
 *   merged from the former standalone "Bluetooth devices in island" feature)
 * - Flashlight active card with Off capsule + expandable brightness/angle card
 *   (ZeroXWare TorchCard, merged from the former standalone "Flashlight card in island" feature)
 * - Privacy indicator when Microphone or Camera is in active use (`AppOpsManager`)
 *
 * Uses cross-version SuperX templates (`leftTemplate=1`, `rightTemplate=2/4`) verified on both
 * OriginOS 5 and OriginOS 6, and cleans up all receivers, AppOps watchers, and handlers on Hot Reload.
 */
class IslandSystemEventsHook(
    private val module: XposedInterface,
    private val prefsProvider: () -> SharedPreferences?,
) : IslandSystemEventsCompat {
    private val enabledKey = HookPreferences.featureEnabledKey(FeatureRegistry.FEATURE_ISLAND_SYSTEM_EVENTS)

    @Volatile private var enabled: Boolean = false
    @Volatile private var chargingEnabled: Boolean = true
    @Volatile private var bluetoothEnabled: Boolean = true
    @Volatile private var flashlightEnabled: Boolean = true
    @Volatile private var privacyEnabled: Boolean = true

    @Volatile private var context: Context? = null
    @Volatile private var notifManager: NotificationManager? = null
    @Volatile private var micActive: Boolean = false
    @Volatile private var camActive: Boolean = false
    @Volatile private var lastPluggedState: Int = -1
    @Volatile private var unlockGraceUntil: Long = 0L
    @Volatile private var camSuppressedUntilInactive: Boolean = false

    // Merged ZeroXWare components, gated by this feature + their per-event toggle.
    private val flashlightHook = IslandFlashlightHook(module) { enabled && flashlightEnabled }
    private val bluetoothHook = IslandBluetoothHook(module) { enabled && bluetoothEnabled }

    private var registeredReceiver: BroadcastReceiver? = null
    private var privacyListener: AppOpsManager.OnOpActiveChangedListener? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val nodeSeq = AtomicInteger(10_000)

    private val cancelChargingRunnable = Runnable {
        cancelSysNotif(NOTIF_ID_CHARGING)
    }
    private val privacyRefreshRunnable = Runnable { refreshPrivacyIsland() }
    private var pendingChargingIntent: Intent? = null
    private val delayedChargingRunnable = Runnable {
        val ctx = ensureContext() ?: return@Runnable
        val intent = pendingChargingIntent ?: runCatching {
            ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull() ?: return@Runnable
        if (enabled && chargingEnabled) {
            showChargingIsland(ctx, intent)
        }
    }

    @SuppressLint("PrivateApi")
    override fun installSystemUi(cl: ClassLoader, isPrimaryProcess: Boolean) {
        activeInstance = this
        reloadConfig()

        if (isPrimaryProcess) {
            hookApplicationOnCreate()
            ensureContext()
            hookPrivacyClasses(cl)
        }
        flashlightHook.install(cl)
        bluetoothHook.install(cl)
    }

    override fun installPlugin(cl: ClassLoader) {
        activeInstance = this
        reloadConfig()
        hookPrivacyClasses(cl)
        flashlightHook.install(cl)
        bluetoothHook.install(cl)
    }

    override fun onRemotePrefsChanged(key: String?) {
        if (key != null &&
            key != enabledKey &&
            key != HookPreferences.LEGACY_FEATURE_ISLAND_FLASHLIGHT &&
            key != HookPreferences.LEGACY_FEATURE_ISLAND_BLUETOOTH &&
            key != HookPreferences.KEY_ISLAND_SYS_CHARGING &&
            key != HookPreferences.KEY_ISLAND_SYS_BLUETOOTH &&
            key != HookPreferences.KEY_ISLAND_SYS_FLASHLIGHT &&
            key != HookPreferences.KEY_ISLAND_SYS_PRIVACY
        ) {
            return
        }
        val wasChargingActive = enabled && chargingEnabled
        reloadConfig()
        flashlightHook.onRemotePrefsChanged()
        bluetoothHook.onRemotePrefsChanged()
        if (!enabled || !chargingEnabled) {
            pendingChargingIntent = null
            mainHandler.removeCallbacks(delayedChargingRunnable)
            cancelSysNotif(NOTIF_ID_CHARGING)
        }
        refreshPrivacyIsland()
        if (!wasChargingActive && enabled && chargingEnabled) {
            val ctx = ensureContext()
            if (ctx != null) {
                val sticky = runCatching {
                    ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                }.getOrNull()
                val plugged = sticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
                if (plugged > 0 && sticky != null) {
                    showChargingIsland(ctx, sticky)
                }
            }
        }
    }

    override fun cleanupForHotReload() {
        enabled = false
        pendingChargingIntent = null
        mainHandler.removeCallbacksAndMessages(null)
        unlockGraceUntil = 0L
        camSuppressedUntilInactive = false
        val ctx = context
        registeredReceiver?.let { r ->
            runCatching { ctx?.unregisterReceiver(r) }
        }
        registeredReceiver = null
        privacyListener?.let { listener ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching {
                    val appOps = ctx?.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                    appOps?.stopWatchingActive(listener)
                }
            }
        }
        privacyListener = null
        flashlightHook.cleanupForHotReload()
        bluetoothHook.cleanupForHotReload()
        if (activeInstance === this) {
            activeInstance = null
        }
    }

    @SuppressLint("PrivateApi")
    private fun ensureContext(): Context? {
        context?.let { return it }
        val app = runCatching {
            val at = Class.forName("android.app.ActivityThread")
            at.getMethod("currentApplication").invoke(null) as? Application
        }.getOrNull()
        if (app != null) {
            initContext(app)
        }
        return context
    }

    private fun reloadConfig() {
        val prefs = runCatching { prefsProvider() }.getOrNull() ?: return
        val legacyFlashlight = runCatching {
            prefs.getBoolean(HookPreferences.LEGACY_FEATURE_ISLAND_FLASHLIGHT, false)
        }.getOrDefault(false)
        val legacyBluetooth = runCatching {
            prefs.getBoolean(HookPreferences.LEGACY_FEATURE_ISLAND_BLUETOOTH, false)
        }.getOrDefault(false)
        enabled = runCatching { prefs.getBoolean(enabledKey, false) }.getOrDefault(false) ||
            legacyFlashlight || legacyBluetooth
        chargingEnabled = runCatching { prefs.getBoolean(HookPreferences.KEY_ISLAND_SYS_CHARGING, true) }.getOrDefault(true)
        bluetoothEnabled = runCatching { prefs.getBoolean(HookPreferences.KEY_ISLAND_SYS_BLUETOOTH, true) }.getOrDefault(true) ||
            legacyBluetooth
        flashlightEnabled = runCatching { prefs.getBoolean(HookPreferences.KEY_ISLAND_SYS_FLASHLIGHT, true) }.getOrDefault(true) ||
            legacyFlashlight
        privacyEnabled = runCatching { prefs.getBoolean(HookPreferences.KEY_ISLAND_SYS_PRIVACY, true) }.getOrDefault(true)
    }

    private fun hookApplicationOnCreate() {
        if (!hookedAppOnCreate.add(Application::class.java)) return
        runCatching {
            val m = Application::class.java.getDeclaredMethod("onCreate").apply { isAccessible = true }
            module.hook(m)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    val res = chain.proceed()
                    (chain.thisObject as? Application)?.let { activeInstance?.initContext(it) }
                    res
                }
        }
    }

    @Synchronized
    private fun initContext(ctx: Context?) {
        if (ctx == null || context != null) return
        val appCtx = ctx.applicationContext ?: ctx
        context = appCtx
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notifManager = nm
        if (nm != null) {
            runCatching {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "OriginHooks Island Events",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    enableVibration(false)
                    setSound(null, null)
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
        }
        registerReceivers(appCtx)
        registerPrivacyWatcher(appCtx)
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun registerReceivers(appCtx: Context) {
        if (registeredReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                if (!enabled) return
                when (action) {
                    Intent.ACTION_POWER_CONNECTED -> {
                        if (chargingEnabled) {
                            val sticky = runCatching {
                                appCtx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                            }.getOrNull()
                            scheduleChargingIsland(sticky ?: intent)
                        }
                    }
                    Intent.ACTION_POWER_DISCONNECTED -> {
                        pendingChargingIntent = null
                        mainHandler.removeCallbacks(delayedChargingRunnable)
                        mainHandler.removeCallbacks(cancelChargingRunnable)
                        cancelSysNotif(NOTIF_ID_CHARGING)
                        lastPluggedState = 0
                    }
                    Intent.ACTION_BATTERY_CHANGED -> {
                        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                        if (plugged == 0 && lastPluggedState > 0) {
                            pendingChargingIntent = null
                            mainHandler.removeCallbacks(delayedChargingRunnable)
                            mainHandler.removeCallbacks(cancelChargingRunnable)
                            cancelSysNotif(NOTIF_ID_CHARGING)
                        } else if (plugged > 0 && lastPluggedState == 0 && chargingEnabled) {
                            scheduleChargingIsland(intent)
                        }
                        lastPluggedState = plugged
                    }
                    Intent.ACTION_SCREEN_OFF -> {
                        unlockGraceUntil = 0L
                        refreshPrivacyIsland()
                    }
                    Intent.ACTION_SCREEN_ON -> refreshPrivacyIsland()
                    Intent.ACTION_USER_PRESENT -> {
                        unlockGraceUntil = SystemClock.uptimeMillis() + UNLOCK_CAMERA_GRACE_MS
                        refreshPrivacyIsland()
                    }
                }
            }
        }
        // Seed initial plugged state from sticky battery broadcast so unplug -> plug always triggers
        lastPluggedState = runCatching {
            appCtx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        }.getOrDefault(0)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appCtx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                appCtx.registerReceiver(receiver, filter)
            }
            registeredReceiver = receiver
            module.log(Log.INFO, TAG, "Registered Island System Events receivers")
        }.onFailure { err ->
            module.log(Log.WARN, TAG, "Failed registering receivers: ${err.message}")
        }
    }

    private fun scheduleChargingIsland(intent: Intent) {
        pendingChargingIntent = intent
        mainHandler.removeCallbacks(delayedChargingRunnable)
        // Delay 550ms so our timestamp wins over Vivo's native battery_charging bolt flash
        mainHandler.postDelayed(delayedChargingRunnable, 550L)
    }

    private fun registerPrivacyWatcher(appCtx: Context) {
        if (privacyListener != null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val appOps = appCtx.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return
        val listener = AppOpsManager.OnOpActiveChangedListener { op, _, _, active ->
            when (op) {
                "android:record_audio",
                "android:phone_call_microphone",
                "android:receive_ambient_trigger_audio" -> micActive = active
                "android:camera",
                "android:phone_call_camera" -> camActive = active
            }
            mainHandler.post { refreshPrivacyIsland() }
        }
        val ops = arrayOf(
            "android:record_audio",
            "android:camera",
            "android:phone_call_microphone",
            "android:phone_call_camera",
        )
        runCatching {
            appOps.startWatchingActive(ops, appCtx.mainExecutor, listener)
            privacyListener = listener
            module.log(Log.INFO, TAG, "Registered AppOps mic/camera privacy watcher")
        }.onFailure {
            // Fallback to core 2 ops if OEM rejects phone_call ops
            runCatching {
                appOps.startWatchingActive(
                    arrayOf("android:record_audio", "android:camera"),
                    appCtx.mainExecutor,
                    listener,
                )
                privacyListener = listener
                module.log(Log.INFO, TAG, "Registered AppOps mic/camera privacy watcher (core ops)")
            }.onFailure { err ->
                module.log(Log.WARN, TAG, "Failed registering privacy watcher: ${err.message}")
            }
        }
    }

    private fun hookPrivacyClasses(cl: ClassLoader) {
        for (name in PRIVACY_CONTROLLER_CLASSES) {
            val cls = runCatching { Class.forName(name, false, cl) }.getOrNull() ?: continue
            if (!hookedPrivacyClasses.add(cls)) continue
            val methods = cls.declaredMethods.filter {
                it.name == "updateListAndNotifyChanges" ||
                    it.name == "notifyChanges" ||
                    it.name == "setPrivacyList"
            }
            for (m in methods) {
                runCatching {
                    m.isAccessible = true
                    module.hook(m)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            val res = chain.proceed()
                            val inst = activeInstance ?: return@intercept res
                            val controller = chain.thisObject ?: return@intercept res
                            inst.handlePrivacyControllerUpdate(controller)
                            res
                        }
                }
            }
            if (methods.isNotEmpty()) {
                module.log(Log.INFO, TAG, "Hooked PrivacyItemController: ${cls.name}")
            }
        }
    }

    private fun handlePrivacyControllerUpdate(controller: Any) {
        ensureContext()
        if (!enabled || !privacyEnabled) {
            refreshPrivacyIsland()
            return
        }
        runCatching {
            val listObj = (findField(controller.javaClass, "privacyList")?.get(controller)
                ?: controller.javaClass.methods.firstOrNull {
                    it.name == "getPrivacyList" && it.parameterCount == 0
                }?.invoke(controller)) as? Collection<*> ?: return

            var hasMic = false
            var hasCam = false
            for (item in listObj) {
                if (item == null) continue
                val typeObj = item.javaClass.methods.firstOrNull {
                    it.name == "getPrivacyType" && it.parameterCount == 0
                }?.invoke(item) ?: findField(item.javaClass, "privacyType")?.get(item) ?: continue
                val typeName = typeObj.toString().uppercase(Locale.ROOT)
                if (typeName.contains("CAMERA")) hasCam = true
                if (typeName.contains("MICROPHONE")) hasMic = true
            }
            if (hasMic != micActive || hasCam != camActive) {
                micActive = hasMic
                camActive = hasCam
                mainHandler.post { refreshPrivacyIsland() }
            }
        }
    }

    private fun showChargingIsland(ctx: Context, intent: Intent) {
        ensureContext()
        val nm = notifManager ?: return
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100) / scale).coerceIn(0, 100) else 50
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val (title, color) = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "FlashCharge $pct%" to Color.parseColor("#00E5FF")
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "${localizedWireless()} $pct%" to Color.parseColor("#7C4DFF")
            else -> "${localizedCharging()} $pct%" to Color.parseColor("#00E676")
        }
        val icon = createColorCircleIcon(color, "⚡")
        val leftInfo = Bundle().apply {
            if (icon != null) putParcelable("island.superx.leftInfo.icon", icon)
            putInt("island.superx.leftInfo.generatingStatus", 0)
        }
        val rightInfo = Bundle().apply {
            putInt("island.superx.rightInfo.progressValue", pct)
            putString("island.superx.rightInfo.progressContent", "$pct%")
            putInt("island.superx.rightInfo.progressColor", color)
            putInt("island.superx.rightInfo.progressBgColor", 0x33FFFFFF)
            putInt("island.superx.rightInfo.progressState", 1)
        }
        val islandBundle = Bundle().apply {
            putInt("island.superx.leftTemplate", 1)
            putInt("island.superx.rightTemplate", 2)
            putParcelable("island.superx.leftInfo", leftInfo)
            putParcelable("island.superx.rightInfo", rightInfo)
            putBoolean("island.superx.permanent", false)
            putBoolean("island.superx.forceShow", true)
            putInt("island.superx.showTime", 5)
            putInt("island.superx.priority", 2)
            putInt("island.superx.islandType", 0)
            putInt("island.superx.islandShowType", 2)
            putString("island.superx.business", "BUSINESS_SYSTEM_ICON")
        }
        val notif = Notification.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle(title)
            .setContentText("$pct%")
            .setAutoCancel(true)
            .build().apply {
                extras.putInt("notification.superx.operation", 0)
                extras.putBoolean("notification.superx.islandNotify", true)
                extras.putParcelable("notification.superx.island", islandBundle)
                extras.putInt("notification.superx.displays", 272)
                extras.putInt("notification.superx.newNode", nodeSeq.incrementAndGet())
                extras.putBoolean("originhooks.synthetic.island", true)
            }
        runCatching { nm.notify(NOTIF_TAG, NOTIF_ID_CHARGING, notif) }
        mainHandler.removeCallbacks(cancelChargingRunnable)
        mainHandler.postDelayed(cancelChargingRunnable, 5500L)
    }

    private fun refreshPrivacyIsland() {
        mainHandler.removeCallbacks(privacyRefreshRunnable)
        if (!enabled || !privacyEnabled) {
            hidePrivacyIsland()
            return
        }
        if (!camActive) {
            camSuppressedUntilInactive = false
        } else if (cameraLockedNow()) {
            camSuppressedUntilInactive = true
        }
        val camSuppressed = camActive && (camSuppressedUntilInactive || cameraLockedOrGraceNow())
        if (camSuppressed && isKeyguardLockedNow().not()) {
            val remaining = unlockGraceUntil - SystemClock.uptimeMillis()
            if (remaining > 0L) {
                mainHandler.postDelayed(privacyRefreshRunnable, remaining + 50L)
            }
        }
        val showMic = micActive
        val showCam = camActive && !camSuppressed
        if (!showMic && !showCam) {
            hidePrivacyIsland()
        } else {
            showPrivacyIsland(showMic, showCam)
        }
    }

    private fun isKeyguardLockedNow(): Boolean = runCatching {
        (context ?: ensureContext())?.getSystemService(KeyguardManager::class.java)
            ?.isKeyguardLocked == true
    }.getOrDefault(false)

    private fun cameraLockedNow(): Boolean {
        if (isKeyguardLockedNow()) return true
        val ctx = context ?: ensureContext()
        val interactive = runCatching {
            ctx?.getSystemService(PowerManager::class.java)?.isInteractive ?: true
        }.getOrDefault(true)
        return !interactive
    }

    private fun cameraLockedOrGraceNow(): Boolean =
        cameraLockedNow() || SystemClock.uptimeMillis() < unlockGraceUntil

    private fun showPrivacyIsland(mic: Boolean, cam: Boolean) {
        val ctx = ensureContext() ?: return
        val nm = notifManager ?: return
        val emoji = if (cam) "📷" else "🎤"
        val label = localizedPrivacy(mic, cam)
        val icon = createColorCircleIcon(Color.parseColor("#34C759"), emoji)
        val leftInfo = Bundle().apply {
            if (icon != null) putParcelable("island.superx.leftInfo.icon", icon)
        }
        val rightInfo = Bundle().apply {
            putCharSequence("island.superx.rightInfo.content", label)
        }
        val islandBundle = Bundle().apply {
            putInt("island.superx.leftTemplate", 1)
            putInt("island.superx.rightTemplate", 4)
            putParcelable("island.superx.leftInfo", leftInfo)
            putParcelable("island.superx.rightInfo", rightInfo)
            putBoolean("island.superx.permanent", true)
            // forceShow = true is REQUIRED so the indicator also renders in fullscreen apps like Camera!
            putBoolean("island.superx.forceShow", true)
            putInt("island.superx.priority", 3)
            putInt("island.superx.islandType", 0)
            putInt("island.superx.islandShowType", 2)
            putString("island.superx.business", "BUSINESS_SYSTEM_ICON")
        }
        val notif = Notification.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle(label)
            .setContentText(label)
            .setOngoing(true)
            .build().apply {
                extras.putInt("notification.superx.operation", 0)
                extras.putBoolean("notification.superx.islandNotify", true)
                extras.putParcelable("notification.superx.island", islandBundle)
                extras.putInt("notification.superx.displays", 272)
                extras.putInt("notification.superx.newNode", nodeSeq.incrementAndGet())
                extras.putBoolean("originhooks.synthetic.island", true)
            }
        runCatching { nm.notify(NOTIF_TAG, NOTIF_ID_PRIVACY, notif) }
    }

    private fun hidePrivacyIsland() {
        cancelSysNotif(NOTIF_ID_PRIVACY)
    }

    private fun cancelSysNotif(id: Int) {
        val nm = notifManager ?: return
        runCatching { nm.cancel("VIVO_SUPERX_TAG", id) }
        runCatching { nm.cancel(NOTIF_TAG, id) }
        runCatching { nm.cancel(id) }
    }

    private fun createColorCircleIcon(bgColor: Int, glyph: String): Icon? = runCatching {
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.5f, bgPaint)
        val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 46f
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
        }
        val fm = txtPaint.fontMetrics
        canvas.drawText(glyph, size * 0.5f, size * 0.5f - (fm.top + fm.bottom) * 0.5f, txtPaint)
        Icon.createWithBitmap(bmp)
    }.getOrNull()

    private fun findField(cls: Class<*>, name: String): Field? {
        var cur: Class<*>? = cls
        while (cur != null) {
            runCatching { return cur.getDeclaredField(name).apply { isAccessible = true } }
            cur = cur.superclass
        }
        return null
    }

    private fun isVi(): Boolean = Locale.getDefault().language.equals("vi", ignoreCase = true)

    private fun localizedCharging(): String = if (isVi()) "Đang sạc" else "Charging"
    private fun localizedWireless(): String = if (isVi()) "Sạc không dây" else "Wireless"
    private fun localizedPrivacy(mic: Boolean, cam: Boolean): String = when {
        mic && cam -> if (isVi()) "Mic & Camera" else "Mic & Cam"
        cam -> if (isVi()) "Camera đang bật" else "Camera active"
        else -> if (isVi()) "Micro đang bật" else "Mic active"
    }

    companion object {
        private const val TAG = "OriginHooks/IslandSysEvents"
        private const val CHANNEL_ID = "originhooks_island_sys_events"
        private const val NOTIF_TAG = "originhooks_sys_island"
        private const val NOTIF_ID_CHARGING = 9802
        private const val NOTIF_ID_PRIVACY = 9805
        private const val UNLOCK_CAMERA_GRACE_MS = 1500L

        private val PRIVACY_CONTROLLER_CLASSES = arrayOf(
            "com.android.systemui.privacy.PrivacyItemController",
        )

        @Volatile private var activeInstance: IslandSystemEventsHook? = null
        private val hookedAppOnCreate: MutableSet<Class<*>> =
            Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))
        private val hookedPrivacyClasses: MutableSet<Class<*>> =
            Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))
    }
}
