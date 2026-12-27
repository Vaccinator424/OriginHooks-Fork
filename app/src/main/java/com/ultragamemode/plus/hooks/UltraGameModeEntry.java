package com.ultragamemode.plus.hooks;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/* JADX INFO: loaded from: /data/user/0/ai.antigem/files/home/projects/ugmp/apkdex/classes.dex */
public final class UltraGameModeEntry implements IXposedHookLoadPackage {
    public static final String PKG_GAMECUBE = "com.vivo.gamecube";
    public static final String PKG_GAMEWATCH = "com.vivo.gamewatch";
    public static final String PROC_ASSISTANT_UI = "com.vivo.gamecube:assistantui";

    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        if (loadPackageParam == null || loadPackageParam.packageName == null) {
            return;
        }
        String str = loadPackageParam.packageName;
        if (PKG_GAMECUBE.equals(str) || PKG_GAMEWATCH.equals(str)) {
            HookUtils.log("v7.4 Full-Features + Real-DEX-Verified Engine loaded into " + str + " / " + loadPackageParam.processName);
            if (PKG_GAMECUBE.equals(str)) {
                Q2FrameInterpolationHook.hookGameCube(loadPackageParam.classLoader);
                Q2SuperResolutionHook.hookGameCube(loadPackageParam.classLoader);
                AdrenoGpuPanelHook.hookGameCube(loadPackageParam.classLoader);
                MonsterKplModeHook.hookGameCube(loadPackageParam.classLoader);
                Q2SidebarToolsHook.hookGameCube(loadPackageParam.classLoader);
                if (PROC_ASSISTANT_UI.equals(loadPackageParam.processName)) {
                    SidebarBlurHook.hookAssistantUi(loadPackageParam.classLoader);
                    return;
                }
                return;
            }
            if (PKG_GAMEWATCH.equals(str)) {
                Q2FrameInterpolationHook.hookGameWatch(loadPackageParam.classLoader);
                MonsterKplModeHook.hookGameWatch(loadPackageParam.classLoader);
            }
        }
    }
}
