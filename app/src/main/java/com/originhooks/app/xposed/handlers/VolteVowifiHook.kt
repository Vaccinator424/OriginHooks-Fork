package com.originhooks.app.xposed.handlers

import android.content.SharedPreferences
import android.util.Log
import com.originhooks.app.data.HookPreferences
import com.originhooks.app.model.FeatureRegistry
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.reflect.Method

/**
 * Build 211: "Unlock VoLTE/VoWiFi".
 *
 * Forces VoLTE (Enhanced 4G LTE) and Wi-Fi Calling (VoWiFi) entries to be visible and
 * enabled in the Android Settings app (com.android.settings), even when the operator
 * configuration / IMS provisioning reports them as unavailable or hidden.
 *
 * All hooks live in the com.android.settings process and are evaluated dynamically so
 * toggling the feature in OriginHooks applies immediately (hot reload / prefs change).
 */
class VolteVowifiHook(
    private val module: XposedModule,
    private val prefsProvider: () -> SharedPreferences?,
) {
    private val enabledKey = HookPreferences.featureEnabledKey(FeatureRegistry.FEATURE_VOLTE_VOWIFI)

    @Volatile
    private var enabled: Boolean = false

    @Volatile
    private var hookedCount: Int = 0

    fun install(classLoader: ClassLoader) {
        reloadConfig()
        val int = Int::class.javaPrimitiveType!!
        val bool = Boolean::class.javaPrimitiveType!!

        // Classic (preference controller) VoLTE UI
        val enhanced4g = "com.android.settings.network.telephony.Enhanced4gBasePreferenceController"
        hookReturnConst(classLoader, enhanced4g, "getAvailabilityStatus", arrayOf(int), STATE_AVAILABLE)
        hookReturnConst(classLoader, enhanced4g, "isChecked", emptyArray<Class<*>>(), true)
        hookVolteUpdateState(classLoader)
        hookVolteSetChecked(classLoader)

        // Underlying IMS queries used by VoLTE / Wi-Fi Calling state helpers
        for (cls in listOf(
            "com.android.settings.network.ims.VolteQueryImsState",
            "com.android.settings.network.ims.WifiCallingQueryImsState",
        )) {
            for (method in listOf(
                "isReadyToVoLte",
                "isReadyToWifiCalling",
                "isWifiCallingSupported",
                "isWifiCallingProvisioned",
                "isAllowUserControl",
                "isEnabledByUser",
            )) {
                hookReturnConst(classLoader, cls, method, emptyArray<Class<*>>(), true)
            }
        }

        // Wi-Fi Calling visibility in Network & Internet / Mobile network / Calling screens
        val wifiQueryCls = runCatching {
            Class.forName("com.android.settings.network.ims.WifiCallingQueryImsState", false, classLoader)
        }.getOrNull()
        if (wifiQueryCls != null) {
            hookReturnConst(
                classLoader,
                "com.android.settings.network.telephony.MobileNetworkUtils",
                "isWifiCallingEnabled",
                arrayOf(android.content.Context::class.java, int, wifiQueryCls),
                true,
            )
        }
        hookReturnConst(
            classLoader,
            "com.android.settings.network.telephony.WifiCallingPreferenceController",
            "getAvailabilityStatus",
            arrayOf(int),
            STATE_AVAILABLE,
        )
        hookReturnConst(
            classLoader,
            "com.android.settings.network.telephony.NetworkProviderWifiCallingGroup",
            "isAvailable",
            emptyArray<Class<*>>(),
            true,
        )
        hookReturnConst(
            classLoader,
            "com.android.settings.network.telephony.NetworkProviderWifiCallingGroup",
            "shouldShowWifiCallingForSub",
            arrayOf(int),
            true,
        )
        val continuationCls = runCatching {
            Class.forName("kotlin.coroutines.Continuation", false, classLoader)
        }.getOrNull()
        if (continuationCls != null) {
            hookReturnConst(
                classLoader,
                "com.android.settings.network.telephony.ims.ImsMmTelRepositoryImpl",
                "isSupported",
                arrayOf(int, int, continuationCls),
                true,
            )
            hookReturnConst(
                classLoader,
                "com.android.settings.network.telephony.wificalling.WifiCallingRepository",
                "isWifiCallingSupported",
                arrayOf(continuationCls),
                true,
            )
        }

        module.log(Log.INFO, TAG, "VolteVowifiHook installed ($hookedCount hooks)")
    }

    fun onRemotePrefsChanged(key: String?) {
        if (key == null || key == enabledKey) reloadConfig()
    }

    fun cleanupForHotReload() {
        // Hook callbacks stay attached but become no-ops when disabled.
    }

    private fun reloadConfig() {
        val prefs = prefsProvider()
        enabled = prefs != null && runCatching { prefs.getBoolean(enabledKey, false) }.getOrDefault(false)
    }

    private fun hookVolteUpdateState(classLoader: ClassLoader) {
        runCatching {
            val cls = Class.forName(
                "com.android.settings.network.telephony.Enhanced4gBasePreferenceController",
                false,
                classLoader,
            )
            val prefCls = runCatching {
                Class.forName("androidx.preference.Preference", false, classLoader)
            }.getOrNull() ?: return
            val twoStateCls = runCatching {
                Class.forName("androidx.preference.TwoStatePreference", false, classLoader)
            }.getOrNull()
            val m = cls.getDeclaredMethod("updateState", prefCls).apply { isAccessible = true }
            module.hook(m)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    val res = chain.proceed()
                    if (enabled) {
                        val pref = chain.getArg(0)
                        if (pref != null) {
                            runCatching {
                                pref.javaClass.getMethod("setEnabled", Boolean::class.javaPrimitiveType)
                                    .invoke(pref, true)
                            }
                            runCatching {
                                val targetCls = twoStateCls ?: pref.javaClass
                                targetCls.getMethod("setChecked", Boolean::class.javaPrimitiveType)
                                    .invoke(pref, true)
                            }
                        }
                    }
                    res
                }
            hookedCount++
        }.onFailure { err ->
            module.log(Log.DEBUG, TAG, "updateState hook skipped: ${err.message}")
        }
    }

    private fun hookVolteSetChecked(classLoader: ClassLoader) {
        runCatching {
            val cls = Class.forName(
                "com.android.settings.network.telephony.Enhanced4gBasePreferenceController",
                false,
                classLoader,
            )
            val m = cls.getDeclaredMethod("setChecked", Boolean::class.javaPrimitiveType)
                .apply { isAccessible = true }
            module.hook(m)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    if (enabled) {
                        // Keep VoLTE on: ignore attempts to switch it off from Settings UI.
                        runCatching { chain.proceed(arrayOf<Any?>(true)) }.getOrNull() ?: true
                    } else {
                        chain.proceed()
                    }
                }
            hookedCount++
        }.onFailure { err ->
            module.log(Log.DEBUG, TAG, "setChecked hook skipped: ${err.message}")
        }
    }

    private fun hookReturnConst(
        classLoader: ClassLoader,
        className: String,
        methodName: String,
        paramTypes: Array<Class<*>>,
        value: Any?,
    ) {
        runCatching {
            val cls = Class.forName(className, false, classLoader)
            val m: Method = findMethod(cls, methodName, paramTypes) ?: return
            m.isAccessible = true
            module.hook(m)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    if (enabled) value else chain.proceed()
                }
            hookedCount++
        }.onFailure { err ->
            module.log(Log.DEBUG, TAG, "hook $className.$methodName skipped: ${err.message}")
        }
    }

    private fun findMethod(cls: Class<*>, name: String, paramTypes: Array<Class<*>>): Method? {
        var cur: Class<*>? = cls
        while (cur != null) {
            val found = cur.declaredMethods.firstOrNull { m ->
                m.name == name && m.parameterTypes.contentEquals(paramTypes)
            }
            if (found != null) return found
            cur = cur.superclass
        }
        return null
    }

    companion object {
        private const val TAG = "OriginHooks/VolteVowifi"
        private const val STATE_AVAILABLE = 0
    }
}
