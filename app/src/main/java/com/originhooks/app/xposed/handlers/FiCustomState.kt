package com.originhooks.app.xposed.handlers

/**
 * Shared in-memory Custom FI state for the GameCube process.
 *
 * LSPosed remote prefs are read-only from injected processes, so the
 * Custom picker (GameCubeFiCustomHook) and the synthetic profile builder
 * (GameCubeUnlockHook) — both running in `:assistantui` — share the live
 * values through this object. Persistence across process restarts goes
 * through GameCube's own SharedPreferences via `a7.y` (see FiCustomHook).
 */
object FiCustomState {
    @Volatile
    var enabled: Boolean = false

    @Volatile
    var source: Int = 60

    @Volatile
    var target: Int = 120
}
