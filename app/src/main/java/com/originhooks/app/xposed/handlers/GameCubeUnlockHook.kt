package com.originhooks.app.xposed.handlers

import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.util.Log
import com.originhooks.app.data.HookPreferences
import com.originhooks.app.model.FeatureRegistry
import com.originhooks.app.xposed.diag.HookDiagnosticTracker
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.util.concurrent.ConcurrentHashMap

/**
 * GameCube feature unlock (com.vivo.gamecube, OriginOS 5 / 6 / 7).
 *
 * Forces per-function "is this package supported" gates to true while keeping
 * real hardware capability checks untouched.
 *
 * OS5 (GameCube 14.x, obfuscated): gate class com.vivo.gameassistant.utils.z0
 *  - s0(CF,String), P0(CF,String), t0(CF), e1(Context,String), v0(String), x0(String), w0(String)
 * OS6 (GameCube 14.0.x): gate class com.vivo.gameassistant.utils.e0
 *  - h0(CF,String), O0(CF,String), j0(CF), b1(Context,String), n0(String), o0(String), p0(String)
 * OS7 (GameCube 15.x): gate class com.vivo.gameassistant.utils.i0
 *  - W0(CF,String), p0(CF,String), q0(CF), k1(Context,String), v0(String), w0(String), x0(String)
 *
 * SR tip ("don't ask again") in game_cube_assistantui/sp_super_resolution_tipview_checkbox:
 *  OS5 a7.y.c(...), OS6 com.vivo.common.utils.x0.c(...), OS7 com.vivo.common.utils.e1.c(...)
 *
 * Synthetic FI profile for non-whitelisted games:
 *  OS5: w7.j.s(String) -> h6.a (12-arg), values f6.b(int,int,int)
 *  OS6: qb.j.t(String) -> com.vivo.common.frameintersupportlist.entity.a (13-arg), values o9.b(int,int,int)
 *  OS7: jf.j.y(String) -> com.vivo.common.frameintersupportlist.entity.b (17-arg), values tb.b(int,int,int)
 */
class GameCubeUnlockHook(
    private val module: XposedModule,
    private val prefsProvider: () -> SharedPreferences?,
) : GameCubeUnlockCompat {
    private val enabledKey = HookPreferences.featureEnabledKey(
        FeatureRegistry.FEATURE_GAMECUBE_UNLOCK,
    )

    @Volatile
    private var enabled: Boolean = false
    @Volatile
    private var fiCustomEnabled: Boolean = false
    @Volatile
    private var fiCustomSource: Int = 60
    @Volatile
    private var fiCustomTarget: Int = 120

    private val syntheticFiProfiles = ConcurrentHashMap<String, Any>()

    override fun install(classLoader: ClassLoader, appInfo: ApplicationInfo?) {
        HookDiagnosticTracker.markInstallStart(FEATURE_ID)
        reloadConfig()
        hookZ0Gates(classLoader)
        hookSuperResolutionTipFlag(classLoader)
        hookFrameInterProfile(classLoader)
        HookDiagnosticTracker.markInstallFinish(FEATURE_ID)
        module.log(Log.INFO, TAG, "GameCube unlock installed (enabled=$enabled)")
    }

    override fun onRemotePrefsChanged(key: String?) {
        if (key != null &&
            key != enabledKey &&
            key != HookPreferences.KEY_FI_CUSTOM_ENABLED &&
            key != HookPreferences.KEY_FI_CUSTOM_SOURCE &&
            key != HookPreferences.KEY_FI_CUSTOM_TARGET
        ) {
            return
        }
        reloadConfig()
        module.log(Log.INFO, TAG, "GameCube unlock enabled=$enabled custom=$fiCustomEnabled $fiCustomSource->$fiCustomTarget")
    }

    private fun reloadConfig() {
        val prefs = prefsProvider()
        enabled = runCatching { prefs?.getBoolean(enabledKey, false) == true }.getOrDefault(false)
        fiCustomEnabled = runCatching {
            prefs?.getBoolean(HookPreferences.KEY_FI_CUSTOM_ENABLED, false) == true
        }.getOrDefault(false)
        fiCustomSource = runCatching {
            prefs?.getInt(HookPreferences.KEY_FI_CUSTOM_SOURCE, 60) ?: 60
        }.getOrDefault(60).coerceIn(30, 120)
        fiCustomTarget = runCatching {
            prefs?.getInt(HookPreferences.KEY_FI_CUSTOM_TARGET, 120) ?: 120
        }.getOrDefault(120).coerceIn(60, 144)
    }

    private fun hookZ0Gates(classLoader: ClassLoader) {
        val candidates = listOf(
            "com.vivo.gameassistant.utils.z0", // OS5
            "com.vivo.gameassistant.utils.e0", // OS6
            "com.vivo.gameassistant.utils.i0", // OS7 (v15.x)
        )
        var hookedAny = false
        for (className in candidates) {
            runCatching {
                val cls = Class.forName(className, false, classLoader)
                var hooked = 0
                for (method in cls.declaredMethods) {
                    if (!isGateMethod(method)) continue
                    val hitCounter = HookDiagnosticTracker.recordHookInstalled(
                        FEATURE_ID, "${cls.simpleName}.${method.name}",
                    )
                    module.hook(method)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            hitCounter?.incrementAndGet()
                            if (enabled) return@intercept true
                            chain.proceed()
                        }
                    hooked++
                }
                module.log(Log.INFO, TAG, "Hooked gate class $className ($hooked methods)")
                hookedAny = hookedAny || hooked > 0
            }.onFailure { err ->
                module.log(Log.INFO, TAG, "Gate class $className not present: ${err.message}")
            }
        }
        if (!hookedAny) {
            module.log(Log.WARN, TAG, "No gate class hooked (OS5 z0 / OS6 e0 / OS7 i0 not found)")
            HookDiagnosticTracker.recordWarning(
                FEATURE_ID, TAG, "No gate class hooked (OS5 z0 / OS6 e0 / OS7 i0 not found)",
            )
        }
    }

    private fun isGateMethod(method: java.lang.reflect.Method): Boolean {
        val p = method.parameterTypes
        val n = method.name
        val p0 = p.getOrNull(0)?.name ?: ""
        val p1 = p.getOrNull(1)?.name ?: ""
        val isCF = p0.endsWith("ConfiguredFunction")
        val isCtx = p0 == "android.content.Context"
        val isStr = p0 == "java.lang.String"
        val isStr2 = p1 == "java.lang.String"
        return when {
            // OS5
            n == "s0" && p.size == 2 && isCF && isStr2 -> true
            n == "P0" && p.size == 2 && isCF && isStr2 -> true
            n == "t0" && p.size == 1 && isCF -> true
            n == "e1" && p.size == 2 && isCtx && isStr2 -> true
            n == "v0" && p.size == 1 && isStr -> true
            n == "x0" && p.size == 1 && isStr -> true
            n == "w0" && p.size == 1 && isStr -> true
            // OS6 (e0)
            n == "h0" && p.size == 2 && isCF && isStr2 -> true
            n == "O0" && p.size == 2 && isCF && isStr2 -> true
            n == "j0" && p.size == 1 && isCF -> true
            n == "b1" && p.size == 2 && isCtx && isStr2 -> true
            n == "n0" && p.size == 1 && isStr -> true
            n == "o0" && p.size == 1 && isStr -> true
            n == "p0" && p.size == 1 && isStr -> true
            // OS7 (i0)
            n == "W0" && p.size == 2 && isCF && isStr2 -> true
            n == "p0" && p.size == 2 && isCF && isStr2 -> true
            n == "q0" && p.size == 1 && isCF -> true
            n == "k1" && p.size == 2 && isCtx && isStr2 -> true
            else -> false
        }
    }

    private fun hookSuperResolutionTipFlag(classLoader: ClassLoader) {
        val candidates = listOf(
            "a7.y",                         // OS5
            "com.vivo.common.utils.x0",     // OS6
            "com.vivo.common.utils.e1",     // OS7
        )
        var hookedAny = false
        for (className in candidates) {
            runCatching {
                val cls = Class.forName(className, false, classLoader)
                var hooked = 0
                for (method in cls.declaredMethods) {
                    if (method.name != "c") continue
                    val params = method.parameterTypes
                    if (params.size != 4 || params[1] != String::class.java || params[2] != String::class.java) continue
                    val hitCounter = HookDiagnosticTracker.recordHookInstalled(
                        FEATURE_ID, "${cls.simpleName}.c",
                    )
                    module.hook(method)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            hitCounter?.incrementAndGet()
                            if (enabled && chain.getArg(1) == PREF_SR_FILE && chain.getArg(2) == PREF_SR_TIP_ACK) {
                                return@intercept PREF_SR_TIP_ACK_VALUE
                            }
                            chain.proceed()
                        }
                    hooked++
                }
                if (hooked > 0) {
                    module.log(Log.INFO, TAG, "Hooked SR tip flag reader $className.c ($hooked methods)")
                    hookedAny = true
                }
            }.onFailure { err ->
                module.log(Log.INFO, TAG, "SR tip class $className not present: ${err.message}")
            }
        }
        if (!hookedAny) module.log(Log.WARN, TAG, "SR tip flag hook not installed (no candidate class matched)")
    }

    private fun hookFrameInterProfile(classLoader: ClassLoader) {
        val candidates = listOf(
            Triple("w7.j", "s", "os5"),
            Triple("qb.j", "t", "os6"),
            Triple("jf.j", "y", "os7"),
        )
        var hookedAny = false
        for ((className, methodName, variant) in candidates) {
            runCatching {
                val cls = Class.forName(className, false, classLoader)
                var hooked = 0
                for (method in cls.declaredMethods) {
                    if (method.name != methodName) continue
                    if (method.parameterTypes.size != 1) continue
                    if (method.parameterTypes[0] != String::class.java) continue
                    val hitCounter = HookDiagnosticTracker.recordHookInstalled(
                        FEATURE_ID, "${cls.simpleName}.$methodName",
                    )
                    module.hook(method)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            hitCounter?.incrementAndGet()
                            val res = chain.proceed()
                            if (!enabled || res != null) return@intercept res
                            val pkgArg = chain.getArg(0) as? String
                            val pkg = pkgArg?.takeIf { it.isNotEmpty() } ?: currentGamePackage(classLoader) ?: return@intercept res
                            val custEnabled = FiCustomState.enabled
                            val custSource = FiCustomState.source.coerceIn(30, 120)
                            val custTarget = FiCustomState.target.coerceIn(60, 144)
                            val cacheKey = if (custEnabled) "$variant|$pkg|custom|$custSource>$custTarget" else "$variant|$pkg|std"
                            synchronized(syntheticFiProfiles) {
                                syntheticFiProfiles.getOrPut(cacheKey) {
                                    module.log(Log.INFO, TAG, "Building synthetic FI profile ($variant) pkg=$pkg custom=$custEnabled $custSource->$custTarget")
                                    buildSyntheticFiProfile(classLoader, pkg, custEnabled, custSource, custTarget, variant)
                                }
                            }
                        }
                    hooked++
                }
                if (hooked > 0) {
                    module.log(Log.INFO, TAG, "Hooked FI profile provider $className.$methodName ($hooked methods, $variant)")
                    hookedAny = true
                }
            }.onFailure { err ->
                module.log(Log.INFO, TAG, "FI profile provider $className.$methodName not present: ${err.message}")
            }
        }
        if (!hookedAny) {
            module.log(Log.WARN, TAG, "FI profile hook not installed (no candidate matched)")
            HookDiagnosticTracker.recordWarning(
                FEATURE_ID, TAG, "FI profile hook not installed (no candidate matched)",
            )
        }
    }

    private fun currentGamePackage(classLoader: ClassLoader): String? {
        // OS5: b7.u.l0().X0()
        runCatching {
            val uCls = Class.forName("b7.u", false, classLoader)
            val instance = uCls.getMethod("l0").invoke(null) ?: return@runCatching null
            val pkg = instance.javaClass.methods.firstOrNull { it.name == "X0" && it.parameterCount == 0 }?.invoke(instance) as? String
            if (!pkg.isNullOrEmpty()) return pkg
        }
        // OS6: com.vivo.gameassistant.p.U().O0()
        runCatching {
            val pCls = Class.forName("com.vivo.gameassistant.p", false, classLoader)
            val instance = pCls.getMethod("U").invoke(null) ?: return@runCatching null
            val pkg = instance.javaClass.methods.firstOrNull { it.name == "O0" && it.parameterCount == 0 }?.invoke(instance) as? String
            if (!pkg.isNullOrEmpty()) return pkg
        }
        // OS7: com.vivo.gameassistant.r.V().U0()
        runCatching {
            val rCls = Class.forName("com.vivo.gameassistant.r", false, classLoader)
            val instance = rCls.getMethod("V").invoke(null) ?: return@runCatching null
            val pkg = instance.javaClass.methods.firstOrNull { it.name == "U0" && it.parameterCount == 0 }?.invoke(instance) as? String
            if (!pkg.isNullOrEmpty()) return pkg
        }
        return null
    }

    private fun buildSyntheticFiProfile(
        classLoader: ClassLoader,
        pkg: String,
        custEnabled: Boolean,
        custSource: Int,
        custTarget: Int,
        variant: String,
    ): Any {
        val (valuesClassName, profileClassName) = when (variant) {
            "os7" -> "tb.b" to "com.vivo.common.frameintersupportlist.entity.b"
            "os6" -> "o9.b" to "com.vivo.common.frameintersupportlist.entity.a"
            else -> "f6.b" to "h6.a"
        }

        val f6bCls = Class.forName(valuesClassName, false, classLoader)
        val f6bCtor = f6bCls.getConstructor(Integer.TYPE, Integer.TYPE, Integer.TYPE)
        fun fiValues(gameFps: Int, depress: Int, inter: Int): Any = f6bCtor.newInstance(gameFps, depress, inter)

        val boostList = if (custEnabled) {
            val source = custSource
            var target = custTarget
            if (target <= source) target = listOf(60, 90, 120, 144).firstOrNull { it > source } ?: 144
            arrayListOf(fiValues(source, depressFor(source, target), target))
        } else {
            arrayListOf(fiValues(60, 48, 144))
        }
        val optiList = arrayListOf(fiValues(120, 60, 120))

        val h6aCls = Class.forName(profileClassName, false, classLoader)
        return when (variant) {
            "os7" -> {
                val ctor = h6aCls.getConstructor(
                    String::class.java, String::class.java, String::class.java,
                    Integer.TYPE, java.lang.Boolean.TYPE,
                    List::class.java, List::class.java, Map::class.java,
                    java.lang.Double.TYPE, java.lang.Double.TYPE,
                    Integer.TYPE, Integer.TYPE,
                    String::class.java, Integer.TYPE, Integer.TYPE, Integer.TYPE, String::class.java,
                )
                ctor.newInstance(
                    pkg, "", "", 1, false, boostList, optiList, HashMap<Int, Map<String, String>>(),
                    -1.0, -1.0, 0, 0, "", 0, 0, 0, "",
                )
            }
            "os6" -> {
                // OS6 entity.a ctor (13 args): (String,String,String,int,boolean,List,List,Map,double,double,int,int,String)
                val ctor = h6aCls.getConstructor(
                    String::class.java, String::class.java, String::class.java,
                    Integer.TYPE, java.lang.Boolean.TYPE,
                    List::class.java, List::class.java, Map::class.java,
                    java.lang.Double.TYPE, java.lang.Double.TYPE,
                    Integer.TYPE, Integer.TYPE, String::class.java,
                )
                ctor.newInstance(
                    pkg, "", "", 1, false, boostList, optiList, HashMap<Int, Map<String, String>>(),
                    -1.0, -1.0, 0, 0, "",
                )
            }
            else -> {
                val ctor = h6aCls.getConstructor(
                    String::class.java, String::class.java, String::class.java,
                    Integer.TYPE, java.lang.Boolean.TYPE,
                    List::class.java, List::class.java, Map::class.java,
                    java.lang.Double.TYPE, java.lang.Double.TYPE,
                    Integer.TYPE, Integer.TYPE,
                )
                ctor.newInstance(
                    pkg, "", "", 1, false, boostList, optiList, HashMap<Int, Map<String, String>>(),
                    -1.0, -1.0, 0, 0,
                )
            }
        }
    }

    private fun depressFor(source: Int, target: Int): Int {
        val preferThird = target >= source * 24 / 10
        return when (target) {
            90 -> 45
            120 -> if (preferThird) 40 else 60
            144 -> if (preferThird) 48 else 72
            else -> if (preferThird) target / 3 else target / 2
        }
    }

    companion object {
        private const val TAG = "OriginHooks/GameCubeUnlock"
        private val FEATURE_ID = FeatureRegistry.FEATURE_GAMECUBE_UNLOCK
        private const val PREF_SR_FILE = "game_cube_assistantui"
        private const val PREF_SR_TIP_ACK = "sp_super_resolution_tipview_checkbox"
        private const val PREF_SR_TIP_ACK_VALUE = "true"
    }
}
