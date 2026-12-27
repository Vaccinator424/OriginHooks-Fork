package com.originhooks.app.xposed.handlers

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.FeatureInfo
import android.os.Binder
import android.os.Process
import android.util.Log
import com.originhooks.app.data.HookPreferences
import com.originhooks.app.model.FeatureRegistry
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.util.concurrent.atomic.AtomicBoolean

/**
 * "Google without restrictions" (ported from ZeroXWare GmsGlobal).
 *
 * The Chinese firmware declares the system feature `cn.google.services`.
 * Seeing it, Google Play services treat the phone as Chinese and disable
 * everything Google does not offer in China (Quick Share, Fast Pair,
 * Find Hub, location sharing, digital car keys).
 *
 * This hook hides that feature from Google Play services only (by calling
 * UID) in system_server: `IPackageManagerBase.hasSystemFeature` returns
 * false and `PackageManagerService$IPackageManagerImpl.getSystemAvailableFeatures`
 * strips the `cn.google.services` FeatureInfo. When the toggle changes,
 * all Play services processes are restarted so they re-read the feature list.
 */
class GmsGlobalHook(
    private val module: XposedModule,
    private val prefsProvider: () -> SharedPreferences?,
) {
    private val enabledKey = HookPreferences.featureEnabledKey(FeatureRegistry.FEATURE_UNLOCK_CN_GMS)
    private val installed = AtomicBoolean(false)
    private val loggedHidden = AtomicBoolean(false)
    private val loggedRemoved = AtomicBoolean(false)
    @Volatile private var gmsAppId: Int = -1
    @Volatile private var lastActive: Boolean? = null

    fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        lastActive = isEnabled()
        val hasFeatureHooks = hookHasSystemFeature(classLoader, PM_BASE) +
            hookHasSystemFeature(classLoader, PM_IMPL)
        val listHooks = hookGetSystemAvailableFeatures(classLoader, PM_IMPL)
        if (hasFeatureHooks == 0 || listHooks == 0) {
            module.log(
                Log.WARN,
                TAG,
                "UNSUPPORTED_SIGNATURE hasSystemFeature=$hasFeatureHooks, getSystemAvailableFeatures=$listHooks",
            )
            return
        }
        module.log(
            Log.INFO,
            TAG,
            "GmsGlobal hook installed (hasSystemFeature=$hasFeatureHooks, getSystemAvailableFeatures=$listHooks, enabled=${lastActive == true})",
        )
    }

    fun onRemotePrefsChanged(key: String?) {
        if (key != null && key != enabledKey) return
        changed()
    }

    private fun changed() {
        val active = isEnabled()
        val prev = lastActive
        lastActive = active
        if (prev == null || prev == active) return
        restartGms(active)
    }

    private fun hookHasSystemFeature(classLoader: ClassLoader, className: String): Int {
        val cls = runCatching { Class.forName(className, false, classLoader) }.getOrNull() ?: return 0
        var count = 0
        for (m in cls.declaredMethods) {
            if (m.name != "hasSystemFeature") continue
            val p = m.parameterTypes
            if (p.isEmpty() || p[0] != String::class.java) continue
            runCatching {
                m.isAccessible = true
                module.hook(m)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept { chain ->
                        val feature = chain.getArg(0) as? String
                        if (feature == CHINA_FEATURE && active() && fromGms()) {
                            if (loggedHidden.compareAndSet(false, true)) {
                                module.log(Log.INFO, TAG, "cn.google.services hidden from Play services")
                            }
                            return@intercept false
                        }
                        chain.proceed()
                    }
                count++
            }
        }
        return count
    }

    private fun hookGetSystemAvailableFeatures(classLoader: ClassLoader, className: String): Int {
        val cls = runCatching { Class.forName(className, false, classLoader) }.getOrNull() ?: return 0
        var count = 0
        for (m in cls.declaredMethods) {
            if (m.name != "getSystemAvailableFeatures") continue
            runCatching {
                m.isAccessible = true
                module.hook(m)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept { chain ->
                        val res = chain.proceed()
                        if (res != null && active() && fromGms()) {
                            if (removeChinaFeature(res) && loggedRemoved.compareAndSet(false, true)) {
                                module.log(Log.INFO, TAG, "cn.google.services left out of the feature list for Play services")
                            }
                        }
                        res
                    }
                count++
            }
        }
        return count
    }

    /**
     * getSystemAvailableFeatures() returns a ParceledListSlice<FeatureInfo>.
     * Strip cn.google.services from its mutable list (also tolerate a plain List).
     */
    private fun removeChinaFeature(result: Any): Boolean {
        return runCatching {
            val list: MutableList<*>? = when (result) {
                is MutableList<*> -> result
                else -> {
                    val getList = result.javaClass.getMethod("getList")
                    getList.isAccessible = true
                    getList.invoke(result) as? MutableList<*>
                }
            } ?: return false
            @Suppress("UNCHECKED_CAST")
            return (list as MutableList<Any?>).removeAll { item ->
                item is FeatureInfo && item.name == CHINA_FEATURE
            }
        }.getOrDefault(false)
    }

    private fun restartGms(active: Boolean) {
        runCatching {
            val appId = resolveGmsAppId() ?: return
            val ctx = systemContext() ?: return
            val am = ctx.getSystemService(ActivityManager::class.java) ?: return
            val procs = am.runningAppProcesses.orEmpty().filter { it.uid % PER_USER_RANGE == appId }
            for (p in procs) Process.killProcess(p.pid)
            module.log(
                Log.INFO,
                TAG,
                "China mode ${if (active) "off" else "on"}: Play services restarted (${procs.joinToString { it.processName }})",
            )
        }.onFailure { err ->
            module.log(Log.WARN, TAG, "restart Play services failed", err)
        }
    }

    private fun active(): Boolean = isEnabled()

    private fun fromGms(): Boolean = isGmsUid(Binder.getCallingUid())

    private fun isGmsUid(uid: Int): Boolean {
        val appId = resolveGmsAppId() ?: return false
        return uid % PER_USER_RANGE == appId
    }

    private fun resolveGmsAppId(): Int? {
        val cached = gmsAppId
        if (cached >= 0) return cached
        val ctx = systemContext() ?: return null
        return runCatching {
            val id = ctx.packageManager.getPackageUid(GMS_PKG, 0) % PER_USER_RANGE
            gmsAppId = id
            id
        }.getOrNull()
    }

    private fun systemContext(): Context? = runCatching {
        val at = Class.forName("android.app.ActivityThread")
        val thread = at.getMethod("currentActivityThread").invoke(null)
        at.getMethod("getSystemContext").invoke(thread) as? Context
    }.getOrNull()

    private fun isEnabled(): Boolean = runCatching {
        prefsProvider()?.getBoolean(enabledKey, false) == true
    }.getOrDefault(false)

    companion object {
        private const val TAG = "OriginHooks/GmsGlobal"
        private const val GMS_PKG = "com.google.android.gms"
        private const val CHINA_FEATURE = "cn.google.services"
        private const val PER_USER_RANGE = 100000
        private const val PM_BASE = "com.android.server.pm.IPackageManagerBase"
        private const val PM_IMPL = "com.android.server.pm.PackageManagerService\$IPackageManagerImpl"
    }
}
