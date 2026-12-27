package com.originhooks.app.xposed

import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.util.Log
import com.originhooks.app.data.HookPreferences
import com.originhooks.app.model.FeatureRegistry
import com.originhooks.app.util.OriginOs
import com.originhooks.app.xposed.handlers.AospPanelsHook
import com.originhooks.app.xposed.handlers.AodMusicCoverHook
import com.originhooks.app.xposed.handlers.ExtinguishGameCubeHook
import com.originhooks.app.xposed.handlers.ExtinguishSystemHook
import com.originhooks.app.xposed.handlers.ExtinguishUiHook
import com.originhooks.app.xposed.handlers.IslandGlowHook
import com.originhooks.app.xposed.handlers.IslandLauncherHook
import com.originhooks.app.xposed.handlers.IslandLyricStripHook
import com.originhooks.app.xposed.handlers.IslandSystemEventsHook
import com.originhooks.app.xposed.handlers.AutoBypassChargeHook
import com.originhooks.app.xposed.handlers.AutoEnableShowTouchesBootHook
import com.originhooks.app.xposed.handlers.BlockDomesticPromptsHook
import com.originhooks.app.xposed.handlers.BlockSilentRebootHook
import com.originhooks.app.xposed.handlers.BlockVivoOtaHook
import com.originhooks.app.xposed.handlers.ChatBubblesSystemHook
import com.originhooks.app.xposed.handlers.ChatBubblesSystemUiHook
import com.originhooks.app.xposed.handlers.HideDeviceAdminsHook
import com.originhooks.app.xposed.handlers.HideRotationSuggestionHook
import com.originhooks.app.xposed.handlers.ClipboardOverlayHook
import com.originhooks.app.xposed.handlers.CompactCallHeadsUpHook
import com.originhooks.app.xposed.handlers.CompactCallCompat
import com.originhooks.app.xposed.handlers.CrtScreenOffCompat
import com.originhooks.app.xposed.handlers.CtsVivoGestureCompat
import com.originhooks.app.xposed.handlers.CustomStatusBarCompat
import com.originhooks.app.xposed.handlers.GameCubeUnlockCompat
import com.originhooks.app.xposed.handlers.IslandMusicWaveCompat
import com.originhooks.app.xposed.handlers.IslandSystemEventsCompat
import com.originhooks.app.xposed.handlers.MusicCoverFlipCompat
import com.originhooks.app.xposed.handlers.upstream.UpstreamCompactCallHeadsUpHook
import com.originhooks.app.xposed.handlers.upstream.UpstreamCrtScreenOffHook
import com.originhooks.app.xposed.handlers.upstream.UpstreamCtsSystemUiHomeHook
import com.originhooks.app.xposed.handlers.upstream.UpstreamCtsVivoGestureHook
import com.originhooks.app.xposed.handlers.upstream.UpstreamCustomStatusBarHook
import com.originhooks.app.xposed.handlers.upstream.UpstreamGameCubeUnlockHook
import com.originhooks.app.xposed.handlers.upstream.UpstreamIslandMusicWaveRealHook
import com.originhooks.app.xposed.handlers.upstream.UpstreamIslandSystemEventsHook
import com.originhooks.app.xposed.handlers.upstream.UpstreamMusicCoverFlipHook
import com.originhooks.app.xposed.handlers.CorePatchHook
import com.originhooks.app.xposed.handlers.InstallerLockerHook
import com.originhooks.app.xposed.handlers.LauncherGenieAnimHook
import com.originhooks.app.xposed.handlers.CtsFrameworkHook
import com.originhooks.app.xposed.handlers.CtsGoogleAppHook
import com.originhooks.app.xposed.handlers.CtsSystemUiHomeHook
import com.originhooks.app.xposed.handlers.CrtScreenOffHook
import com.originhooks.app.xposed.handlers.CtsVivoGestureHook
import com.originhooks.app.xposed.handlers.CustomStatusBarHook
import com.originhooks.app.xposed.handlers.DisableBgNetRestrictHook
import com.originhooks.app.xposed.handlers.DisableFlagSecureHook
import com.originhooks.app.xposed.handlers.FcmFixGmsHook
import com.originhooks.app.xposed.handlers.FcmFixSystemHook
import com.originhooks.app.xposed.handlers.ForceFreeformAllAppsHook
import com.originhooks.app.xposed.handlers.ForceStopBridgeHook
import com.originhooks.app.xposed.handlers.HideDevModeHoodSystemUiHook
import com.originhooks.app.xposed.handlers.HideDevModeNotifSystemHook
import com.originhooks.app.xposed.handlers.IslandAllAppsHook
import com.originhooks.app.xposed.handlers.LockIslandHook
import com.originhooks.app.xposed.handlers.PlayerLyricsHook
import com.originhooks.app.xposed.handlers.FlashNotificationHook
import com.originhooks.app.xposed.handlers.CleanPackageInstallerHook
import com.originhooks.app.xposed.handlers.GameCubeFiCustomHook
import com.originhooks.app.xposed.handlers.GameCubePanelTempsHook
import com.originhooks.app.xposed.handlers.GameCubePerfStatsHook
import com.originhooks.app.xposed.handlers.GameCubeSrCustomHook
import com.originhooks.app.xposed.handlers.GameCubeUnlockHook
import com.originhooks.app.xposed.handlers.RogRealtimeHudHook
import com.originhooks.app.xposed.handlers.IslandSpringAnimHook
import com.originhooks.app.xposed.handlers.KeepLockscreenNotifHook
import com.originhooks.app.xposed.handlers.MusicCoverFlipHook
import com.originhooks.app.xposed.handlers.MusicIslandHook
import com.originhooks.app.xposed.handlers.MusicPlayPanelHook
import com.originhooks.app.xposed.handlers.IslandMusicWaveRealHook
import com.originhooks.app.xposed.handlers.SysNotifUnlockUiHook
import com.originhooks.app.xposed.handlers.MultiAudioFocusHook
import com.originhooks.app.xposed.handlers.MultiFreeformHook
import com.originhooks.app.xposed.handlers.PerAppHeadsUpBlockHook
import com.originhooks.app.xposed.handlers.RecentsStealthKeepAliveHook
import com.originhooks.app.xposed.handlers.SmartShotShowTouchesHook
import com.originhooks.app.xposed.handlers.StrongAuthTimeoutHook
import com.originhooks.app.xposed.handlers.SystemUiAiToHistoryHook
import com.originhooks.app.xposed.handlers.SystemUiWifiFlowHook
import com.originhooks.app.xposed.handlers.TouchDotSystemHook
import com.originhooks.app.xposed.handlers.UniversalBadgeHook
import com.originhooks.app.xposed.handlers.UniversalBadgeSystemUiHook
import com.originhooks.app.xposed.handlers.UnlockCnGmsHook
import com.originhooks.app.xposed.handlers.GmsGlobalHook
import com.originhooks.app.xposed.handlers.SoftRebootSlideHook
import com.originhooks.app.xposed.handlers.SystemFontHook
import com.originhooks.app.xposed.handlers.LsposedIslandHook
import com.originhooks.app.xposed.handlers.NotificationGapFixHook
import com.originhooks.app.xposed.handlers.SettingsHomeEntryHook
import com.originhooks.app.xposed.handlers.VolteVowifiHook
import com.originhooks.app.xposed.handlers.DualSimSignalStackHook
import com.originhooks.app.xposed.handlers.UnlockThirdPartyLauncherHook
import com.originhooks.app.xposed.handlers.KeepAccessibilityHook
import com.originhooks.app.xposed.handlers.DisableHdrBoostHook
import com.originhooks.app.xposed.handlers.RandomPinPadHook
import com.originhooks.app.xposed.handlers.SafeMediaVolumeUnlockHook
import com.originhooks.app.xposed.handlers.VivoPrivacyControlHook
import com.originhooks.app.xposed.handlers.WindowStyleLauncherHook
import com.originhooks.app.xposed.handlers.WindowStyleLockscreenHook
import com.originhooks.app.xposed.handlers.WindowStyleMoodCubeHook
import com.originhooks.app.xposed.handlers.SettingsCaskScrollHook
import com.originhooks.app.xposed.handlers.GoogleFeedLauncherHook
import com.originhooks.app.xposed.handlers.LauncherCylinderHook
import com.originhooks.app.xposed.handlers.LauncherGraviboardHook
import com.originhooks.app.xposed.handlers.StatusBarDoubleTapHook
import com.originhooks.app.xposed.handlers.KsuHideJailbreakHook
import com.originhooks.app.xposed.diag.HookDiagnosticTracker
import com.originhooks.app.xposed.ugmp.UltraGameModePlusHook
import com.originhooks.app.xposed.workbench.WorkbenchDesktopEntry
import com.originhooks.app.xposed.workbench.WorkbenchGates
import com.originhooks.app.xposed.workbench.WorkbenchLauncherEntryHook
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import java.util.Collections
import java.util.WeakHashMap

/**
 * Modern libxposed API 102 (minApiVersion=101) entry point for OriginHooks with Hot Reload support.
 */
class OriginHooksModule : XposedModule() {

    @Volatile
    private var remotePrefs: SharedPreferences? = null
    @Volatile
    private var isSystemServerProcess: Boolean = false
    @Volatile
    private var currentProcessName: String = ""
    @Volatile
    private var systemClassLoader: ClassLoader? = null
    @Volatile
    private var loadedPackageName: String? = null
    @Volatile
    private var loadedPackageClassLoader: ClassLoader? = null
    @Volatile
    private var loadedAppInfo: ApplicationInfo? = null
    private val discoveredSystemUiPluginClassLoaders: MutableSet<ClassLoader> =
        Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))
    private val discoveredMusicWidgetClassLoaders: MutableMap<ClassLoader, String> =
        Collections.synchronizedMap(WeakHashMap())

    private var touchDotHook: TouchDotSystemHook? = null
    private var bgNetRestrictHook: DisableBgNetRestrictHook? = null
    private var forceStopHook: ForceStopBridgeHook? = null
    private var hideDevNotifHook: HideDevModeNotifSystemHook? = null
    private var ctsFrameworkHook: CtsFrameworkHook? = null
    private var fcmFixSystemHook: FcmFixSystemHook? = null
    private var launcherUnlockHook: UnlockThirdPartyLauncherHook? = null
    private var domesticPromptsHook: BlockDomesticPromptsHook? = null
    private var aiToHistoryHook: SystemUiAiToHistoryHook? = null
    private var wifiFlowHook: SystemUiWifiFlowHook? = null
    private var clipboardOverlayHook: ClipboardOverlayHook? = null
    private var compactCallBannerHook: CompactCallCompat? = null
    private var disableFlagSecureHook: DisableFlagSecureHook? = null
    private var blockSilentRebootHook: BlockSilentRebootHook? = null
    private var ctsVivoGestureHook: CtsVivoGestureCompat? = null
    private var multiFreeformHook: MultiFreeformHook? = null
    private var vivoPrivacyControlHook: VivoPrivacyControlHook? = null
    private var perAppHeadsUpBlockHook: PerAppHeadsUpBlockHook? = null
    private var sysNotifUnlockUiHook: SysNotifUnlockUiHook? = null
    private var strongAuthTimeoutHook: StrongAuthTimeoutHook? = null
    private var forceFreeformAllAppsHook: ForceFreeformAllAppsHook? = null
    private var recentsStealthHook: RecentsStealthKeepAliveHook? = null
    private var islandAllAppsHook: IslandAllAppsHook? = null
    private var islandSpringAnimHook: IslandSpringAnimHook? = null
    private var musicIslandHook: MusicIslandHook? = null
    private var musicCoverFlipHook: MusicCoverFlipCompat? = null
    private var musicPlayPanelHook: MusicPlayPanelHook? = null
    private var playerLyricsHook: PlayerLyricsHook? = null
    private var islandMusicWaveRealHook: IslandMusicWaveCompat? = null
    private var universalBadgeHook: UniversalBadgeHook? = null
    private var universalBadgeSysUiHook: UniversalBadgeSystemUiHook? = null
    private var chatBubblesSystemHook: ChatBubblesSystemHook? = null
    private var chatBubblesSystemUiHook: ChatBubblesSystemUiHook? = null
    private var hideRotationSuggestionHook: HideRotationSuggestionHook? = null
    private var hideDeviceAdminsHook: HideDeviceAdminsHook? = null
    private var corePatchHook: CorePatchHook? = null
    private var installerLockerHook: InstallerLockerHook? = null
    private var multiAudioFocusHook: MultiAudioFocusHook? = null
    private var keepLockscreenNotifHook: KeepLockscreenNotifHook? = null
    private var customStatusBarHook: CustomStatusBarCompat? = null
    private var flashNotifHook: FlashNotificationHook? = null
    private var autoBypassChargeHook: AutoBypassChargeHook? = null
    private var rogHudHook: RogRealtimeHudHook? = null
    private var gameCubeUnlockHook: GameCubeUnlockCompat? = null
    private var cleanInstallerHook: CleanPackageInstallerHook? = null
    private var gameCubePanelTempsHook: GameCubePanelTempsHook? = null
    private var gameCubePerfStatsHook: GameCubePerfStatsHook? = null
    private var gameCubeSrCustomHook: GameCubeSrCustomHook? = null
    private var gameCubeFiCustomHook: GameCubeFiCustomHook? = null
    private var crtScreenOffHook: CrtScreenOffCompat? = null
    private var keepAccessibilityHook: KeepAccessibilityHook? = null
    private var disableHdrBoostHook: DisableHdrBoostHook? = null
    private var randomPinPadHook: RandomPinPadHook? = null
    private var safeMediaVolumeHook: SafeMediaVolumeUnlockHook? = null
    private var windowStyleLauncherHook: WindowStyleLauncherHook? = null
    private var windowStyleLockscreenHook: WindowStyleLockscreenHook? = null
    private var windowStyleMoodCubeHook: WindowStyleMoodCubeHook? = null
    private var settingsCaskHook: SettingsCaskScrollHook? = null
    private var launcherCylinderHook: LauncherCylinderHook? = null
    private var launcherGraviboardHook: LauncherGraviboardHook? = null
    private var googleFeedHook: GoogleFeedLauncherHook? = null
    private var gmsGlobalHook: GmsGlobalHook? = null
    private var softRebootSlideHook: SoftRebootSlideHook? = null
    private var aospPanelsHook: AospPanelsHook? = null
    private var systemFontHook: SystemFontHook? = null
    private var lsposedIslandHook: LsposedIslandHook? = null
    private var notificationGapFixHook: NotificationGapFixHook? = null
    private var settingsHomeEntryHook: SettingsHomeEntryHook? = null
    private var volteVowifiHook: VolteVowifiHook? = null
    private var dualSimSignalStackHook: DualSimSignalStackHook? = null
    private var islandLockHook: LockIslandHook? = null
    private var statusBarDoubleTapHook: StatusBarDoubleTapHook? = null
    private var ksuHideJailbreakHook: KsuHideJailbreakHook? = null
    private var ugmpHook: UltraGameModePlusHook? = null
    private var extinguishSystemHook: ExtinguishSystemHook? = null
    private var extinguishUiHook: ExtinguishUiHook? = null
    private var extinguishGameCubeHook: ExtinguishGameCubeHook? = null
    private var islandGlowHook: IslandGlowHook? = null
    private var islandLyricStripHook: IslandLyricStripHook? = null
    private var islandSystemEventsHook: IslandSystemEventsCompat? = null
    private var islandLauncherHook: IslandLauncherHook? = null
    private var launcherGenieAnimHook: LauncherGenieAnimHook? = null
    private var aodMusicCoverHook: AodMusicCoverHook? = null
    @Volatile private var diagListenerRegistered: Boolean = false

    private val diagPrefListener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
        if (key == HookPreferences.KEY_DIAG_PROBE_REQUEST) {
            val token = runCatching { prefs.getString(key, null) }.getOrNull()
            val keyCount = runCatching { prefs.all.size }.getOrDefault(-1)
            HookDiagnosticTracker.respondToProbeAsync(token, keyCount)
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        touchDotHook?.onRemotePrefsChanged(key)
        bgNetRestrictHook?.onRemotePrefsChanged(key)
        forceStopHook?.onRemotePrefsChanged(key)
        hideDevNotifHook?.onRemotePrefsChanged(key)
        ctsFrameworkHook?.onRemotePrefsChanged(key)
        ctsVivoGestureHook?.onRemotePrefsChanged(key)
        fcmFixSystemHook?.onRemotePrefsChanged(key)
        launcherUnlockHook?.onRemotePrefsChanged(key)
        domesticPromptsHook?.onRemotePrefsChanged(key)
        wifiFlowHook?.onRemotePrefsChanged(key)
        clipboardOverlayHook?.onRemotePrefsChanged(key)
        compactCallBannerHook?.onRemotePrefsChanged(key)
        disableFlagSecureHook?.onRemotePrefsChanged(key)
        blockSilentRebootHook?.onRemotePrefsChanged(key)
        multiFreeformHook?.onRemotePrefsChanged(key)
        vivoPrivacyControlHook?.onRemotePrefsChanged(key)
        perAppHeadsUpBlockHook?.onRemotePrefsChanged(key)
        strongAuthTimeoutHook?.onRemotePrefsChanged(key)
        forceFreeformAllAppsHook?.onRemotePrefsChanged(key)
        recentsStealthHook?.onRemotePrefsChanged(key)
        islandAllAppsHook?.onRemotePrefsChanged(key)
        islandSpringAnimHook?.onRemotePrefsChanged(key)
        musicIslandHook?.onRemotePrefsChanged(key)
        musicCoverFlipHook?.onRemotePrefsChanged(key)
        musicPlayPanelHook?.onRemotePrefsChanged(key)
        playerLyricsHook?.onRemotePrefsChanged(key)
        islandMusicWaveRealHook?.onRemotePrefsChanged(key)
        universalBadgeHook?.onRemotePrefsChanged(key)
        universalBadgeSysUiHook?.onRemotePrefsChanged(key)
        chatBubblesSystemHook?.onRemotePrefsChanged(key)
        chatBubblesSystemUiHook?.onRemotePrefsChanged(key)
        hideRotationSuggestionHook?.onRemotePrefsChanged(key)
        hideDeviceAdminsHook?.onRemotePrefsChanged(key)
        corePatchHook?.onRemotePrefsChanged(key)
        installerLockerHook?.onRemotePrefsChanged(key)
        multiAudioFocusHook?.onRemotePrefsChanged(key)
        keepLockscreenNotifHook?.onRemotePrefsChanged(key)
        customStatusBarHook?.onRemotePrefsChanged(key)
        flashNotifHook?.onRemotePrefsChanged(key)
        autoBypassChargeHook?.onRemotePrefsChanged(key)
        rogHudHook?.onRemotePrefsChanged(key)
        gameCubeUnlockHook?.onRemotePrefsChanged(key)
        cleanInstallerHook?.onRemotePrefsChanged(key)
        gameCubePanelTempsHook?.onRemotePrefsChanged(key)
        gameCubePerfStatsHook?.onRemotePrefsChanged(key)
        gameCubeSrCustomHook?.onRemotePrefsChanged(key)
        gameCubeFiCustomHook?.onRemotePrefsChanged(key)
        crtScreenOffHook?.onRemotePrefsChanged(key)
        keepAccessibilityHook?.onRemotePrefsChanged(key)
        disableHdrBoostHook?.onRemotePrefsChanged(key)
        randomPinPadHook?.onRemotePrefsChanged(key)
        safeMediaVolumeHook?.onRemotePrefsChanged(key)
        windowStyleLauncherHook?.onRemotePrefsChanged(key)
        windowStyleLockscreenHook?.onRemotePrefsChanged(key)
        windowStyleMoodCubeHook?.onRemotePrefsChanged(key)
        settingsCaskHook?.onRemotePrefsChanged(key)
        launcherCylinderHook?.onRemotePrefsChanged(key)
        launcherGraviboardHook?.onRemotePrefsChanged(key)
        googleFeedHook?.onRemotePrefsChanged(key)
        gmsGlobalHook?.onRemotePrefsChanged(key)
        softRebootSlideHook?.onRemotePrefsChanged(key)
        systemFontHook?.onRemotePrefsChanged(key)
        settingsHomeEntryHook?.onPrefsChanged(key)
        volteVowifiHook?.onRemotePrefsChanged(key)
        dualSimSignalStackHook?.onPrefsChanged(key)
        extinguishSystemHook?.onRemotePrefsChanged(key)
        extinguishUiHook?.onRemotePrefsChanged(key)
        extinguishGameCubeHook?.onRemotePrefsChanged(key)
        islandGlowHook?.onRemotePrefsChanged(key)
        islandLyricStripHook?.onRemotePrefsChanged(key)
        islandSystemEventsHook?.onRemotePrefsChanged(key)
        islandLauncherHook?.onRemotePrefsChanged(key)
        launcherGenieAnimHook?.onRemotePrefsChanged(key)
        aodMusicCoverHook?.onRemotePrefsChanged(key)
        islandLockHook?.onRemotePrefsChanged(key)
        statusBarDoubleTapHook?.onRemotePrefsChanged(key)
        // AospPanelsHook intentionally caches the selection per SystemUI process
        // (like ZeroXWare's static field), so prefs changes apply after the restart.
        ugmpHook?.onRemotePrefsChanged(key)
    }

    private fun ensureRemotePrefs(): SharedPreferences? {
        val cached = remotePrefs
        if (cached != null) {
            registerDiagListener(cached)
            return cached
        }
        return runCatching {
            getRemotePreferences(HookPreferences.REMOTE_PREFS_NAME).also {
                remotePrefs = it
                registerDiagListener(it)
            }
        }.getOrNull()
    }

    private fun registerDiagListener(prefs: SharedPreferences) {
        if (diagListenerRegistered) return
        runCatching {
            prefs.registerOnSharedPreferenceChangeListener(diagPrefListener)
            diagListenerRegistered = true
        }
    }

    private fun attachRemotePrefs(registerSystemListener: Boolean) {
        runCatching {
            val prefs = getRemotePreferences(HookPreferences.REMOTE_PREFS_NAME)
            remotePrefs = prefs
            registerDiagListener(prefs)
            if (registerSystemListener) {
                prefs.registerOnSharedPreferenceChangeListener(prefListener)
            }
        }.onFailure { err ->
            log(Log.ERROR, TAG, "Failed to attach RemotePreferences", err)
        }
    }

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        super.onModuleLoaded(param)
        isSystemServerProcess = param.isSystemServer
        currentProcessName = param.processName
        HookDiagnosticTracker.recordProcessLoaded(
            processName = param.processName,
            isSystemServer = param.isSystemServer,
            frameworkName = frameworkName,
            apiVersion = apiVersion,
        )
        log(
            Log.INFO,
            TAG,
            "Loaded in process=${param.processName} isSystemServer=${param.isSystemServer} framework=$frameworkName API=$apiVersion",
        )
        val shouldListenPrefs = param.isSystemServer ||
            param.processName == FeatureRegistry.PKG_SYSTEMUI ||
            param.processName.startsWith(FeatureRegistry.PKG_VIVO_SYSTEMUI_PLUGIN) ||
            param.processName == FeatureRegistry.PKG_VIVO_MUSIC_WIDGET ||
            param.processName == FeatureRegistry.PKG_VIVO_AOD ||
            param.processName == FeatureRegistry.PKG_BBK_LAUNCHER ||
            param.processName == FeatureRegistry.PKG_VIVO_SMARTSHOT ||
            param.processName == FeatureRegistry.PKG_VIVO_UPSLIDE ||
            param.processName.startsWith(FeatureRegistry.PKG_VIVO_SPS) ||
            param.processName.startsWith(FeatureRegistry.PKG_VIVO_GAMECUBE) ||
            param.processName == FeatureRegistry.PKG_VIVO_GAMEWATCH ||
            param.processName.startsWith(FeatureRegistry.PKG_BBK_LAUNCHER) ||
            param.processName.startsWith(FeatureRegistry.PKG_AOSP_LAUNCHER) ||
            param.processName.startsWith(FeatureRegistry.PKG_SETTINGS) ||
            param.processName.startsWith(FeatureRegistry.PKG_VIVO_MOODCUBE)
        attachRemotePrefs(registerSystemListener = shouldListenPrefs)
        if (WorkbenchGates.isWorkbenchProcess(param.isSystemServer, param.processName)) {
            val cl = OriginHooksModule::class.java.classLoader ?: ClassLoader.getSystemClassLoader()
            WorkbenchGates.installCore(this, cl) { ensureRemotePrefs() }
        }
    }

    override fun onSystemServerStarting(param: XposedModuleInterface.SystemServerStartingParam) {
        super.onSystemServerStarting(param)
        isSystemServerProcess = true
        systemClassLoader = param.classLoader
        HookDiagnosticTracker.recordPackageLoaded("android")
        HookDiagnosticTracker.registerClassLoader(param.classLoader)
        installSystemServerHooks(param.classLoader, savedState = null)
    }

    override fun onPackageLoaded(param: XposedModuleInterface.PackageLoadedParam) {
        super.onPackageLoaded(param)
        HookDiagnosticTracker.registerClassLoader(param.defaultClassLoader)
        if (!param.isFirstPackage) {
            applySystemUiPluginHooks(param.defaultClassLoader)
            return
        }
        loadedPackageName = param.packageName
        loadedPackageClassLoader = param.defaultClassLoader
        loadedAppInfo = param.applicationInfo
        HookDiagnosticTracker.recordPackageLoaded(param.packageName)
        installPackageHooks(
            packageName = param.packageName,
            classLoader = param.defaultClassLoader,
            appInfo = param.applicationInfo,
            processName = currentProcessName.ifEmpty { param.packageName },
            savedState = null,
        )
        if (!(param.packageName == FeatureRegistry.PKG_VIVO_GAMECUBE && currentProcessName.endsWith(":daemon"))) {
            HookDiagnosticTracker.scheduleCheckinAsync({
                runCatching { ensureRemotePrefs()?.all?.size ?: -1 }.getOrDefault(-1)
            })
        }
    }

    override fun onHotReloading(param: XposedModuleInterface.HotReloadingParam): Boolean {
        log(Log.INFO, TAG, "Preparing hot reload (isSystemServer=$isSystemServerProcess pkg=$loadedPackageName)")
        runCatching {
            remotePrefs?.unregisterOnSharedPreferenceChangeListener(prefListener)
            remotePrefs?.unregisterOnSharedPreferenceChangeListener(diagPrefListener)
        }
        diagListenerRegistered = false
        touchDotHook?.cleanupForHotReload()
        ctsFrameworkHook?.cleanupForHotReload()
        flashNotifHook?.cleanupForHotReload()
        autoBypassChargeHook?.cleanupForHotReload()
        rogHudHook?.cleanupForHotReload()
        keepAccessibilityHook?.cleanupForHotReload()
        crtScreenOffHook?.cleanupForHotReload()
        gameCubePanelTempsHook?.cleanupForHotReload()
        gameCubePerfStatsHook?.cleanupForHotReload()
        musicCoverFlipHook?.cleanupForHotReload()
        musicIslandHook?.cleanupForHotReload()
        musicPlayPanelHook?.cleanupForHotReload()
        islandMusicWaveRealHook?.cleanupForHotReload()
        islandAllAppsHook?.cleanupForHotReload()
        islandSpringAnimHook?.cleanupForHotReload()
        chatBubblesSystemHook?.cleanupForHotReload()
        chatBubblesSystemUiHook?.cleanupForHotReload()
        customStatusBarHook?.cleanupForHotReload()
        randomPinPadHook?.cleanupForHotReload()
        windowStyleLauncherHook?.cleanupForHotReload()
        windowStyleLockscreenHook?.cleanupForHotReload()
        launcherCylinderHook?.cleanupForHotReload()
        launcherGraviboardHook?.cleanupForHotReload()
        statusBarDoubleTapHook?.cleanupForHotReload()
        systemFontHook?.cleanupForHotReload()
        lsposedIslandHook?.cleanupForHotReload()
        settingsHomeEntryHook?.cleanupForHotReload()
        volteVowifiHook?.cleanupForHotReload()
        dualSimSignalStackHook?.cleanupForHotReload()
        extinguishSystemHook?.cleanupForHotReload()
        extinguishUiHook?.cleanupForHotReload()
        extinguishGameCubeHook?.cleanupForHotReload()
        islandGlowHook?.cleanupForHotReload()
        islandLyricStripHook?.cleanupForHotReload()
        islandSystemEventsHook?.cleanupForHotReload()
        islandLauncherHook?.cleanupForHotReload()
        launcherGenieAnimHook?.cleanupForHotReload()
        aodMusicCoverHook?.cleanupForHotReload()
        hideRotationSuggestionHook?.cleanupForHotReload()
        hideDeviceAdminsHook?.cleanupForHotReload()
        corePatchHook?.cleanupForHotReload()
        installerLockerHook?.cleanupForHotReload()

        val saved = HashMap<String, Any>()
        saved["is_system_server"] = isSystemServerProcess
        saved["proc_name"] = currentProcessName
        systemClassLoader?.let { saved["sys_cl"] = it }
        loadedPackageName?.let { saved["pkg_name"] = it }
        loadedPackageClassLoader?.let { saved["pkg_cl"] = it }
        loadedAppInfo?.let { saved["app_info"] = it }
        synchronized(discoveredSystemUiPluginClassLoaders) {
            if (discoveredSystemUiPluginClassLoaders.isNotEmpty()) {
                saved["sysui_plugin_cls"] = discoveredSystemUiPluginClassLoaders.toList()
            }
        }
        synchronized(discoveredMusicWidgetClassLoaders) {
            if (discoveredMusicWidgetClassLoaders.isNotEmpty()) {
                saved["music_widget_cls"] = HashMap(discoveredMusicWidgetClassLoaders)
            }
        }
        touchDotHook?.exportState(saved)
        bgNetRestrictHook?.exportState(saved)
        forceStopHook?.exportState(saved)
        hideDevNotifHook?.exportState(saved)
        fcmFixSystemHook?.exportState(saved)
        launcherUnlockHook?.exportState(saved)
        aiToHistoryHook?.exportState(saved)
        wifiFlowHook?.exportState(saved)
        clipboardOverlayHook?.exportState(saved)
        flashNotifHook?.exportState(saved)
        autoBypassChargeHook?.exportState(saved)
        customStatusBarHook?.exportState(saved)
        extinguishSystemHook?.exportState(saved)
        param.setSavedInstanceState(saved)
        return true
    }

    override fun onHotReloaded(param: XposedModuleInterface.HotReloadedParam) {
        param.oldHookHandles.forEach { handle ->
            runCatching { handle.unhook() }
        }
        val saved = param.savedInstanceState as? Map<*, *>
        val wasSystem = saved?.get("is_system_server") as? Boolean ?: false
        val procName = saved?.get("proc_name") as? String ?: ""
        val sysCl = saved?.get("sys_cl") as? ClassLoader
        val pkgName = saved?.get("pkg_name") as? String
        val pkgCl = saved?.get("pkg_cl") as? ClassLoader
        val appInfo = saved?.get("app_info") as? ApplicationInfo

        isSystemServerProcess = wasSystem
        currentProcessName = procName
        systemClassLoader = sysCl
        loadedPackageName = pkgName
        loadedPackageClassLoader = pkgCl
        loadedAppInfo = appInfo

        val shouldListenPrefs = wasSystem ||
            pkgName == FeatureRegistry.PKG_SYSTEMUI ||
            pkgName == FeatureRegistry.PKG_VIVO_SYSTEMUI_PLUGIN ||
            pkgName == FeatureRegistry.PKG_VIVO_MUSIC_WIDGET ||
            pkgName == FeatureRegistry.PKG_VIVO_AOD ||
            pkgName == FeatureRegistry.PKG_BBK_LAUNCHER ||
            pkgName == FeatureRegistry.PKG_VIVO_SMARTSHOT ||
            pkgName == FeatureRegistry.PKG_VIVO_UPSLIDE ||
            pkgName == FeatureRegistry.PKG_VIVO_SPS ||
            pkgName?.startsWith(FeatureRegistry.PKG_VIVO_GAMECUBE) == true ||
            pkgName == FeatureRegistry.PKG_VIVO_GAMEWATCH ||
            pkgName?.startsWith(FeatureRegistry.PKG_BBK_LAUNCHER) == true ||
            pkgName?.startsWith(FeatureRegistry.PKG_AOSP_LAUNCHER) == true ||
            pkgName?.startsWith(FeatureRegistry.PKG_SETTINGS) == true ||
            pkgName?.startsWith(FeatureRegistry.PKG_VIVO_MOODCUBE) == true
        HookDiagnosticTracker.recordHotReloaded(
            processName = procName.ifEmpty { pkgName.orEmpty() },
            packageName = pkgName,
            isSystemServer = wasSystem,
            frameworkName = frameworkName,
            apiVersion = apiVersion,
        )
        attachRemotePrefs(registerSystemListener = shouldListenPrefs)

        if (wasSystem && sysCl != null) {
            installSystemServerHooks(sysCl, saved)
        } else if (pkgName != null) {
            installPackageHooks(pkgName, pkgCl, appInfo, procName.ifEmpty { pkgName }, saved)
        }
        log(Log.INFO, TAG, "Hot reload completed (isSystemServer=$wasSystem pkg=$pkgName API=$apiVersion)")
    }

    private fun installSystemServerHooks(classLoader: ClassLoader, savedState: Map<*, *>?) {
        val hook = TouchDotSystemHook(this) { ensureRemotePrefs() }
        touchDotHook = hook
        hook.install(classLoader)
        if (savedState != null) hook.restoreState(savedState)

        AutoEnableShowTouchesBootHook(this) { ensureRemotePrefs() }.install(classLoader)

        val bgNetHook = DisableBgNetRestrictHook(this) { ensureRemotePrefs() }
        bgNetRestrictHook = bgNetHook
        bgNetHook.install(classLoader)
        if (savedState != null) bgNetHook.restoreState(savedState)

        UnlockCnGmsHook(this) { ensureRemotePrefs() }.install(classLoader)
        val gmsHook = GmsGlobalHook(this) { ensureRemotePrefs() }
        gmsGlobalHook = gmsHook
        gmsHook.install(classLoader)

        val srsHook = SoftRebootSlideHook(this) { ensureRemotePrefs() }
        softRebootSlideHook = srsHook
        srsHook.installSystemServer(classLoader)

        val sfHook = SystemFontHook(this) { ensureRemotePrefs() }
        systemFontHook = sfHook
        sfHook.install(classLoader)
        if (savedState != null) sfHook.restoreState(savedState)

        val lslHook = LsposedIslandHook(this) { ensureRemotePrefs() }
        lsposedIslandHook = lslHook
        lslHook.installFramework(classLoader)

        val fsHook = ForceStopBridgeHook(this) { ensureRemotePrefs() }
        forceStopHook = fsHook
        fsHook.install(classLoader)
        if (savedState != null) fsHook.restoreState(savedState)

        val devNotifHook = HideDevModeNotifSystemHook(this) { ensureRemotePrefs() }
        hideDevNotifHook = devNotifHook
        devNotifHook.install(classLoader)
        if (savedState != null) devNotifHook.restoreState(savedState)

        val ctsHook = CtsFrameworkHook(this) { ensureRemotePrefs() }
        ctsFrameworkHook = ctsHook
        ctsHook.install(classLoader)

        val fcmHook = FcmFixSystemHook(this) { ensureRemotePrefs() }
        fcmFixSystemHook = fcmHook
        fcmHook.install(classLoader)
        if (savedState != null) fcmHook.restoreState(savedState)

        val launcherHook = UnlockThirdPartyLauncherHook(this) { ensureRemotePrefs() }
        launcherUnlockHook = launcherHook
        launcherHook.install(classLoader)
        if (savedState != null) launcherHook.restoreState(savedState)

        val domHook = BlockDomesticPromptsHook(this) { ensureRemotePrefs() }
        domesticPromptsHook = domHook
        domHook.install(classLoader)

        val flagSecureHook = DisableFlagSecureHook(this) { ensureRemotePrefs() }
        disableFlagSecureHook = flagSecureHook
        flagSecureHook.installSystemServer(classLoader)

        val silentRebootHook = BlockSilentRebootHook(this) { ensureRemotePrefs() }
        blockSilentRebootHook = silentRebootHook
        silentRebootHook.installSystemServer(classLoader)

        val ffHook = MultiFreeformHook(this) { ensureRemotePrefs() }
        multiFreeformHook = ffHook
        ffHook.install(classLoader)

        val privacyHook = VivoPrivacyControlHook(this) { ensureRemotePrefs() }
        vivoPrivacyControlHook = privacyHook
        privacyHook.install(classLoader)

        val saHook = StrongAuthTimeoutHook(this) { ensureRemotePrefs() }
        strongAuthTimeoutHook = saHook
        saHook.install(classLoader)

        val ffAllHook = ForceFreeformAllAppsHook(this) { ensureRemotePrefs() }
        forceFreeformAllAppsHook = ffAllHook
        ffAllHook.install(classLoader)

        val rsHook = RecentsStealthKeepAliveHook(this) { ensureRemotePrefs() }
        recentsStealthHook = rsHook
        rsHook.install(classLoader)

        val badgeHook = UniversalBadgeHook(this) { ensureRemotePrefs() }
        universalBadgeHook = badgeHook
        badgeHook.install(classLoader)

        val bubblesHook = ChatBubblesSystemHook(this) { ensureRemotePrefs() }
        chatBubblesSystemHook = bubblesHook
        bubblesHook.install(classLoader)

        val rotSuggestHook = HideRotationSuggestionHook(this) { ensureRemotePrefs() }
        hideRotationSuggestionHook = rotSuggestHook
        rotSuggestHook.install(classLoader)

        val hideAdminsHook = HideDeviceAdminsHook(this) { ensureRemotePrefs() }
        hideDeviceAdminsHook = hideAdminsHook
        hideAdminsHook.install(classLoader)

        val cpHook = CorePatchHook(this) { ensureRemotePrefs() }
        corePatchHook = cpHook
        cpHook.install(classLoader)

        val ilHook = InstallerLockerHook(this) { ensureRemotePrefs() }
        installerLockerHook = ilHook
        ilHook.install(classLoader)

        val audioHook = MultiAudioFocusHook(this) { ensureRemotePrefs() }
        multiAudioFocusHook = audioHook
        audioHook.install(classLoader)

        val flashHook = FlashNotificationHook(this) { ensureRemotePrefs() }
        flashNotifHook = flashHook
        flashHook.install(classLoader)
        if (savedState != null) flashHook.restoreState(savedState)

        val crtHook: CrtScreenOffCompat = if (OriginOs.useUpstreamCode()) {
            UpstreamCrtScreenOffHook(this) { ensureRemotePrefs() }
        } else {
            CrtScreenOffHook(this) { ensureRemotePrefs() }
        }
        crtScreenOffHook = crtHook
        crtHook.install(classLoader)

        val bypassHook = AutoBypassChargeHook(this) { ensureRemotePrefs() }
        autoBypassChargeHook = bypassHook
        bypassHook.install(classLoader)
        if (savedState != null) bypassHook.restoreState(savedState)

        val keepA11yHook = KeepAccessibilityHook(this) { ensureRemotePrefs() }
        keepAccessibilityHook = keepA11yHook
        keepA11yHook.install(classLoader)

        val hdrBoostHook = DisableHdrBoostHook(this) { ensureRemotePrefs() }
        disableHdrBoostHook = hdrBoostHook
        hdrBoostHook.install(classLoader)

        val smvHook = SafeMediaVolumeUnlockHook(this) { ensureRemotePrefs() }
        safeMediaVolumeHook = smvHook
        smvHook.install(classLoader)

        val extHook = ExtinguishSystemHook(this) { ensureRemotePrefs() }
        extinguishSystemHook = extHook
        if (savedState != null) extHook.restoreState(savedState)
        extHook.install(classLoader)

        WorkbenchGates.installSystemServer(this, classLoader) { ensureRemotePrefs() }
    }

    private fun installPackageHooks(
        packageName: String,
        classLoader: ClassLoader?,
        appInfo: ApplicationInfo?,
        processName: String,
        savedState: Map<*, *>?,
    ) {
        val compatUpstream = OriginOs.useUpstreamCode()
        log(
            Log.INFO,
            TAG,
            "OriginOS compat pkg=$packageName process=$processName version=${OriginOs.label()} " +
                "handlers=${if (compatUpstream) "upstream-v3.6.0" else "fork-os5"}",
        )
        when (packageName) {
            FeatureRegistry.PKG_VIVO_SMARTSHOT -> {
                SmartShotShowTouchesHook(this) { ensureRemotePrefs() }.install()
                val islandSmartShotHook = IslandAllAppsHook(this) { ensureRemotePrefs() }
                islandAllAppsHook = islandSmartShotHook
                islandSmartShotHook.installSmartShotBridge(classLoader)
                classLoader?.let { cl ->
                    val fsHook = DisableFlagSecureHook(this) { ensureRemotePrefs() }
                    disableFlagSecureHook = fsHook
                    fsHook.installCaptureHelper(cl)
                }
            }
            FeatureRegistry.PKG_BBK_UPDATER,
            FeatureRegistry.PKG_VIVO_DAEMON -> {
                BlockVivoOtaHook(this, packageName) { ensureRemotePrefs() }.install()
            }
            FeatureRegistry.PKG_SYSTEMUI -> {
                val cl = classLoader ?: return
                val aiHook = SystemUiAiToHistoryHook(this) { ensureRemotePrefs() }
                aiToHistoryHook = aiHook
                aiHook.install(cl)
                if (savedState != null) aiHook.restoreState(savedState)

                val flowHook = SystemUiWifiFlowHook(this) { ensureRemotePrefs() }
                wifiFlowHook = flowHook
                flowHook.install(cl)
                if (savedState != null) flowHook.restoreState(savedState)

                HideDevModeHoodSystemUiHook(this) { ensureRemotePrefs() }.install(cl)
                if (compatUpstream) {
                    UpstreamCtsSystemUiHomeHook(this) { ensureRemotePrefs() }.install(cl)
                } else {
                    CtsSystemUiHomeHook(this) { ensureRemotePrefs() }.install(cl)
                }

                val clipHook = ClipboardOverlayHook(this) { ensureRemotePrefs() }
                clipboardOverlayHook = clipHook
                clipHook.install(cl)
                if (savedState != null) clipHook.restoreState(savedState)

                val callHook: CompactCallCompat = if (compatUpstream) {
                    UpstreamCompactCallHeadsUpHook(this) { ensureRemotePrefs() }
                } else {
                    CompactCallHeadsUpHook(this) { ensureRemotePrefs() }
                }
                compactCallBannerHook = callHook
                callHook.install(cl)

                val fsHook = DisableFlagSecureHook(this) { ensureRemotePrefs() }
                disableFlagSecureHook = fsHook
                fsHook.installCaptureHelper(cl)

                val unlockUiHook = SysNotifUnlockUiHook(this) { ensureRemotePrefs() }
                sysNotifUnlockUiHook = unlockUiHook
                unlockUiHook.installSystemUiPlugin(cl)

                val lockHook = islandLockHook ?: LockIslandHook(this) { ensureRemotePrefs() }
                    .also { islandLockHook = it }
                lockHook.installSystemUi(cl)

                val islHook = IslandAllAppsHook(this) { ensureRemotePrefs() }
                islandAllAppsHook = islHook
                islHook.onPluginClassLoaderDiscovered = { pluginCl ->
                    applySystemUiPluginHooks(pluginCl)
                }
                islHook.installPlugin(cl)

                val springHook = IslandSpringAnimHook(this) { ensureRemotePrefs() }
                islandSpringAnimHook = springHook
                springHook.install(cl)

                val srsHook = SoftRebootSlideHook(this) { ensureRemotePrefs() }
                softRebootSlideHook = srsHook
                srsHook.installPlugin(cl)

                val gapHook = NotificationGapFixHook(this) { ensureRemotePrefs() }
                notificationGapFixHook = gapHook
                gapHook.install(cl)

                val sigHook = DualSimSignalStackHook(this) { ensureRemotePrefs() }
                dualSimSignalStackHook = sigHook
                sigHook.install(cl)

                val lslUiHook = LsposedIslandHook(this) { ensureRemotePrefs() }
                lsposedIslandHook = lslUiHook
                lslUiHook.installUi(cl, FeatureRegistry.PKG_SYSTEMUI)

                val aospHook = AospPanelsHook(this) { ensureRemotePrefs() }
                aospPanelsHook = aospHook
                aospHook.install(cl)

                val glowHook = IslandGlowHook(this) { ensureRemotePrefs() }
                islandGlowHook = glowHook
                glowHook.install(cl)

                // System Events also owns the merged ZeroXWare flashlight & Bluetooth cards.
                val sysEvHook: IslandSystemEventsCompat = if (compatUpstream) {
                    UpstreamIslandSystemEventsHook(this) { ensureRemotePrefs() }
                } else {
                    IslandSystemEventsHook(this) { ensureRemotePrefs() }
                }
                islandSystemEventsHook = sysEvHook
                sysEvHook.installSystemUi(cl, isPrimaryProcess = (processName == FeatureRegistry.PKG_SYSTEMUI))

                val aodHook = AodMusicCoverHook(this) { ensureRemotePrefs() }
                aodMusicCoverHook = aodHook
                aodHook.installKeyguardPlugin(cl)

                val flipHook: MusicCoverFlipCompat = if (compatUpstream) {
                    UpstreamMusicCoverFlipHook(this) { ensureRemotePrefs() }
                } else {
                    MusicCoverFlipHook(this) { ensureRemotePrefs() }
                }
                musicCoverFlipHook = flipHook
                flipHook.install(cl)

                if (processName == FeatureRegistry.PKG_SYSTEMUI) {
                    val lyricHook = IslandLyricStripHook(this) { ensureRemotePrefs() }
                    islandLyricStripHook = lyricHook
                    lyricHook.install(cl)

                    val extUiHook = ExtinguishUiHook(this) { ensureRemotePrefs() }
                    extinguishUiHook = extUiHook
                    extUiHook.install(cl)
                }

                listenForSystemUiPluginClassLoader()

                (savedState?.get("sysui_plugin_cls") as? List<*>)?.forEach { entry ->
                    val pluginCl = entry as? ClassLoader ?: return@forEach
                    applySystemUiPluginHooks(pluginCl)
                }

                val badgeSysUi = UniversalBadgeSystemUiHook(this) { ensureRemotePrefs() }
                universalBadgeSysUiHook = badgeSysUi
                badgeSysUi.install(cl)

                val headsUpHook = PerAppHeadsUpBlockHook(this) { ensureRemotePrefs() }
                perAppHeadsUpBlockHook = headsUpHook
                headsUpHook.install(cl)

                val bubblesUiHook = ChatBubblesSystemUiHook(this) { ensureRemotePrefs() }
                chatBubblesSystemUiHook = bubblesUiHook
                bubblesUiHook.install(cl)

                val lockNotifHook = KeepLockscreenNotifHook(this) { ensureRemotePrefs() }
                keepLockscreenNotifHook = lockNotifHook
                lockNotifHook.install(cl)

                val sbHook: CustomStatusBarCompat = if (compatUpstream) {
                    UpstreamCustomStatusBarHook(this) { ensureRemotePrefs() }
                } else {
                    CustomStatusBarHook(this) { ensureRemotePrefs() }
                }
                customStatusBarHook = sbHook
                sbHook.install(cl)
                if (savedState != null) sbHook.restoreState(savedState)

                val pinHook = RandomPinPadHook(this) { ensureRemotePrefs() }
                randomPinPadHook = pinHook
                pinHook.install(cl)

                val sbDtHook = StatusBarDoubleTapHook(this) { ensureRemotePrefs() }
                statusBarDoubleTapHook = sbDtHook
                sbDtHook.install(cl)

                WorkbenchGates.installCore(this, cl) { ensureRemotePrefs() }
                WorkbenchGates.installUi(this, cl) { ensureRemotePrefs() }
                WorkbenchDesktopEntry.install(this, cl) { ensureRemotePrefs() }
                if (!processName.contains(":")) {
                    runCatching {
                        windowStyleLockscreenHook = WindowStyleLockscreenHook(this).also { it.install(cl) }
                    }.onFailure { log(Log.WARN, TAG, "Window style lockscreen hook failed: ${it.message}") }
                }
            }
            FeatureRegistry.PKG_VIVO_UPSLIDE -> {
                val cl = classLoader ?: return
                val gestureHook: CtsVivoGestureCompat = if (compatUpstream) {
                    UpstreamCtsVivoGestureHook(this) { ensureRemotePrefs() }
                } else {
                    CtsVivoGestureHook(this) { ensureRemotePrefs() }
                }
                ctsVivoGestureHook = gestureHook
                gestureHook.install(cl)

                val rsHook = RecentsStealthKeepAliveHook(this) { ensureRemotePrefs() }
                recentsStealthHook = rsHook
                rsHook.installUpSlide(cl)

                WorkbenchGates.installCore(this, cl) { ensureRemotePrefs() }
            }
            FeatureRegistry.PKG_BBK_LAUNCHER,
            FeatureRegistry.PKG_AOSP_LAUNCHER -> {
                val cl = classLoader ?: return
                if (packageName == FeatureRegistry.PKG_BBK_LAUNCHER) {
                    val launcherHook = IslandLauncherHook(this) { ensureRemotePrefs() }
                    islandLauncherHook = launcherHook
                    launcherHook.install(cl)
                    val genieHook = LauncherGenieAnimHook(this) { ensureRemotePrefs() }
                    launcherGenieAnimHook = genieHook
                    genieHook.install(cl)
                }
                WorkbenchGates.installCore(this, cl) { ensureRemotePrefs() }
                if (WorkbenchGates.isUiProcess(processName)) {
                    WorkbenchGates.installUi(this, cl) { ensureRemotePrefs() }
                    WorkbenchLauncherEntryHook.install(this, cl) { ensureRemotePrefs() }
                }
                if (!processName.contains(":")) {
                    runCatching {
                        windowStyleLauncherHook = WindowStyleLauncherHook(this).also { it.install(cl) }
                        launcherCylinderHook = LauncherCylinderHook(this).also { it.install(cl) }
                        launcherGraviboardHook = LauncherGraviboardHook(this).also { it.install(cl) }
                        googleFeedHook = GoogleFeedLauncherHook(this) { ensureRemotePrefs() }.also { it.install(cl) }
                    }.onFailure { log(Log.WARN, TAG, "Launcher FX hooks failed: ${it.message}") }
                }
            }
            FeatureRegistry.PKG_VIVO_RECENTS -> {
                val cl = classLoader ?: return
                WorkbenchGates.installCore(this, cl) { ensureRemotePrefs() }
                if (WorkbenchGates.isUiProcess(processName)) {
                    WorkbenchGates.installUi(this, cl) { ensureRemotePrefs() }
                }
            }
            FeatureRegistry.PKG_VIVO_SYSTEMUI_PLUGIN -> {
                val cl = classLoader ?: return
                val unlockUiHook = SysNotifUnlockUiHook(this) { ensureRemotePrefs() }
                sysNotifUnlockUiHook = unlockUiHook
                unlockUiHook.installSystemUiPlugin(cl)

                val islHook = IslandAllAppsHook(this) { ensureRemotePrefs() }
                islandAllAppsHook = islHook
                islHook.installPlugin(cl)

                val lockHook = islandLockHook ?: LockIslandHook(this) { ensureRemotePrefs() }
                    .also { islandLockHook = it }
                lockHook.installPlugin(cl)

                val springHook = IslandSpringAnimHook(this) { ensureRemotePrefs() }
                islandSpringAnimHook = springHook
                springHook.install(cl)

                val waveHook: IslandMusicWaveCompat = if (compatUpstream) {
                    UpstreamIslandMusicWaveRealHook(this) { ensureRemotePrefs() }
                } else {
                    IslandMusicWaveRealHook(this) { ensureRemotePrefs() }
                }
                islandMusicWaveRealHook = waveHook
                waveHook.install(cl)

                val srsHook = SoftRebootSlideHook(this) { ensureRemotePrefs() }
                softRebootSlideHook = srsHook
                srsHook.installPlugin(cl)

                val lslPlHook = LsposedIslandHook(this) { ensureRemotePrefs() }
                lsposedIslandHook = lslPlHook
                lslPlHook.installUi(cl, FeatureRegistry.PKG_VIVO_SYSTEMUI_PLUGIN)

                val glowHook = IslandGlowHook(this) { ensureRemotePrefs() }
                islandGlowHook = glowHook
                glowHook.install(cl)

                val sysEvHook: IslandSystemEventsCompat = if (compatUpstream) {
                    UpstreamIslandSystemEventsHook(this) { ensureRemotePrefs() }
                } else {
                    IslandSystemEventsHook(this) { ensureRemotePrefs() }
                }
                islandSystemEventsHook = sysEvHook
                sysEvHook.installPlugin(cl)

                val aodHook = AodMusicCoverHook(this) { ensureRemotePrefs() }
                aodMusicCoverHook = aodHook
                aodHook.installKeyguardPlugin(cl)

                val flipHook: MusicCoverFlipCompat = if (compatUpstream) {
                    UpstreamMusicCoverFlipHook(this) { ensureRemotePrefs() }
                } else {
                    MusicCoverFlipHook(this) { ensureRemotePrefs() }
                }
                musicCoverFlipHook = flipHook
                flipHook.install(cl)

                WorkbenchGates.installCore(this, cl) { ensureRemotePrefs() }
            }
            FeatureRegistry.PKG_VIVO_AOD -> {
                val cl = classLoader ?: return
                val aodHook = AodMusicCoverHook(this) { ensureRemotePrefs() }
                aodMusicCoverHook = aodHook
                aodHook.installAod(cl)
            }
            FeatureRegistry.PKG_VIVO_MUSIC_WIDGET -> {
                val cl = classLoader ?: return
                val mHook = MusicIslandHook(this) { ensureRemotePrefs() }
                musicIslandHook = mHook
                mHook.install(cl, appInfo)

                val flipHook: MusicCoverFlipCompat = if (compatUpstream) {
                    UpstreamMusicCoverFlipHook(this) { ensureRemotePrefs() }
                } else {
                    MusicCoverFlipHook(this) { ensureRemotePrefs() }
                }
                musicCoverFlipHook = flipHook
                flipHook.install(cl)

                val panelHook = MusicPlayPanelHook(this) { ensureRemotePrefs() }
                musicPlayPanelHook = panelHook
                panelHook.install(cl)
                mHook.onPinChanged = { panelHook.forceRebindFromPin() }

                val lyricsHook = PlayerLyricsHook(this) { ensureRemotePrefs() }
                playerLyricsHook = lyricsHook
                lyricsHook.install(cl)
            }
            FeatureRegistry.PKG_SETTINGS -> {
                val cl = classLoader ?: return
                SysNotifUnlockUiHook(this) { ensureRemotePrefs() }.installSettingsApp(cl)
                val settingsEntryHook = SettingsHomeEntryHook(this) { ensureRemotePrefs() }
                settingsHomeEntryHook = settingsEntryHook
                settingsEntryHook.install(cl, appInfo)
                val vvHook = VolteVowifiHook(this) { ensureRemotePrefs() }
                volteVowifiHook = vvHook
                vvHook.install(cl)
                WorkbenchGates.installCore(this, cl) { ensureRemotePrefs() }
                WorkbenchGates.hookSettingsDeviceType(this, cl) { ensureRemotePrefs() }
                runCatching {
                    settingsCaskHook = SettingsCaskScrollHook(this).also { it.install(cl) }
                }.onFailure { log(Log.WARN, TAG, "Settings cask scroll hook failed: ${it.message}") }
            }
            FeatureRegistry.PKG_VIVO_MOODCUBE -> {
                val cl = classLoader ?: return
                runCatching {
                    windowStyleMoodCubeHook = WindowStyleMoodCubeHook(this).also { it.install(cl) }
                }.onFailure { log(Log.WARN, TAG, "MoodCube window style hook failed: ${it.message}") }
            }
            FeatureRegistry.PKG_GOOGLE_APP -> {
                val cl = classLoader ?: return
                CtsGoogleAppHook(this) { ensureRemotePrefs() }.install(cl, appInfo, processName)
            }
            FeatureRegistry.PKG_GMS -> {
                val cl = classLoader ?: return
                FcmFixGmsHook(this) { ensureRemotePrefs() }.install(cl, processName)
            }
            FeatureRegistry.PKG_VIVO_SPS -> {
                val cl = classLoader ?: return
                val silentRebootHook = BlockSilentRebootHook(this) { ensureRemotePrefs() }
                blockSilentRebootHook = silentRebootHook
                silentRebootHook.installVivoSps(cl)

                val mHook = MusicIslandHook(this) { ensureRemotePrefs() }
                musicIslandHook = mHook
                val panelHook = MusicPlayPanelHook(this) { ensureRemotePrefs() }
                musicPlayPanelHook = panelHook
                mHook.onPinChanged = { panelHook.forceRebindFromPin() }
                listenForMusicWidgetSpsClassLoader(mHook)

                (savedState?.get("music_widget_cls") as? Map<*, *>)?.forEach { (k, v) ->
                    val pluginCl = k as? ClassLoader ?: return@forEach
                    applyMusicWidgetPluginHooks(pluginCl, v as? String)
                }
            }
            FeatureRegistry.PKG_VIVO_GAMEWATCH -> {
                val cl = classLoader ?: return
                val ugmp = UltraGameModePlusHook(this) { ensureRemotePrefs() }
                ugmpHook = ugmp
                ugmp.installGameWatch(cl)
            }
            FeatureRegistry.PKG_VIVO_GAMECUBE -> {
                val cl = classLoader ?: return
                // Ultra Game Mode Plus v7.4 hooks (feature toggle, disabled by default).
                // Installed regardless of OS version; unsupported hooks skip safely.
                val ugmp = UltraGameModePlusHook(this) { ensureRemotePrefs() }
                ugmpHook = ugmp
                ugmp.installGameCube(cl, processName)
                // Skip :daemon process (GameDaemonService) — only hook :assistantui / main UI
                if (processName.endsWith(":daemon")) return
                val isOs7 = OriginOs.get() == OriginOs.Version.OS7
                val panelTempsHook = GameCubePanelTempsHook(this) { ensureRemotePrefs() }
                gameCubePanelTempsHook = panelTempsHook
                panelTempsHook.install(cl)
                // Installed after panel temps so the stats block can anchor
                // below the temperature chip row when both are enabled.
                val perfStatsHook = GameCubePerfStatsHook(this) { ensureRemotePrefs() }
                gameCubePerfStatsHook = perfStatsHook
                perfStatsHook.install(cl)
                val extGcHook = ExtinguishGameCubeHook(this) { ensureRemotePrefs() }
                extinguishGameCubeHook = extGcHook
                extGcHook.install(cl)
                // ROG HUD targets the OS5/6 GameCube layout (FpsManager is
                // absent in GameCube 15.x), so it stays OS5/6-only.
                if (!isOs7) {
                    val hudHook = RogRealtimeHudHook(this) { ensureRemotePrefs() }
                    rogHudHook = hudHook
                    hudHook.install(cl)
                }
                // OriginOS 7 (GameCube 15.x): built-in unlock / FI / SR custom
                // hooks conflict with the Ultra Game Mode Plus hooks only when
                // UGMP is enabled. Without UGMP they are installed alongside
                // panel temps + perf stats; enabling UGMP later disables the
                // shared unlock preference (auto-conflict rule).
                val ugmpEnabled = if (!isOs7) {
                    false
                } else {
                    runCatching {
                        ensureRemotePrefs()?.getBoolean(
                            HookPreferences.featureEnabledKey(
                                FeatureRegistry.FEATURE_ULTRA_GAME_MODE_PLUS,
                            ),
                            false,
                        ) == true
                    }.getOrDefault(false)
                }
                if (isOs7 && ugmpEnabled) {
                    log(Log.INFO, TAG, "OriginOS 7: UGMP enabled — built-in unlock/FI/SR skipped")
                    return
                }
                val unlockHook: GameCubeUnlockCompat = if (compatUpstream) {
                    UpstreamGameCubeUnlockHook(this) { ensureRemotePrefs() }
                } else {
                    GameCubeUnlockHook(this) { ensureRemotePrefs() }
                }
                gameCubeUnlockHook = unlockHook
                unlockHook.install(cl)
                val fiCustomHook = GameCubeFiCustomHook(this) { ensureRemotePrefs() }
                gameCubeFiCustomHook = fiCustomHook
                fiCustomHook.install(cl)
                val srCustomHook = GameCubeSrCustomHook(this) { ensureRemotePrefs() }
                gameCubeSrCustomHook = srCustomHook
                srCustomHook.install(cl)
                if (isOs7) {
                    log(Log.INFO, TAG, "OriginOS 7: installed panel temps + perf stats + unlock/FI/SR (UGMP off)")
                }
            }
            FeatureRegistry.PKG_PACKAGEINSTALLER -> {
                val cl = classLoader ?: return
                val cleanHook = CleanPackageInstallerHook(this) { ensureRemotePrefs() }
                cleanInstallerHook = cleanHook
                cleanHook.install(cl)
            }
            else -> {
                // KSU-family root manager UI spoof (only acts inside known manager apps).
                val cl = classLoader ?: return
                runCatching {
                    val ksuHook = KsuHideJailbreakHook(this) { ensureRemotePrefs() }
                    if (ksuHook.install(cl, packageName, appInfo)) {
                        ksuHideJailbreakHook = ksuHook
                    }
                }.onFailure { log(Log.WARN, TAG, "KSU hide hook failed: ${it.message}") }
            }
        }
    }

    private fun applySystemUiPluginHooks(pluginCl: ClassLoader) {
        discoveredSystemUiPluginClassLoaders.add(pluginCl)
        HookDiagnosticTracker.registerClassLoader(pluginCl)
        aiToHistoryHook?.tryHookPluginClassLoader(pluginCl)
        sysNotifUnlockUiHook?.installSystemUiPlugin(pluginCl)
        islandAllAppsHook?.installPlugin(pluginCl)
        islandLockHook?.installPlugin(pluginCl)
        islandSpringAnimHook?.install(pluginCl)
        islandMusicWaveRealHook?.install(pluginCl)
        softRebootSlideHook?.installPlugin(pluginCl)
        lsposedIslandHook?.installUi(pluginCl, FeatureRegistry.PKG_VIVO_SYSTEMUI_PLUGIN)
        islandGlowHook?.install(pluginCl)
        islandSystemEventsHook?.installPlugin(pluginCl)
        aodMusicCoverHook?.installKeyguardPlugin(pluginCl)
        musicCoverFlipHook?.install(pluginCl)
    }

    private fun applyMusicWidgetPluginHooks(pluginCl: ClassLoader, dexPath: String?) {
        val cleanPath = dexPath?.takeIf { it.isNotEmpty() }
        discoveredMusicWidgetClassLoaders[pluginCl] = cleanPath.orEmpty()
        HookDiagnosticTracker.registerClassLoader(pluginCl)
        musicIslandHook?.installSpsPlugin(pluginCl, cleanPath)
        musicCoverFlipHook?.install(pluginCl)
        musicPlayPanelHook?.install(pluginCl)
    }

    private fun listenForSystemUiPluginClassLoader() {
        runCatching {
            val baseDexCls = Class.forName("dalvik.system.BaseDexClassLoader")
            for (ctor in baseDexCls.declaredConstructors) {
                hook(ctor)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept { chain ->
                        val res = chain.proceed()
                        val cl = chain.thisObject as? ClassLoader
                        val firstArg = runCatching { chain.getArg(0)?.toString() }.getOrNull().orEmpty()
                        if (cl != null && firstArg.contains("SystemUIPlugin", ignoreCase = true)) {
                            applySystemUiPluginHooks(cl)
                        }
                        res
                    }
            }
            log(Log.INFO, TAG, "Listening for SystemUIPlugin ClassLoader (shared)")
        }.onFailure { err ->
            log(Log.WARN, TAG, "Failed to hook BaseDexClassLoader", err)
        }
    }

    private fun listenForMusicWidgetSpsClassLoader(mHook: MusicIslandHook) {
        runCatching {
            val baseDexCls = Class.forName("dalvik.system.BaseDexClassLoader")
            for (ctor in baseDexCls.declaredConstructors) {
                hook(ctor)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept { chain ->
                        val res = chain.proceed()
                        val cl = chain.thisObject as? ClassLoader
                        val firstArg = runCatching { chain.getArg(0)?.toString() }.getOrNull().orEmpty()
                        if (cl != null && firstArg.contains("musicwidgetmix", ignoreCase = true)) {
                            val dexPath = firstArg.substringBefore(':').takeIf { it.endsWith(".apk") || it.endsWith(".jar") }
                            applyMusicWidgetPluginHooks(cl, dexPath)
                        }
                        res
                    }
            }
            log(Log.INFO, TAG, "Listening for MusicWidgetMix ClassLoader in com.vivo.sps")
        }.onFailure { err ->
            log(Log.WARN, TAG, "Failed to hook BaseDexClassLoader in com.vivo.sps", err)
        }
    }

    companion object {
        private const val TAG = "OriginHooks"
    }
}
