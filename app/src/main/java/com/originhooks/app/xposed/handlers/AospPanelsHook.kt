package com.originhooks.app.xposed.handlers

import android.content.ComponentName
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.originhooks.app.data.HookPreferences
import com.originhooks.app.model.FeatureRegistry
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.util.Collections
import java.util.WeakHashMap

/**
 * "Android volume panel" / "Android power menu" (ported from ZeroXWare AospElementsHook).
 *
 * Vivo's SystemUI loads its volume panel and power menu from SystemUIPlugin
 * (VivoVolumeDialogImpl / VivoGlobalActionImp). VivoPluginCrashHelper.isDisable(ComponentName)
 * is the switch SystemUI uses to skip a broken plugin component and fall back to the
 * stock AOSP panel. Returning true for the selected components gives Android's own
 * volume panel / global actions.
 *
 * Safety guard (same as ZeroXWare): if SystemUI restarts twice in a row within 60 seconds
 * while an AOSP panel is selected, both toggles are turned off automatically so a boot loop
 * can never keep SystemUI crashing.
 */
class AospPanelsHook(
    private val module: XposedModule,
    private val prefsProvider: () -> SharedPreferences?,
) {
    private val volumeKey = HookPreferences.featureEnabledKey(FeatureRegistry.FEATURE_AOSP_VOLUME_PANEL)
    private val powerKey = HookPreferences.featureEnabledKey(FeatureRegistry.FEATURE_AOSP_POWER_MENU)
    private val installed = Collections.synchronizedSet(
        Collections.newSetFromMap(WeakHashMap<ClassLoader, Boolean>()),
    )

    /** Cached for the lifetime of this SystemUI process, like ZeroXWare's static field. */
    @Volatile
    private var disabled: Set<String>? = null

    fun install(classLoader: ClassLoader) {
        if (!installed.add(classLoader)) return
        val cls = runCatching { Class.forName(HELPER, false, classLoader) }.getOrNull()
        if (cls == null) {
            module.log(Log.WARN, TAG, "CLASS_MISSING $HELPER")
            return
        }
        val method = runCatching {
            cls.getDeclaredMethod("isDisable", ComponentName::class.java)
        }.getOrNull()
        if (method == null) {
            module.log(Log.WARN, TAG, "UNSUPPORTED_SIGNATURE $HELPER#isDisable(ComponentName)")
            return
        }
        runCatching {
            method.isAccessible = true
            module.hook(method)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    val res = chain.proceed()
                    if (res == true) return@intercept res
                    val component = chain.getArg(0) as? ComponentName
                        ?: return@intercept res
                    if (disabledComponents().contains(component.className)) true else res
                }
            module.log(Log.INFO, TAG, "AospPanels hook installed")
        }.onFailure { module.log(Log.WARN, TAG, "INSTALL_ERROR ${it.message}") }
    }

    private fun disabledComponents(): Set<String> = synchronized(this) {
        disabled?.let { return it }
        val prefs = prefsProvider() ?: return emptySet()

        val wanted = LinkedHashSet<String>()
        if (prefs.getBoolean(volumeKey, false)) wanted.add(VOLUME)
        if (prefs.getBoolean(powerKey, false)) wanted.add(POWER)
        var result: Set<String> = wanted
        if (wanted.isNotEmpty()) {
            val guard = runCatching { prefs.getInt(GUARD_KEY, 0) }.getOrDefault(0)
            if (guard >= 2) {
                runCatching {
                    prefs.edit()
                        .putBoolean(volumeKey, false)
                        .putBoolean(powerKey, false)
                        .putInt(GUARD_KEY, 0)
                        .commit()
                }
                module.log(
                    Log.WARN,
                    TAG,
                    "GUARD: SystemUI restarted twice with AOSP panels; restored vivo panels",
                )
                result = emptySet()
            } else {
                runCatching { prefs.edit().putInt(GUARD_KEY, guard + 1).commit() }
                val expected = guard + 1
                Handler(Looper.getMainLooper()).postDelayed({
                    runCatching {
                        val p = prefsProvider() ?: return@postDelayed
                        if (p.getInt(GUARD_KEY, 0) == expected) {
                            p.edit().putInt(GUARD_KEY, 0).apply()
                        }
                    }
                }, STABLE_MS)
                module.log(
                    Log.INFO,
                    TAG,
                    "AOSP panels: " + wanted.joinToString(", ") { it.substringAfterLast('.') },
                )
            }
        }
        disabled = result
        result
    }

    companion object {
        private const val TAG = "OriginHooks/AospPanels"
        private const val HELPER = "com.vivo.systemui.plugin.VivoPluginCrashHelper"
        private const val VOLUME = "com.vivo.systemuiplugin.systemui.volume.VivoVolumeDialogImpl"
        private const val POWER = "com.vivo.systemuiplugin.systemui.statusbar.globalactions.VivoGlobalActionImp"
        private const val GUARD_KEY = "aosp_panels_guard"
        private const val STABLE_MS = 60_000L
    }
}
