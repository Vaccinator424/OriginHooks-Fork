package com.originhooks.app.xposed.handlers

import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Binder
import android.os.DeadObjectException
import android.os.IBinder
import android.util.Log
import android.view.View
import android.view.ViewTreeObserver
import android.view.ViewGroup
import android.widget.TextView
import com.originhooks.app.data.HookPreferences
import com.originhooks.app.model.FeatureRegistry
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.reflect.Field
import java.lang.reflect.InvocationTargetException
import java.util.Collections
import java.util.Locale
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

/**
 * "Soft restart slider in power menu" (ported from ZeroXWare SoftRebootSlide).
 *
 * Repurposes vivo's existing "Update and power off" row in VivoShutdownActionDialog
 * (SystemUIPlugin) as "Swipe to soft restart": only Android restarts
 * (system_server + zygote), kernel and root stay.
 *
 * Two sides:
 *  - system_server: ActivityManagerService.restart() clears the calling identity for
 *    callers holding SET_ACTIVITY_WATCHER + REBOOT so SystemUI can trigger a framework restart.
 *  - SystemUIPlugin: VivoShutdownActionDialog hooks (initDialogView / enterAnimator /
 *    updateGridSystem / updateAndShutdown) + VivoGlobalActionsStateManager.notifyUnlocked
 *    for the "password required to power off" verification flow.
 */
class SoftRebootSlideHook(
    private val module: XposedModule,
    private val prefsProvider: () -> SharedPreferences?,
) {
    private val powerMenuKey = HookPreferences.featureEnabledKey(FeatureRegistry.FEATURE_POWER_MENU_PLUS)
    private val legacySoftRebootKey = HookPreferences.LEGACY_FEATURE_SOFT_REBOOT_SLIDE

    @Volatile
    private var enabled: Boolean = false
    @Volatile
    private var powerMenuEnabled: Boolean = false
    @Volatile
    private var powerSliderEnabled: Boolean = true
    @Volatile
    private var powerSliderText: String = HookPreferences.DEFAULT_POWER_SLIDER_TEXT
    @Volatile
    private var powerSliderBelowReboot: Boolean = false
    @Volatile
    private var powerSpacingEnabled: Boolean = false
    @Volatile
    private var powerLongPressEnabled: Boolean = false
    @Volatile
    private var powerHideSos: Boolean = false

    private val hookedDialogs = Collections.synchronizedSet(
        Collections.newSetFromMap(WeakHashMap<Class<*>, Boolean>()),
    )
    private val hookedStates = Collections.synchronizedSet(
        Collections.newSetFromMap(WeakHashMap<Class<*>, Boolean>()),
    )
    private val ours = Collections.synchronizedSet(
        Collections.newSetFromMap(WeakHashMap<Any, Boolean>()),
    )
    private val serverInstalled = AtomicBoolean(false)
    @Volatile private var isSystemServerProcess = false
    @Volatile private var lastSoftRebootToken: String? = null
    private val fieldCache = Collections.synchronizedMap(HashMap<String, Field>())

    fun onRemotePrefsChanged(key: String?) {
        if (key == HookPreferences.KEY_SOFT_REBOOT_REQUEST) {
            handleSoftRebootRequest()
            return
        }
        if (key == null || key == legacySoftRebootKey || key == powerMenuKey) {
            reloadConfig()
            if (!enabled) {
                synchronized(ours) { ours.clear() }
            }
        }
    }

    private fun handleSoftRebootRequest() {
        if (!isSystemServerProcess) return
        val raw = runCatching {
            prefsProvider()?.getString(HookPreferences.KEY_SOFT_REBOOT_REQUEST, null)
        }.getOrNull() ?: return
        if (raw == lastSoftRebootToken) return
        lastSoftRebootToken = raw
        val sep = raw.lastIndexOf('|')
        if (sep <= 0) return
        val ts = raw.substring(sep + 1).toLongOrNull() ?: return
        if (abs(System.currentTimeMillis() - ts) > 30_000L) return
        module.log(Log.INFO, TAG, "Soft reboot requested from app")
        restartSoft()
    }

    private fun reloadConfig() {
        val prefs = prefsProvider()
        // "Soft restart slider" was merged into Power Menu+; keep reading the legacy toggle
        // so an already-enabled old preference keeps working until the app migrates it.
        powerMenuEnabled = runCatching {
            prefs?.getBoolean(powerMenuKey, false) == true ||
                prefs?.getBoolean(legacySoftRebootKey, false) == true
        }.getOrDefault(false)
        enabled = powerMenuEnabled
        if (powerMenuEnabled) {
            powerSliderEnabled = runCatching {
                prefs?.getBoolean(HookPreferences.KEY_POWER_SLIDER_ENABLED, true) == true
            }.getOrDefault(true)
            powerSliderText = runCatching {
                prefs?.getString(HookPreferences.KEY_POWER_SLIDER_TEXT, HookPreferences.DEFAULT_POWER_SLIDER_TEXT)
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: HookPreferences.DEFAULT_POWER_SLIDER_TEXT
            powerSliderBelowReboot = runCatching {
                prefs?.getBoolean(HookPreferences.KEY_POWER_SLIDER_BELOW_REBOOT, false) == true
            }.getOrDefault(false)
            powerSpacingEnabled = runCatching {
                prefs?.getBoolean(HookPreferences.KEY_POWER_SPACING_ENABLED, true) == true
            }.getOrDefault(true)
            powerLongPressEnabled = runCatching {
                prefs?.getBoolean(HookPreferences.KEY_POWER_LONG_PRESS_ENABLED, true) == true
            }.getOrDefault(true)
            powerHideSos = runCatching {
                prefs?.getBoolean(HookPreferences.KEY_POWER_HIDE_SOS, false) == true
            }.getOrDefault(false)
        } else {
            powerSliderEnabled = true
            powerSliderBelowReboot = false
            powerSpacingEnabled = false
            powerLongPressEnabled = false
            powerHideSos = false
        }
    }

    // -------------------------------------------------------------------------------------------------
    // system_server: ActivityManagerService.restart()
    // -------------------------------------------------------------------------------------------------

    fun installSystemServer(classLoader: ClassLoader) {
        if (!serverInstalled.compareAndSet(false, true)) return
        isSystemServerProcess = true
        runCatching {
            reloadConfig()
            val amsCls = Class.forName(AMS_CLASS, false, classLoader)
            val ctxField = findFieldInHierarchy(amsCls, "mContext")
                ?: error("ActivityManagerService.mContext not found")
            val restartMethod = amsCls.getDeclaredMethod("restart")
            module.hook(restartMethod)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    val target = chain.thisObject
                    val ctx = if (target != null) {
                        runCatching { ctxField.get(target) as? Context }.getOrNull()
                    } else {
                        null
                    }
                    if (ctx != null &&
                        enabled &&
                        ctx.checkCallingPermission(PERM_SET_ACTIVITY_WATCHER) == 0 &&
                        ctx.checkCallingPermission(PERM_REBOOT) == 0
                    ) {
                        val identity = Binder.clearCallingIdentity()
                        var result: Any? = null
                        try {
                            result = chain.proceed()
                        } finally {
                            Binder.restoreCallingIdentity(identity)
                        }
                        return@intercept result
                    }
                    chain.proceed()
                }
            module.log(Log.INFO, TAG, "Hooked ActivityManagerService.restart for soft restart")
        }.onFailure { err ->
            module.log(Log.WARN, TAG, "AMS restart hook failed", err)
        }
    }

    // -------------------------------------------------------------------------------------------------
    // SystemUIPlugin: VivoShutdownActionDialog + VivoGlobalActionsStateManager
    // -------------------------------------------------------------------------------------------------

    fun installPlugin(pluginClassLoader: ClassLoader) {
        runCatching {
            reloadConfig()
            val dialogCls = Class.forName(DIALOG_CLASS, false, pluginClassLoader)
            val stateCls = runCatching { Class.forName(STATE_CLASS, false, pluginClassLoader) }.getOrNull()
            hookDialogClass(dialogCls)
            if (stateCls != null) hookStateClass(stateCls)
        }.onFailure { err ->
            module.log(Log.WARN, TAG, "SystemUIPlugin hook failed", err)
        }
    }

    private fun hookDialogClass(cls: Class<*>) {
        if (!hookedDialogs.add(cls)) return
        var count = 0
        for (m in cls.declaredMethods) {
            when (m.name) {
                "initDialogView" -> {
                    m.isAccessible = true
                    module.hook(m)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            val res = chain.proceed()
                            val target = chain.thisObject
                            if (target is Dialog) {
                                runCatching { onDialogInit(target) }
                                    .onFailure { module.log(Log.WARN, TAG, "initDialogView hook failed", it) }
                            }
                            res
                        }
                    count++
                }
                "enterAnimator" -> {
                    m.isAccessible = true
                    module.hook(m)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            val target = chain.thisObject
                            if (isOurs(target)) {
                                runCatching {
                                    field(target!!, "mShowUpdate").setBoolean(target, powerSliderEnabled)
                                    space(target)
                                }
                            }
                            chain.proceed()
                        }
                    count++
                }
                "updateGridSystem" -> {
                    m.isAccessible = true
                    module.hook(m)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            val res = chain.proceed()
                            val target = chain.thisObject
                            if (isOurs(target)) {
                                runCatching {
                                    space(target!!)
                                    if (powerMenuEnabled) applyPowerMenuOptions(target!!)
                                }
                            }
                            res
                        }
                    count++
                }
                "updateAndShutdown" -> {
                    m.isAccessible = true
                    module.hook(m)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            val target = chain.thisObject
                            if (isOurs(target)) {
                                runCatching { onSoftShutdown(target!!) }
                                    .onFailure { module.log(Log.WARN, TAG, "updateAndShutdown hook failed", it) }
                                return@intercept null
                            }
                            chain.proceed()
                        }
                    count++
                }
            }
        }
        if (count > 0) {
            module.log(Log.INFO, TAG, "Hooked VivoShutdownActionDialog ($count methods)")
        }
    }

    private fun hookStateClass(cls: Class<*>) {
        if (!hookedStates.add(cls)) return
        var count = 0
        for (m in cls.declaredMethods) {
            if (m.name != "notifyUnlocked") continue
            m.isAccessible = true
            module.hook(m)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    val target = chain.thisObject
                    val opField = if (target != null) fieldOpt(target, "mUserOperation") else null
                    if (target != null &&
                        opField != null &&
                        runCatching { opField.getInt(target) }.getOrDefault(-1) == VERIFY_OPERATION
                    ) {
                        runCatching {
                            field(target, "mUserOperation").setInt(target, 0)
                            field(target, "mState").setInt(target, 0)
                        }
                        module.log(Log.INFO, TAG, "Unlocked: continuing soft restart (verify op $VERIFY_OPERATION)")
                        restartSoft()
                        return@intercept null
                    }
                    chain.proceed()
                }
            count++
        }
        if (count > 0) {
            module.log(Log.INFO, TAG, "Hooked VivoGlobalActionsStateManager.notifyUnlocked")
        }
    }

    private fun onDialogInit(dialog: Dialog) {
        if (!enabled) {
            synchronized(ours) { ours.remove(dialog) }
            return
        }
        synchronized(ours) { ours.add(dialog) }
        runCatching { relabel(dialog) }
            .onFailure { module.log(Log.WARN, TAG, "relabel failed", it) }
        if (powerMenuEnabled) {
            runCatching { applyPowerMenuOptions(dialog) }
                .onFailure { module.log(Log.WARN, TAG, "applyPowerMenuOptions failed", it) }
        }
        module.log(Log.INFO, TAG, "Soft restart slider prepared in power menu")
    }

    private fun isOurs(target: Any?): Boolean {
        if (target == null || !enabled) return false
        synchronized(ours) { return ours.contains(target) }
    }

    private fun relabel(dialog: Dialog) {
        val lang = runCatching {
            dialog.context.resources.configuration.locales[0].language
        }.getOrDefault(Locale.getDefault().language)
        val ru = lang == "ru"
        (fieldOpt(dialog, "mUpdateDesc")?.get(dialog) as? TextView)?.text = powerSliderText
        (fieldOpt(dialog, "mAboutToUpdateView")?.get(dialog) as? TextView)?.text =
            if (ru) "Подготовка к мягкой перезагрузке" else "About to soft restart"
        (fieldOpt(dialog, "mUpdateRoot")?.get(dialog) as? View)?.contentDescription =
            if (ru) "Мягкая перезагрузка" else "Soft restart"
        val iv = fieldOpt(dialog, "mUpdateImageView")?.get(dialog)
        if (iv != null) {
            runCatching {
                iv.javaClass.getMethod("setAnimation", String::class.java).invoke(iv, ICON)
            }
        }
    }

    private fun applyPowerMenuOptions(dialog: Any) {
        val updateRoot = fieldOpt(dialog, "mUpdateRoot")?.get(dialog) as? View ?: return
        val updateDesc = fieldOpt(dialog, "mUpdateDesc")?.get(dialog) as? View
        val shutdownRoot = fieldOpt(dialog, "mShutdownRoot")?.get(dialog) as? View
        val rebootRoot = fieldOpt(dialog, "mRebootRoot")?.get(dialog) as? View
        val rootView = fieldOpt(dialog, "mRootView")?.get(dialog) as? View

        if (powerHideSos) {
            hideBottomTexts(dialog, rootView)
        }

        if (!powerSliderEnabled) {
            updateRoot.visibility = View.GONE
            updateDesc?.visibility = View.GONE
            return
        }

        if (updateDesc is TextView) {
            updateDesc.text = powerSliderText
        }

        val rebootIcon = fieldOpt(dialog, "mRebootImageView")?.get(dialog) as? View
        if (powerLongPressEnabled) {
            rebootIcon?.setOnLongClickListener {
                restartSoft()
                true
            }
        }

        if (rootView != null && shutdownRoot != null && rebootRoot != null) {
            applyPowerMenuLayout(updateRoot, updateDesc, shutdownRoot, rebootRoot, rootView)
        }
    }

    private fun applyPowerMenuLayout(
        updateRoot: View,
        updateDesc: View?,
        shutdownRoot: View,
        rebootRoot: View,
        rootView: View,
    ) {
        if (shutdownRoot.height <= 0 || rebootRoot.height <= 0 || updateRoot.height <= 0) return
        val gap = rebootRoot.top - shutdownRoot.bottom
        val sosRoot = findByName(rootView, "vivo_sos_view_root")
        if (powerSliderBelowReboot) {
            val sosVisible = sosRoot != null && sosRoot.visibility == View.VISIBLE && sosRoot.height > 0
            val effectiveGap = if (!sosVisible) {
                gap
            } else {
                val avail = (sosRoot.top - rebootRoot.bottom) - updateRoot.height
                val minPad = updateRoot.height / 10
                if (avail < gap + minPad) maxOf(minPad, avail / 2) else gap
            }
            val ty = ((rebootRoot.bottom + effectiveGap) - updateRoot.top).toFloat()
            updateRoot.translationY = ty
            updateDesc?.translationY = ty
        } else if (powerSpacingEnabled) {
            val ty = ((shutdownRoot.top - updateRoot.bottom) - gap).toFloat()
            if (ty > 0f) {
                updateRoot.translationY = ty
                updateDesc?.translationY = ty
            }
        }
        if (sosRoot != null && sosRoot.visibility == View.VISIBLE && updateRoot.visibility == View.VISIBLE) {
            val pushY = ((gap / 4f) + (updateRoot.translationY + updateRoot.bottom)) - sosRoot.top
            sosRoot.translationY = maxOf(0f, pushY)
        }
    }

    private fun hideBottomTexts(dialog: Any, rootView: View?) {
        rootView?.let {
            findByName(it, "vivo_forced_restart")?.visibility = View.GONE
            findByName(it, "vivo_forced_restart_desc")?.visibility = View.GONE
            findByName(it, "vivo_sos_view_description")?.visibility = View.GONE
        }
        (fieldOpt(dialog, "mForcedRestartRoot")?.get(dialog) as? View)?.visibility = View.GONE
        (fieldOpt(dialog, "mForcedRestartDesc")?.get(dialog) as? View)?.visibility = View.GONE
        (fieldOpt(dialog, "mSosDesc")?.get(dialog) as? View)?.visibility = View.GONE
    }

    private fun findByName(view: View?, name: String): View? {
        if (view == null) return null
        val id = runCatching {
            view.resources.getIdentifier(name, "id", FeatureRegistry.PKG_VIVO_SYSTEMUI_PLUGIN)
        }.getOrDefault(0)
        if (id != 0) {
            view.findViewById<View>(id)?.let { return it }
        }
        if (view.id != View.NO_ID) {
            val entry = runCatching { view.resources.getResourceEntryName(view.id) }.getOrNull()
            if (entry == name) return view
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findByName(view.getChildAt(i), name)?.let { return it }
            }
        }
        return null
    }

    private fun onSoftShutdown(dialog: Any) {
        val state = fieldOpt(dialog, "mStateManager")?.get(dialog)
        val needVerify = if (state != null) {
            runCatching {
                state.javaClass.getMethod("needVerifyToShutdownOrReboot").invoke(state) as? Boolean ?: false
            }.getOrDefault(false)
        } else {
            false
        }
        if (!needVerify) {
            module.log(Log.INFO, TAG, "Soft restart started from power menu")
            restartSoft()
            return
        }
        runCatching { dialog.javaClass.getMethod("exitDialog").invoke(dialog) }
        runCatching {
            state!!.javaClass.getMethod("startVerify", Int::class.javaPrimitiveType)
                .invoke(state, VERIFY_OPERATION)
        }
        module.log(Log.INFO, TAG, "Soft restart waits for unlock")
    }

    private fun space(dialog: Any) {
        val update = fieldOpt(dialog, "mUpdateRoot")?.get(dialog) as? View ?: return
        val shutdown = fieldOpt(dialog, "mShutdownRoot")?.get(dialog) as? View ?: return
        val reboot = fieldOpt(dialog, "mRebootRoot")?.get(dialog) as? View ?: return
        val updateLp = update.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val shutdownLp = shutdown.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val rebootLp = reboot.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val delta = shutdownLp.topMargin - rebootLp.topMargin
        if (delta <= 0) return
        updateLp.topMargin += delta
        shutdownLp.topMargin = rebootLp.topMargin
        update.layoutParams = updateLp
        shutdown.layoutParams = shutdownLp
    }

    private fun restartSoft() {
        Thread({
            val firstErr = callSafely {
                val am = Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null)
                am.javaClass.getMethod("restart").invoke(am)
            }
            if (firstErr == null) return@Thread
            module.log(Log.WARN, TAG, "IActivityManager.restart failed ($firstErr); trying PowerManager.crash")
            val secondErr = callSafely {
                val binder = Class.forName("android.os.ServiceManager")
                    .getMethod("getService", String::class.java)
                    .invoke(null, "power")
                val pm = Class.forName("android.os.IPowerManager\$Stub")
                    .getMethod("asInterface", IBinder::class.java)
                    .invoke(null, binder)
                pm.javaClass.getMethod("crash", String::class.java)
                    .invoke(pm, "OriginHooks soft restart")
            }
            if (secondErr != null) {
                module.log(Log.ERROR, TAG, "Soft restart failed", secondErr)
            }
        }, "originhooks-soft-restart").start()
    }

    private fun callSafely(block: () -> Unit): Throwable? {
        return try {
            block()
            null
        } catch (t: Throwable) {
            var err: Throwable = t
            if (err is InvocationTargetException && err.targetException != null) {
                err = err.targetException
            }
            if (err is DeadObjectException) null else err
        }
    }

    private fun findFieldInHierarchy(cls: Class<*>, name: String): Field? {
        var c: Class<*>? = cls
        while (c != null) {
            val f = runCatching { c!!.getDeclaredField(name) }.getOrNull()
            if (f != null) {
                f.isAccessible = true
                return f
            }
            c = c.superclass
        }
        return null
    }

    private fun fieldOpt(owner: Any, name: String): Field? {
        val key = owner.javaClass.name + "#" + name
        fieldCache[key]?.let { return it }
        val found = findFieldInHierarchy(owner.javaClass, name) ?: return null
        fieldCache[key] = found
        return found
    }

    private fun field(owner: Any, name: String): Field =
        fieldOpt(owner, name) ?: throw NoSuchFieldException(name)

    companion object {
        private const val TAG = "OriginHooks/SoftRebootSlide"
        private const val AMS_CLASS = "com.android.server.am.ActivityManagerService"
        private const val DIALOG_CLASS = "com.vivo.systemuiplugin.systemui.statusbar.globalactions.VivoShutdownActionDialog"
        private const val STATE_CLASS = "com.vivo.systemuiplugin.systemui.statusbar.globalactions.VivoGlobalActionsStateManager"
        private const val ICON = "reboot_anim.json"
        private const val VERIFY_OPERATION = 41
        private const val PERM_SET_ACTIVITY_WATCHER = "android.permission.SET_ACTIVITY_WATCHER"
        private const val PERM_REBOOT = "android.permission.REBOOT"
    }
}
