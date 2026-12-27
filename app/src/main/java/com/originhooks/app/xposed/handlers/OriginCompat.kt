package com.originhooks.app.xposed.handlers

import android.content.pm.ApplicationInfo

/**
 * Runtime OriginOS compatibility contracts.
 *
 * OriginOS 6/7 run the untouched upstream v3.6.0 implementations (preserved verbatim as
 * `Upstream*Hook` classes, compiled from `upstream/OriginHooks-3.6.0`). OriginOS 5 runs the
 * fork implementations with the OS5 fixes and fork-only additions. Both code paths stay in
 * the APK; `OriginHooksModule` picks one once per process from `OriginOs.get()`.
 *
 * Fork-only features, shared UI/preferences and the local Mornye `.mlrc` lyrics pipeline
 * remain available on every OriginOS version.
 */
internal interface CompactCallCompat {
    fun install(classLoader: ClassLoader)
    fun onRemotePrefsChanged(key: String?)
}

internal interface CtsVivoGestureCompat {
    fun install(classLoader: ClassLoader)
    fun onRemotePrefsChanged(key: String?)
}

internal interface GameCubeUnlockCompat {
    fun install(classLoader: ClassLoader, appInfo: ApplicationInfo? = null)
    fun onRemotePrefsChanged(key: String?)
}

internal interface IslandSystemEventsCompat {
    fun installSystemUi(cl: ClassLoader, isPrimaryProcess: Boolean)
    fun installPlugin(cl: ClassLoader)
    fun onRemotePrefsChanged(key: String?)
    fun cleanupForHotReload()
}

internal interface CrtScreenOffCompat {
    fun install(classLoader: ClassLoader)
    fun cleanupForHotReload()
    fun onRemotePrefsChanged(key: String?)
}

internal interface MusicCoverFlipCompat {
    fun install(classLoader: ClassLoader)
    fun onRemotePrefsChanged(key: String?) {}
    fun cleanupForHotReload() {}
}

internal interface CustomStatusBarCompat {
    fun install(classLoader: ClassLoader)
    fun cleanupForHotReload()
    fun exportState(out: MutableMap<String, Any>)
    fun restoreState(saved: Map<*, *>)
    fun onRemotePrefsChanged(key: String?)
}

internal interface IslandMusicWaveCompat {
    fun install(classLoader: ClassLoader)
    fun cleanupForHotReload()
    fun onRemotePrefsChanged(key: String?)
}
