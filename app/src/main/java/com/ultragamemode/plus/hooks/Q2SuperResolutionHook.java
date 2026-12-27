package com.ultragamemode.plus.hooks;

import android.content.ContentResolver;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedHelpers;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/* JADX INFO: loaded from: /data/user/0/ai.antigem/files/home/projects/ugmp/apkdex/classes.dex */
public final class Q2SuperResolutionHook {
    public static final String SELECTED_GAMES_FILENAME = "ultra_selected_games.txt";
    private static final int[] Q2_LIGHT_RECON_ON = {61072, 136, 512, 544, 128, 128, 128, 512, 512, 512, 1};
    private static final int[] Q2_LIGHT_RECON_OFF = {61072, 128, 512, 512, 128, 60784, 128, 512, 512, 512};
    private static final Set<String> NATIVE_XPQ_SAFE_GAMES = new HashSet(Arrays.asList("com.tencent.tmgp.codev", "com.hypergryph.endfield", "com.miHoYo.Yuanshen", "com.miHoYo.ys.bilibili", "com.miHoYo.yuanshencb", "com.miHoYo.GenshinImpact", "com.tencent.mf.uam", "com.proximabeta.mf.uamo", "com.tencent.tmgp.dfm", "com.garena.game.df", "com.proxima.dfm", "com.netease.l22", "com.netease.l22.vivo", "com.netease.nsh", "com.netease.nsh.vivo", "com.kurogame.mingchao", "com.kurogame.wutheringwaves.global"));
    private static volatile boolean sQ2LightTrackApplied = false;
    private static volatile String sActiveLightTrackPkg = "";
    private static volatile long sLastSyncMs = 0;

    private Q2SuperResolutionHook() {
    }

    private static Object buildSuperResEntry(ClassLoader classLoader, String str) {
        try {
            return XposedHelpers.findClass("uc.e", classLoader).getConstructor(String.class, String.class, String.class, Integer.TYPE, Integer.TYPE, Integer.TYPE, Integer.TYPE, Integer.TYPE, Double.TYPE, Double.TYPE, Double.TYPE, Double.TYPE, Integer.TYPE, Integer.TYPE, Integer.TYPE, Integer.TYPE, String.class, String.class, Integer.TYPE, String.class, Integer.TYPE).newInstance(str, str, "#", 2, 72, 144, 72, 144, Double.valueOf(85.0d), Double.valueOf(75.0d), Double.valueOf(85.0d), Double.valueOf(75.0d), 1, 48, 144, 0, "1.5K", "", 0, "", 144);
        } catch (Throwable th) {
            HookUtils.log("zc.e synth err: " + th.getMessage());
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Object ensureSuperResEntry(ClassLoader classLoader, String str) {
        if (TextUtils.isEmpty(str)) {
            return null;
        }
        try {
            List list = (List) XposedHelpers.getStaticObjectField(XposedHelpers.findClass("uc.f", classLoader), "a");
            if (list == null) {
                return null;
            }
            for (Object obj : list) {
                if (obj != null && str.equals(XposedHelpers.callMethod(obj, "s", new Object[0]))) {
                    if (XposedHelpers.getIntField(obj, "e") < 2) {
                        XposedHelpers.setIntField(obj, "e", 2);
                    }
                    XposedHelpers.setIntField(obj, "q", 0);
                    XposedHelpers.setIntField(obj, "t", 0);
                    if (XposedHelpers.getIntField(obj, "f") <= 0) {
                        XposedHelpers.setIntField(obj, "f", 72);
                    }
                    if (XposedHelpers.getIntField(obj, "g") <= 0) {
                        XposedHelpers.setIntField(obj, "g", 144);
                    }
                    Object objectField = XposedHelpers.getObjectField(obj, "r");
                    if (!(objectField instanceof String) || ((String) objectField).isEmpty()) {
                        XposedHelpers.setObjectField(obj, "r", "1.5K");
                    }
                    return obj;
                }
            }
            Object objBuildSuperResEntry = buildSuperResEntry(classLoader, str);
            if (objBuildSuperResEntry != null) {
                list.add(objBuildSuperResEntry);
            }
            return objBuildSuperResEntry;
        } catch (Throwable th) {
            HookUtils.log("ensureSuperResEntry err: " + th.getMessage());
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String resolveActivePkg(ClassLoader classLoader, String str) {
        if (!TextUtils.isEmpty(str)) {
            return str;
        }
        try {
            Object objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.gameassistant.r", classLoader), "V", new Object[0]);
            if (objCallStaticMethod != null) {
                Object objCallMethod = XposedHelpers.callMethod(objCallStaticMethod, "U0", new Object[0]);
                if ((objCallMethod instanceof String) && !TextUtils.isEmpty((String) objCallMethod)) {
                    return (String) objCallMethod;
                }
                return "";
            }
            return "";
        } catch (Throwable unused) {
            return "";
        }
    }

    private static boolean hasActiveUserGameFilter(ClassLoader classLoader, Context context, String str) {
        if (context == null || TextUtils.isEmpty(str)) {
            return false;
        }
        try {
            Object objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.gameassistant.gamefilter.c", classLoader), "k", new Object[0]);
            Object objCallMethod = objCallStaticMethod != null ? XposedHelpers.callMethod(objCallStaticMethod, "i", new Object[]{context, str}) : null;
            if (objCallMethod != null) {
                return Boolean.TRUE.equals(XposedHelpers.callMethod(objCallMethod, "isEnableUniversalFilter", new Object[0])) || Boolean.TRUE.equals(XposedHelpers.callMethod(objCallMethod, "isEnableVisualEnhancement", new Object[0]));
            }
            return false;
        } catch (Throwable unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isLightTrackEnabledForGame(ClassLoader classLoader, Context context, String str) {
        if (context == null || TextUtils.isEmpty(str)) {
            return false;
        }
        try {
            Object objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.common.utils.t0", classLoader), "e", new Object[0]);
            return objCallStaticMethod != null && Boolean.TRUE.equals(XposedHelpers.callMethod(objCallStaticMethod, "c", new Object[]{context, str}));
        } catch (Throwable unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void applyQ2LightTrack(ClassLoader classLoader, Context context, String str, boolean z) {
        if (context == null) {
            return;
        }
        try {
            Object objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass("zb.b", classLoader), "f", new Object[0]);
            if (objCallStaticMethod == null) {
                return;
            }
            boolean zHasActiveUserGameFilter = hasActiveUserGameFilter(classLoader, context, str);
            if (z) {
                sQ2LightTrackApplied = true;
                sActiveLightTrackPkg = str != null ? str : "";
                if (!zHasActiveUserGameFilter) {
                    XposedHelpers.callMethod(objCallStaticMethod, "l", new Object[]{context, 8, Q2_LIGHT_RECON_ON});
                }
                XposedHelpers.callMethod(objCallStaticMethod, "m", new Object[]{Boolean.TRUE, context});
                HookUtils.log("Q2 Hardware Light Reconstruction ON for " + str + " (userFilter=" + zHasActiveUserGameFilter + ")");
                return;
            }
            boolean z2 = sQ2LightTrackApplied;
            sQ2LightTrackApplied = false;
            sActiveLightTrackPkg = "";
            if (z2 && !zHasActiveUserGameFilter) {
                XposedHelpers.callMethod(objCallStaticMethod, "l", new Object[]{context, 8, Q2_LIGHT_RECON_OFF});
            }
            if (!zHasActiveUserGameFilter) {
                XposedHelpers.callMethod(objCallStaticMethod, "m", new Object[]{Boolean.FALSE, context});
            }
            HookUtils.log("Q2 Hardware Light Reconstruction OFF for " + str);
        } catch (Throwable th) {
            HookUtils.log("Q2 LightTrack apply err: " + th.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void scheduleLightTrackReassert(final ClassLoader classLoader, final Context context, final String str) {
        if (context == null || TextUtils.isEmpty(str)) {
            return;
        }
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                Q2SuperResolutionHook.lambda$scheduleLightTrackReassert$0(classLoader, str, context);
            }
        }, 650L);
    }

    static /* synthetic */ void lambda$scheduleLightTrackReassert$0(ClassLoader classLoader, String str, Context context) {
        try {
            if (str.equals(resolveActivePkg(classLoader, "")) && isLightTrackEnabledForGame(classLoader, context, str)) {
                applyQ2LightTrack(classLoader, context, str, true);
            }
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void syncSelectedGamesAsync(final Context context) {
        if (context == null) {
            return;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - sLastSyncMs < 15000) {
            return;
        }
        sLastSyncMs = jCurrentTimeMillis;
        final Context appContext = context.getApplicationContext() != null ? context.getApplicationContext() : context;
        new Thread(new Runnable() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                Q2SuperResolutionHook.lambda$syncSelectedGamesAsync$1(appContext);
            }
        }, "ultra-wl-sync").start();
    }

    static /* synthetic */ void lambda$syncSelectedGamesAsync$1(Context context) {
        try {
            ContentResolver contentResolver = context.getContentResolver();
            HookUtils.filterGlobalList(contentResolver, "xpq_whitelist_apps", NATIVE_XPQ_SAFE_GAMES);
            List<String> selectedGames = HookUtils.readSelectedGames(context);
            if (selectedGames.isEmpty()) {
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (String str : selectedGames) {
                HookUtils.ensureGlobalListContains(contentResolver, "vaa_whitelist_apps", str);
                HookUtils.ensureGlobalListContains(contentResolver, "vsr_whitelist_apps", str);
                sb.append(str).append('\n');
            }
            HookUtils.writeBridgeFile(context, SELECTED_GAMES_FILENAME, sb.toString());
            HookUtils.log("Synced " + selectedGames.size() + " Ultra Game Mode games to VAA/VSR whitelists & DE/CE bridge.");
        } catch (Throwable th) {
            HookUtils.log("syncSelectedGamesAsync err: " + th.getMessage());
        }
    }

    public static void hookGameCube(final ClassLoader classLoader) {
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "N0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.utils.o0", "l", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.utils.o0", "m", Context.class, String.class);
        HookUtils.safeReturnConst(classLoader, "com.vivo.gameassistant.frameinterpolation.i", "b", "1", Context.class, String.class);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.common.algorithem.b", "f", Context.class, String.class, String.class);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.common.algorithem.b", "h", Context.class, String.class, String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.algorithem.b", "b", String.class, String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.algorithem.b", "h", Context.class, String.class);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.superresolution.m", "e2", Integer.TYPE, Boolean.TYPE, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.1
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, (Context) XposedHelpers.getObjectField(methodHookParam.thisObject, "a"));
                    String strResolveActivePkg = Q2SuperResolutionHook.resolveActivePkg(classLoader, (String) XposedHelpers.getObjectField(methodHookParam.thisObject, "k"));
                    if (!TextUtils.isEmpty(strResolveActivePkg)) {
                        XposedHelpers.setObjectField(methodHookParam.thisObject, "k", strResolveActivePkg);
                    }
                    int iIntValue = 0;
                    if (methodHookParam.args != null && methodHookParam.args.length > 0 && (methodHookParam.args[0] instanceof Integer)) {
                        iIntValue = ((Integer) methodHookParam.args[0]).intValue();
                    }
                    if (iIntValue <= 0 || contextResolveAssistantCtx == null || TextUtils.isEmpty(strResolveActivePkg)) {
                        return;
                    }
                    HookUtils.ensureGlobalListContains(contextResolveAssistantCtx.getContentResolver(), "vaa_whitelist_apps", strResolveActivePkg);
                    HookUtils.log("VAA Anti-Flicker ON -> whitelisted & enabled for " + strResolveActivePkg);
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.r", "F2", Boolean.TYPE, String.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.2
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                Context contextResolveAssistantCtx;
                try {
                    boolean z = methodHookParam.args != null && methodHookParam.args.length > 0 && Boolean.TRUE.equals(methodHookParam.args[0]);
                    String str = (methodHookParam.args == null || methodHookParam.args.length <= 1 || !(methodHookParam.args[1] instanceof String)) ? "" : (String) methodHookParam.args[1];
                    if (!z || TextUtils.isEmpty(str) || (contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, (Context) XposedHelpers.getObjectField(methodHookParam.thisObject, "U"))) == null || ((Integer) XposedHelpers.callMethod(XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.common.utils.o0", classLoader), "h", new Object[0]), "f", new Object[]{contextResolveAssistantCtx, str})).intValue() <= 0) {
                        return;
                    }
                    HookUtils.ensureGlobalListContains(contextResolveAssistantCtx.getContentResolver(), "vaa_whitelist_apps", str);
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.utils.t0", "l", Context.class, String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.utils.t0", "m", Context.class);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.common.utils.t0", "h", Context.class, String.class);
        HookUtils.safeReturnFalse(classLoader, "kj.d", "v0", Double.TYPE);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.gamefilter.a", "Z", new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.3
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    if (Q2SuperResolutionHook.sQ2LightTrackApplied) {
                        methodHookParam.setResult((Object) null);
                        return;
                    }
                    if (Q2SuperResolutionHook.isLightTrackEnabledForGame(classLoader, HookUtils.resolveAssistantCtx(classLoader, (Context) XposedHelpers.getObjectField(methodHookParam.thisObject, "a")), Q2SuperResolutionHook.resolveActivePkg(classLoader, (String) XposedHelpers.getObjectField(methodHookParam.thisObject, "e")))) {
                        methodHookParam.setResult((Object) null);
                    }
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.gamefilter.a", "d0", new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.4
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                Object objCallStaticMethod;
                try {
                    Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, (Context) XposedHelpers.getObjectField(methodHookParam.thisObject, "a"));
                    String strResolveActivePkg = Q2SuperResolutionHook.resolveActivePkg(classLoader, (String) XposedHelpers.getObjectField(methodHookParam.thisObject, "e"));
                    if (!Q2SuperResolutionHook.sQ2LightTrackApplied || TextUtils.isEmpty(strResolveActivePkg) || !strResolveActivePkg.equals(Q2SuperResolutionHook.sActiveLightTrackPkg) || contextResolveAssistantCtx == null || (objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass("zb.b", classLoader), "f", new Object[0])) == null) {
                        return;
                    }
                    XposedHelpers.callMethod(objCallStaticMethod, "l", new Object[]{contextResolveAssistantCtx, 8, Q2SuperResolutionHook.Q2_LIGHT_RECON_ON});
                    XposedHelpers.callMethod(objCallStaticMethod, "m", new Object[]{Boolean.TRUE, contextResolveAssistantCtx});
                } catch (Throwable unused) {
                }
            }
        });
        XC_MethodHook xpqReadHook = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.5
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    List<String> selectedGames = HookUtils.readSelectedGames((methodHookParam.args == null || methodHookParam.args.length <= 0 || !(methodHookParam.args[0] instanceof Context)) ? null : (Context) methodHookParam.args[0]);
                    if (selectedGames.isEmpty()) {
                        return;
                    }
                    LinkedHashSet linkedHashSet = new LinkedHashSet();
                    Object result = methodHookParam.getResult();
                    if (result instanceof List) {
                        for (Object obj : (List) result) {
                            if ((obj instanceof String) && !TextUtils.isEmpty((String) obj)) {
                                linkedHashSet.add((String) obj);
                            }
                        }
                    }
                    linkedHashSet.addAll(selectedGames);
                    methodHookParam.setResult(new ArrayList(linkedHashSet));
                } catch (Throwable unused) {
                }
            }
        };
        HookUtils.safeHook(classLoader, "com.vivo.common.utils.t0", "f", Context.class, xpqReadHook);
        // OriginOS 6: the XPQ whitelist reader moved from t0.f(Context) to n0.d(Context).
        HookUtils.safeHook(classLoader, "com.vivo.common.utils.n0", "d", Context.class, xpqReadHook);
        XC_MethodReplacement xpqWhitelistHook = new XC_MethodReplacement() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.6
            protected Object replaceHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, methodHookParam.args[0] instanceof Context ? (Context) methodHookParam.args[0] : null);
                    int iIntValue = methodHookParam.args[1] instanceof Integer ? ((Integer) methodHookParam.args[1]).intValue() : 0;
                    String strResolveActivePkg = Q2SuperResolutionHook.resolveActivePkg(classLoader, methodHookParam.args[2] instanceof String ? (String) methodHookParam.args[2] : "");
                    if (contextResolveAssistantCtx == null) {
                        return null;
                    }
                    ContentResolver contentResolver = contextResolveAssistantCtx.getContentResolver();
                    boolean zContains = Q2SuperResolutionHook.NATIVE_XPQ_SAFE_GAMES.contains(strResolveActivePkg);
                    if (iIntValue > 0) {
                        if (zContains) {
                            HookUtils.ensureGlobalListContains(contentResolver, "xpq_whitelist_apps", strResolveActivePkg);
                            Settings.Global.putInt(contentResolver, "xpq_value_from_gamecube", iIntValue);
                            HookUtils.log("Ray Tracing (Native XPQ + Q2 LightRecon) ON -> " + strResolveActivePkg);
                        } else {
                            if (!TextUtils.isEmpty(strResolveActivePkg)) {
                                HookUtils.removeFromGlobalList(contentResolver, "xpq_whitelist_apps", strResolveActivePkg);
                            }
                            Settings.Global.putInt(contentResolver, "xpq_value_from_gamecube", 0);
                            HookUtils.log("Ray Tracing (Crash-Free Q2 LightRecon) ON -> " + strResolveActivePkg);
                        }
                        Q2SuperResolutionHook.applyQ2LightTrack(classLoader, contextResolveAssistantCtx, strResolveActivePkg, true);
                    } else {
                        Settings.Global.putInt(contentResolver, "xpq_value_from_gamecube", 0);
                        if (!TextUtils.isEmpty(strResolveActivePkg) && !zContains) {
                            HookUtils.removeFromGlobalList(contentResolver, "xpq_whitelist_apps", strResolveActivePkg);
                        }
                        Q2SuperResolutionHook.applyQ2LightTrack(classLoader, contextResolveAssistantCtx, strResolveActivePkg, false);
                    }
                    return null;
                } catch (Throwable th) {
                    HookUtils.log("t0.m hook err: " + th.getMessage());
                }
                return null;
            }
        };
        HookUtils.safeHook(classLoader, "com.vivo.common.utils.t0", "n", Context.class, Integer.TYPE, String.class, Boolean.TYPE, xpqWhitelistHook);
        // OriginOS 6: the XPQ whitelist writer moved from com.vivo.common.utils.t0.n(Context,int,String,boolean)
        // to com.vivo.common.utils.n0.h(Context,int,String).
        HookUtils.safeHook(classLoader, "com.vivo.common.utils.n0", "h", Context.class, Integer.TYPE, String.class, xpqWhitelistHook);
        HookUtils.safeHook(classLoader, "kj.d", "w0", Integer.TYPE, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.7
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, (Context) XposedHelpers.getObjectField(methodHookParam.thisObject, "a"));
                    if (contextResolveAssistantCtx != null) {
                        XposedHelpers.setObjectField(methodHookParam.thisObject, "a", contextResolveAssistantCtx);
                    }
                    String strResolveActivePkg = Q2SuperResolutionHook.resolveActivePkg(classLoader, (String) XposedHelpers.getObjectField(methodHookParam.thisObject, "b"));
                    if (TextUtils.isEmpty(strResolveActivePkg)) {
                        return;
                    }
                    XposedHelpers.setObjectField(methodHookParam.thisObject, "b", strResolveActivePkg);
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "kj.d", "A0", Context.class, Integer.TYPE, String.class, Boolean.TYPE, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.8
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, methodHookParam.args[0] instanceof Context ? (Context) methodHookParam.args[0] : null);
                    if (contextResolveAssistantCtx != null) {
                        methodHookParam.args[0] = contextResolveAssistantCtx;
                    }
                    String strResolveActivePkg = Q2SuperResolutionHook.resolveActivePkg(classLoader, methodHookParam.args[2] instanceof String ? (String) methodHookParam.args[2] : "");
                    if (TextUtils.isEmpty(strResolveActivePkg)) {
                        return;
                    }
                    methodHookParam.args[2] = strResolveActivePkg;
                    XposedHelpers.setObjectField(methodHookParam.thisObject, "b", strResolveActivePkg);
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "kj.d", "r0", Boolean.TYPE, String.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.9
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    if (Boolean.TRUE.equals(methodHookParam.args[0])) {
                        String strResolveActivePkg = Q2SuperResolutionHook.resolveActivePkg(classLoader, methodHookParam.args[1] instanceof String ? (String) methodHookParam.args[1] : "");
                        if (TextUtils.isEmpty(strResolveActivePkg)) {
                            return;
                        }
                        methodHookParam.args[1] = strResolveActivePkg;
                    }
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.r", "M0", new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.10
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Object result = methodHookParam.getResult();
                    if (result != null && TextUtils.isEmpty((String) XposedHelpers.getObjectField(result, "b"))) {
                        String str = (String) XposedHelpers.getObjectField(methodHookParam.thisObject, "P");
                        if (TextUtils.isEmpty(str)) {
                            return;
                        }
                        XposedHelpers.setObjectField(result, "b", str);
                    }
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.r", "E2", new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.11
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, (Context) XposedHelpers.getObjectField(methodHookParam.thisObject, "U"));
                    String str = (String) XposedHelpers.getObjectField(methodHookParam.thisObject, "P");
                    if (contextResolveAssistantCtx == null || TextUtils.isEmpty(str) || !Boolean.TRUE.equals(XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.gameassistant.utils.i0", classLoader), "r0", new Object[]{contextResolveAssistantCtx}))) {
                        return;
                    }
                    XposedHelpers.callMethod(methodHookParam.thisObject, "f2", new Object[]{Boolean.TRUE, str});
                    Q2SuperResolutionHook.scheduleLightTrackReassert(classLoader, contextResolveAssistantCtx, str);
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.r", "I2", new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.12
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, (Context) XposedHelpers.getObjectField(methodHookParam.thisObject, "U"));
                    String str = (String) XposedHelpers.getObjectField(methodHookParam.thisObject, "P");
                    Q2SuperResolutionHook.syncSelectedGamesAsync(contextResolveAssistantCtx);
                    Q2SuperResolutionHook.scheduleLightTrackReassert(classLoader, contextResolveAssistantCtx, str);
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.r", "O", Integer.TYPE, String.class, String.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.13
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, (Context) XposedHelpers.getObjectField(methodHookParam.thisObject, "U"));
                    String str = (methodHookParam.args == null || methodHookParam.args.length <= 1 || !(methodHookParam.args[1] instanceof String)) ? "" : (String) methodHookParam.args[1];
                    if (!Q2SuperResolutionHook.sQ2LightTrackApplied || contextResolveAssistantCtx == null) {
                        return;
                    }
                    Q2SuperResolutionHook.applyQ2LightTrack(classLoader, contextResolveAssistantCtx, str, false);
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "k1", Context.class, String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "u0", String.class);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.utils.i0", "l1", String.class);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.qchip.QSuperResolutionView", "h", new XC_MethodReplacement() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.14
            protected Object replaceHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Object objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.gameassistant.r", classLoader), "V", new Object[0]);
                    Object objCallMethod = objCallStaticMethod != null ? XposedHelpers.callMethod(objCallStaticMethod, "D0", new Object[0]) : null;
                    XposedHelpers.callMethod(methodHookParam.thisObject, "setCurrentUI", new Object[]{Integer.valueOf(objCallMethod != null ? ((Integer) XposedHelpers.callMethod(objCallMethod, "f1", new Object[0])).intValue() : 0)});
                } catch (Throwable th) {
                    HookUtils.log("QSuperResolutionView.h err: " + th.getMessage());
                }
                return null;
            }
        });
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.superresolution.r", "e", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.superresolution.r", "f", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.superresolution.r", "f", String.class);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.superresolution.a", "n", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.superresolution.m", "G1", new Object[0]);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.superresolution.m", "L1", new Object[0]);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.superresolution.m", "D1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.superresolution.m", "B1", String.class, Boolean.TYPE);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.superresolution.m", "I1", new Object[0]);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.superresolution.m", "N1", Integer.TYPE);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.superresolution.m", "O1", String.class, Integer.TYPE);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.superresolution.m", "P1", String.class);
        HookUtils.safeReturnConst(classLoader, "com.vivo.gameassistant.superresolution.m", "g1", 0, String.class);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.superresolution.m", "g2", Context.class, String.class, Boolean.TYPE, Boolean.TYPE, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.15
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    if (methodHookParam.args != null && methodHookParam.args.length >= 3) {
                        Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, methodHookParam.args[0] instanceof Context ? (Context) methodHookParam.args[0] : null);
                        String strResolveActivePkg = Q2SuperResolutionHook.resolveActivePkg(classLoader, methodHookParam.args[1] instanceof String ? (String) methodHookParam.args[1] : "");
                        if (!Boolean.TRUE.equals(methodHookParam.args[2]) || contextResolveAssistantCtx == null || TextUtils.isEmpty(strResolveActivePkg)) {
                            return;
                        }
                        HookUtils.ensureGlobalListContains(contextResolveAssistantCtx.getContentResolver(), "vsr_whitelist_apps", strResolveActivePkg);
                    }
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.superresolution.m", "w1", String.class, Boolean.TYPE, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SuperResolutionHook.16
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                Object objEnsureSuperResEntry = Q2SuperResolutionHook.ensureSuperResEntry(classLoader, (methodHookParam.args == null || methodHookParam.args.length <= 0 || !(methodHookParam.args[0] instanceof String)) ? "" : (String) methodHookParam.args[0]);
                if (objEnsureSuperResEntry != null) {
                    try {
                        Object objectField = XposedHelpers.getObjectField(methodHookParam.thisObject, "A");
                        if (objectField != null) {
                            XposedHelpers.callMethod(objectField, "r", new Object[]{objEnsureSuperResEntry});
                        }
                    } catch (Throwable unused) {
                    }
                }
            }
        });
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.frameinterpolation.i", "m", Context.class, String.class);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.superresolution.m", "E1", String.class);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.frameinterpolation.h", "s0", Integer.TYPE, XC_MethodReplacement.DO_NOTHING);
        HookUtils.log("Q2 Hardware 1.5K SR (Real DEX Fields + All Modes), Persistent Dual-Engine Ray Tracing & VAA active.");
    }
}
