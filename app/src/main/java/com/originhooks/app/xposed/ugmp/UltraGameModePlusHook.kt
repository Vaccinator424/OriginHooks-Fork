package com.originhooks.app.xposed.ugmp

import android.content.SharedPreferences
import android.util.Log
import com.originhooks.app.data.HookPreferences
import com.originhooks.app.model.FeatureRegistry
import com.originhooks.app.xposed.diag.HookDiagnosticTracker
import com.ultragamemode.plus.hooks.AdrenoGpuPanelHook
import com.ultragamemode.plus.hooks.MonsterKplModeHook
import com.ultragamemode.plus.hooks.Q2FrameInterpolationHook
import com.ultragamemode.plus.hooks.Q2SidebarToolsHook
import com.ultragamemode.plus.hooks.Q2SuperResolutionHook
import com.ultragamemode.plus.hooks.SidebarBlurHook
import com.ultragamemode.plus.hooks.UgmpBridge
import io.github.libxposed.api.XposedModule

/**
 * Ultra Game Mode Plus v7.4 (LSPosed) hooks by Kishicaisei (@Kishicaisei),
 * merged into OriginHooks behind the "ultra_game_mode_plus" feature toggle.
 *
 * The original classic-Xposed callbacks are kept as-is and bridged onto
 * libxposed via UgmpBridge. Feature is disabled by default.
 */
class UltraGameModePlusHook(
    private val module: XposedModule,
    private val prefsProvider: () -> SharedPreferences?,
) {
    private val enabledKey = HookPreferences.featureEnabledKey(
        FeatureRegistry.FEATURE_ULTRA_GAME_MODE_PLUS,
    )

    @Volatile
    private var enabled: Boolean = false
    private var gameCubeCl: ClassLoader? = null
    private var gameCubeProcess: String = ""
    private var gameCubeInstalled: Boolean = false
    private var gameWatchCl: ClassLoader? = null
    private var gameWatchInstalled: Boolean = false

    fun installGameCube(classLoader: ClassLoader, processName: String) {
        HookDiagnosticTracker.markInstallStart(FEATURE_ID)
        gameCubeCl = classLoader
        gameCubeProcess = processName
        UgmpBridge.init(module)
        reloadConfig()
        module.log(Log.INFO, TAG, "UGMP GameCube hook ready (enabled=$enabled process=$processName)")
        HookDiagnosticTracker.recordInfo(
            FEATURE_ID, TAG, "UGMP GameCube hook ready (enabled=$enabled process=$processName)",
        )
        if (enabled) installGameCubeHooks()
        HookDiagnosticTracker.markInstallFinish(FEATURE_ID)
    }

    fun installGameWatch(classLoader: ClassLoader) {
        HookDiagnosticTracker.markInstallStart(FEATURE_ID)
        gameWatchCl = classLoader
        UgmpBridge.init(module)
        reloadConfig()
        module.log(Log.INFO, TAG, "UGMP GameWatch hook ready (enabled=$enabled)")
        if (enabled) installGameWatchHooks()
        HookDiagnosticTracker.markInstallFinish(FEATURE_ID)
    }

    fun onRemotePrefsChanged(key: String?) {
        if (key != null && key != enabledKey) return
        reloadConfig()
        if (enabled) {
            if (gameCubeCl != null) installGameCubeHooks()
            if (gameWatchCl != null) installGameWatchHooks()
        }
    }

    private fun reloadConfig() {
        val isOs7 = com.originhooks.app.util.OriginOs.get() == com.originhooks.app.util.OriginOs.Version.OS7
        enabled = isOs7 && runCatching {
            prefsProvider()?.getBoolean(enabledKey, false) == true
        }.getOrDefault(false)
        UgmpBridge.setEnabled(enabled)
    }

    @Synchronized
    private fun installGameCubeHooks() {
        val cl = gameCubeCl ?: return
        if (gameCubeInstalled) return
        gameCubeInstalled = true
        runCatching {
            module.log(Log.INFO, TAG, "Installing Ultra Game Mode Plus hooks in $gameCubeProcess")
            Q2FrameInterpolationHook.hookGameCube(cl)
            Q2SuperResolutionHook.hookGameCube(cl)
            AdrenoGpuPanelHook.hookGameCube(cl)
            MonsterKplModeHook.hookGameCube(cl)
            Q2SidebarToolsHook.hookGameCube(cl)
            if (gameCubeProcess == "com.vivo.gamecube:assistantui") {
                SidebarBlurHook.hookAssistantUi(cl)
            }
            module.log(Log.INFO, TAG, "Ultra Game Mode Plus hooks installed (v7.4)")
            HookDiagnosticTracker.recordInfo(FEATURE_ID, TAG, "Ultra Game Mode Plus hooks installed (v7.4)")
        }.onFailure { err ->
            module.log(Log.ERROR, TAG, "UGMP GameCube install failed", err)
            HookDiagnosticTracker.recordError(FEATURE_ID, TAG, "UGMP GameCube install failed", err)
        }
    }

    @Synchronized
    private fun installGameWatchHooks() {
        val cl = gameWatchCl ?: return
        if (gameWatchInstalled) return
        gameWatchInstalled = true
        runCatching {
            module.log(Log.INFO, TAG, "Installing Ultra Game Mode Plus hooks in com.vivo.gamewatch")
            Q2FrameInterpolationHook.hookGameWatch(cl)
            MonsterKplModeHook.hookGameWatch(cl)
            module.log(Log.INFO, TAG, "Ultra Game Mode Plus GameWatch hooks installed (v7.4)")
            HookDiagnosticTracker.recordInfo(FEATURE_ID, TAG, "Ultra Game Mode Plus GameWatch hooks installed (v7.4)")
        }.onFailure { err ->
            module.log(Log.ERROR, TAG, "UGMP GameWatch install failed", err)
            HookDiagnosticTracker.recordError(FEATURE_ID, TAG, "UGMP GameWatch install failed", err)
        }
    }

    companion object {
        private const val TAG = "OriginHooks.UGMP"
        private val FEATURE_ID = FeatureRegistry.FEATURE_ULTRA_GAME_MODE_PLUS
    }
}
