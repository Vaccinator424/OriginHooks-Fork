package com.ultragamemode.plus.hooks;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedHelpers;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/* JADX INFO: loaded from: /data/user/0/ai.antigem/files/home/projects/ugmp/apkdex/classes.dex */
public final class AdrenoGpuPanelHook {
    public static final String GLOBAL_GPU_CFG_KEY = "ultra_gpu_active_cfg";
    public static final String GPU_CFG_FILENAME = "ultra_gpu_cfg";
    private static volatile long sSuppressClearUntilMs;

    private AdrenoGpuPanelHook() {
    }

    public static void hookGameCube(final ClassLoader classLoader) {
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "c1", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "S", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "j0", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "n0", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "m0", Context.class);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.controlpanel.GpuPanelView", "A", XC_MethodReplacement.DO_NOTHING);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.CommunicationProvider", "C", XC_MethodReplacement.DO_NOTHING);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.CommunicationProvider", "D", XC_MethodReplacement.DO_NOTHING);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.controlpanel.GpuPanelView", "H", Integer.TYPE, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook.1
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    if (XposedHelpers.getIntField(methodHookParam.thisObject, "p") == 3 || methodHookParam.args == null || methodHookParam.args.length <= 0) {
                        return;
                    }
                    methodHookParam.args[0] = 0;
                } catch (Throwable unused) {
                }
            }
        });
        try {
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.utils.q$b", "subscribe", XposedHelpers.findClass("io.reactivex.ObservableEmitter", classLoader), new XC_MethodReplacement() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook.2
                protected Object replaceHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    Object objCallMethod;
                    Object obj = (methodHookParam.args == null || methodHookParam.args.length <= 0) ? null : methodHookParam.args[0];
                    if (obj == null) {
                        return null;
                    }
                    ArrayList arrayList = new ArrayList();
                    try {
                        Object staticObjectField = XposedHelpers.getStaticObjectField(XposedHelpers.findClass("com.vivo.gameassistant.utils.q", classLoader), "b");
                        if (staticObjectField != null && (objCallMethod = XposedHelpers.callMethod(staticObjectField, "d", new Object[0])) != null) {
                            int iIntValue = ((Integer) XposedHelpers.callMethod(objCallMethod, "size", new Object[0])).intValue();
                            Class clsFindClass = XposedHelpers.findClass("com.vivo.gameassistant.controlpanel.AppAisrInfo", classLoader);
                            for (int i = 0; i < iIntValue; i++) {
                                Object objCallMethod2 = XposedHelpers.callMethod(objCallMethod, "valueAt", new Object[]{Integer.valueOf(i)});
                                if (objCallMethod2 != null) {
                                    String str = (String) XposedHelpers.getObjectField(objCallMethod2, "d");
                                    if (!TextUtils.isEmpty(str)) {
                                        Object objNewInstance = XposedHelpers.newInstance(clsFindClass, new Object[]{str, Boolean.FALSE});
                                        Object objCallMethod3 = XposedHelpers.callMethod(staticObjectField, "e", new Object[]{objCallMethod2});
                                        if (objCallMethod3 instanceof Boolean) {
                                            XposedHelpers.callMethod(objNewInstance, "W", new Object[]{(Boolean) objCallMethod3});
                                        }
                                        arrayList.add(objNewInstance);
                                    }
                                }
                            }
                        }
                    } catch (Throwable th) {
                        HookUtils.log("q$b safe subscribe fallback: " + th.getMessage());
                    }
                    try {
                        XposedHelpers.callMethod(obj, "onNext", new Object[]{arrayList});
                        XposedHelpers.callMethod(obj, "onComplete", new Object[0]);
                    } catch (Throwable unused) {
                    }
                    return null;
                }
            });
        } catch (Throwable th) {
            HookUtils.log("q$b RxJava crash guard skip: " + th.getMessage());
        }
        try {
            HookUtils.safeHook(classLoader, "fi.d0", "d", XposedHelpers.findClass("com.vivo.gameassistant.homegui.sideslide.controlcenter.switches.model.j", classLoader), View.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook.3
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    Object objCallMethod;
                    try {
                        Object obj = (methodHookParam.args == null || methodHookParam.args.length <= 0) ? null : methodHookParam.args[0];
                        if (obj != null && (objCallMethod = XposedHelpers.callMethod(obj, "o", new Object[0])) != null && "DISPLAY_SETTING".equals(objCallMethod.toString())) {
                            Object objectField = XposedHelpers.getObjectField(methodHookParam.thisObject, "b");
                            if (objectField != null) {
                                XposedHelpers.callMethod(objectField, "b", new Object[0]);
                            }
                            Object objectField2 = XposedHelpers.getObjectField(methodHookParam.thisObject, "i");
                            if (objectField2 == null) {
                                objectField2 = XposedHelpers.newInstance(XposedHelpers.findClass("ef.b", classLoader), new Object[0]);
                                XposedHelpers.setObjectField(methodHookParam.thisObject, "i", objectField2);
                            }
                            XposedHelpers.callMethod(objectField2, "c", new Object[]{200L});
                            methodHookParam.setResult((Object) null);
                        }
                    } catch (Throwable th2) {
                        HookUtils.log("DISPLAY_SETTING click bypass err: " + th2.getMessage());
                    }
                }
            });
        } catch (Throwable th2) {
            HookUtils.log("fi.d0 DISPLAY_SETTING hook skip: " + th2.getMessage());
        }
        HookUtils.safeHook(classLoader, "com.qti.acg.gpuprofile_manager.ProfileManager", "c", Context.class, String.class, List.class, new XC_MethodReplacement() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook.4
            protected Object replaceHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                Map map;
                try {
                    ArrayList arrayList = null;
                    Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, methodHookParam.args[0] instanceof Context ? (Context) methodHookParam.args[0] : null);
                    String str = methodHookParam.args[1] instanceof String ? (String) methodHookParam.args[1] : "";
                    List<HashMap> list = (List) methodHookParam.args[2];
                    if (contextResolveAssistantCtx != null && !TextUtils.isEmpty(str)) {
                        if (list != null) {
                            arrayList = new ArrayList(list.size());
                            for (HashMap map2 : list) {
                                if (map2 != null) {
                                    HashMap map3 = new HashMap();
                                    for (Object o : map2.entrySet()) {
                                        Map.Entry entry = (Map.Entry) o;
                                        if (entry.getKey() != null) {
                                            map3.put((String) entry.getKey(), entry.getValue() != null ? (String) entry.getValue() : "");
                                        }
                                    }
                                    arrayList.add(map3);
                                }
                            }
                        }
                        Class clsFindClass = XposedHelpers.findClass("com.qti.acg.gpuprofile_manager.a", classLoader);
                        XposedHelpers.callStaticMethod(clsFindClass, "h", new Class[]{Context.class, String.class, Object.class}, new Object[]{contextResolveAssistantCtx, str, XposedHelpers.callStaticMethod(clsFindClass, "e", new Class[]{Object.class, List.class}, new Object[]{XposedHelpers.callStaticMethod(clsFindClass, "g", new Class[]{Context.class, String.class}, new Object[]{contextResolveAssistantCtx, str}), arrayList})});
                        try {
                            XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.qti.acg.gpuprofile_manager.ProfileManager", classLoader), "nativeSaveProfile", new Object[]{(String) XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.qti.acg.gpuprofile_manager.ProfileIOUtils", classLoader), "h", new Object[]{contextResolveAssistantCtx, str})});
                        } catch (Throwable unused) {
                        }
                        if (arrayList != null && !arrayList.isEmpty() && (map = (Map) arrayList.get(0)) != null) {
                            AdrenoGpuPanelHook.publishProfile(contextResolveAssistantCtx, str, AdrenoGpuPanelHook.readSavedGpuMode(classLoader, contextResolveAssistantCtx, str), AdrenoGpuPanelHook.safeStr((String) map.get("MaxSamples")), AdrenoGpuPanelHook.safeStr((String) map.get("TextureMaxAniso")), AdrenoGpuPanelHook.safeStr((String) map.get("TextureFilteringQuality")), AdrenoGpuPanelHook.safeStr((String) map.get("MipLodBias")), "FALSE".equalsIgnoreCase(AdrenoGpuPanelHook.safeStr((String) map.get("DisablePrivateProfileData"))), false);
                        }
                        return Boolean.TRUE;
                    }
                    return Boolean.FALSE;
                } catch (Throwable th3) {
                    HookUtils.log("ProfileManager.c safe save err: " + th3.getMessage());
                    return Boolean.FALSE;
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.qti.acg.gpuprofile_manager.ProfileManager", "d", Context.class, new XC_MethodReplacement() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook.5
            protected Object replaceHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, methodHookParam.args[0] instanceof Context ? (Context) methodHookParam.args[0] : null);
                    if (contextResolveAssistantCtx != null) {
                        XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.qti.acg.gpuprofile_manager.b", classLoader), "c", new Object[]{contextResolveAssistantCtx});
                    }
                } catch (Throwable unused) {
                }
                return Boolean.TRUE;
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.controlpanel.GpuPanelView$a", "onClick", DialogInterface.class, Integer.TYPE, new XC_MethodReplacement() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook.6
            protected Object replaceHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                AdrenoGpuPanelHook.handleGpuPanelConfirm(classLoader, methodHookParam.thisObject, true);
                return null;
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.controlpanel.GpuPanelView$b", "onClick", DialogInterface.class, Integer.TYPE, new XC_MethodReplacement() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook.7
            protected Object replaceHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                AdrenoGpuPanelHook.handleGpuPanelConfirm(classLoader, methodHookParam.thisObject, false);
                return null;
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.controlpanel.GpuPanelView", "B", String.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook.8
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    String str = (methodHookParam.args == null || methodHookParam.args.length <= 0 || !(methodHookParam.args[0] instanceof String)) ? "" : (String) methodHookParam.args[0];
                    Context context = (Context) XposedHelpers.callMethod(methodHookParam.thisObject, "getContext", new Object[0]);
                    if (context == null || TextUtils.isEmpty(str) || XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.common.utils.m", classLoader), "k0", new Object[]{context, str}) != null) {
                        return;
                    }
                    XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.gameassistant.utils.i0", classLoader), "u1", new Object[]{context, str});
                    Intent launchIntentForPackage = context.getPackageManager().getLaunchIntentForPackage(str);
                    if (launchIntentForPackage != null) {
                        launchIntentForPackage.addFlags(268435456);
                        context.startActivity(launchIntentForPackage);
                    }
                    methodHookParam.setResult((Object) null);
                } catch (Throwable th3) {
                    HookUtils.log("GpuPanelView.B fallback err: " + th3.getMessage());
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.r", "I2", new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook.9
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                AdrenoGpuPanelHook.applySavedProfileForAssistantMgr(classLoader, methodHookParam.thisObject, false);
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.r", "E2", new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook.10
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                AdrenoGpuPanelHook.applySavedProfileForAssistantMgr(classLoader, methodHookParam.thisObject, false);
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.r", "O", Integer.TYPE, String.class, String.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook.11
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    if (System.currentTimeMillis() < AdrenoGpuPanelHook.sSuppressClearUntilMs) {
                        return;
                    }
                    AdrenoGpuPanelHook.clearActiveProfile(HookUtils.resolveAssistantCtx(classLoader, (Context) XposedHelpers.getObjectField(methodHookParam.thisObject, "U")));
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.log("Adreno GPU Display Settings (Real DEX Fields + Crash-Free ProfileManager + Vulkan/GLES Engine) active.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void handleGpuPanelConfirm(ClassLoader classLoader, Object obj, boolean z) {
        int i = 0;
        try {
            final String str = (String) XposedHelpers.getObjectField(obj, "a");
            final Object objectField = XposedHelpers.getObjectField(obj, "b");
            if (objectField != null && !TextUtils.isEmpty(str)) {
                Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, (Context) XposedHelpers.callMethod(objectField, "getContext", new Object[0]));
                int intField = XposedHelpers.getIntField(objectField, "p");
                try {
                    Object objectField2 = XposedHelpers.getObjectField(objectField, "s");
                    i = (objectField2 != null && intField == 3 && Boolean.TRUE.equals(XposedHelpers.callMethod(objectField2, "isChecked", new Object[0]))) ? 1 : 0;
                } catch (Throwable unused) {
                }
                try {
                    Object objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.gameassistant.i0", classLoader), "n", new Object[0]);
                    if (objCallStaticMethod != null) {
                        XposedHelpers.callMethod(objCallStaticMethod, "x", new Object[]{objectField});
                    }
                } catch (Throwable unused2) {
                }
                if (contextResolveAssistantCtx != null) {
                    try {
                        XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.common.utils.m", classLoader), "g", new Object[]{str, String.valueOf(intField), contextResolveAssistantCtx});
                    } catch (Throwable unused3) {
                    }
                }
                XposedHelpers.callMethod(objectField, "G", new Object[]{Integer.valueOf(intField)});
                applySavedProfileForGame(classLoader, contextResolveAssistantCtx, str, intField, true);
                try {
                    XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.gameassistant.utils.q", classLoader), "g", new Object[]{Integer.valueOf(i), str});
                } catch (Throwable unused4) {
                }
                if (z) {
                    sSuppressClearUntilMs = System.currentTimeMillis() + 6000;
                    new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { // from class: com.ultragamemode.plus.hooks.AdrenoGpuPanelHook$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            AdrenoGpuPanelHook.lambda$handleGpuPanelConfirm$0(objectField, str);
                        }
                    }, 1200L);
                    return;
                }
                return;
            }
            HookUtils.log("handleGpuPanelConfirm skip: null view or pkg");
        } catch (Throwable th) {
            HookUtils.log("handleGpuPanelConfirm err: " + th.getMessage());
        }
    }

    static /* synthetic */ void lambda$handleGpuPanelConfirm$0(Object obj, String str) {
        try {
            XposedHelpers.callMethod(obj, "B", new Object[]{str});
        } catch (Throwable th) {
            HookUtils.log("Delayed game relaunch err: " + th.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void applySavedProfileForAssistantMgr(ClassLoader classLoader, Object obj, boolean z) {
        try {
            Context contextResolveAssistantCtx = HookUtils.resolveAssistantCtx(classLoader, (Context) XposedHelpers.getObjectField(obj, "U"));
            String str = (String) XposedHelpers.getObjectField(obj, "P");
            if (contextResolveAssistantCtx != null && !TextUtils.isEmpty(str)) {
                applySavedProfileForGame(classLoader, contextResolveAssistantCtx, str, readSavedGpuMode(classLoader, contextResolveAssistantCtx, str), z);
            }
        } catch (Throwable unused) {
        }
    }

    /* JADX WARN: Code duplicated, block: B:25:0x00a1  */
    private static void applySavedProfileForGame(ClassLoader classLoader, Context context, String str, int i, boolean z) {
        boolean zEqualsIgnoreCase;
        String str2;
        String str3;
        String str4;
        String str5;
        if (context == null || TextUtils.isEmpty(str)) {
            return;
        }
        if (i == 1) {
            str2 = "4.0";
            zEqualsIgnoreCase = false;
            str3 = "Default";
            str4 = "-1.0";
            str5 = "4";
        } else if (i == 2) {
            str3 = "Balanced";
            str2 = "1.0";
            str4 = str2;
            zEqualsIgnoreCase = false;
            str5 = "";
        } else if (i != 3) {
            zEqualsIgnoreCase = false;
            str5 = "";
            str2 = str5;
            str3 = str2;
            str4 = str3;
        } else {
            try {
                List list = (List) XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.qti.acg.gpuprofile_manager.ProfileManager", classLoader), "b", new Object[]{context, str});
                if (list == null || list.isEmpty() || list.get(0) == null) {
                    zEqualsIgnoreCase = false;
                    str5 = "";
                    str2 = str5;
                    str3 = str2;
                    str4 = str3;
                } else {
                    Map map = (Map) list.get(0);
                    String strSafeStr = safeStr((String) map.get("MaxSamples"));
                    String strSafeStr2 = safeStr((String) map.get("TextureMaxAniso"));
                    String strSafeStr3 = safeStr((String) map.get("TextureFilteringQuality"));
                    String strSafeStr4 = safeStr((String) map.get("MipLodBias"));
                    zEqualsIgnoreCase = "FALSE".equalsIgnoreCase(safeStr((String) map.get("DisablePrivateProfileData")));
                    str2 = strSafeStr2;
                    str3 = strSafeStr3;
                    str4 = strSafeStr4;
                    str5 = strSafeStr;
                }
            } catch (Throwable th) {
                HookUtils.log("applySavedProfileForGame err: " + th.getMessage());
                return;
            }
        }
        publishProfile(context, str, i, str5, str2, str3, str4, zEqualsIgnoreCase, z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void publishProfile(Context context, String str, int i, String str2, String str3, String str4, String str5, boolean z, boolean z2) {
        if (context == null || TextUtils.isEmpty(str)) {
            return;
        }
        HookUtils.setSysPropSafe("debug.egl.force_msaa", "2".equals(str2) || "4".equals(str2) ? "true" : "false");
        String str6 = "pkg=" + sanitize(str) + "|mode=" + i + "|msaa=" + sanitize(str2) + "|aniso=" + sanitize(str3) + "|texq=" + sanitize(str4) + "|lod=" + sanitize(str5) + "|vrs=" + (z ? "1" : "0") + "|ds=" + (z2 ? "1" : "0");
        HookUtils.putGlobalIfChanged(context.getContentResolver(), GLOBAL_GPU_CFG_KEY, str6);
        HookUtils.writeBridgeFile(context, GPU_CFG_FILENAME, str6 + "\n");
        HookUtils.log("Adreno GPU profile active -> " + str6);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void clearActiveProfile(Context context) {
        HookUtils.setSysPropSafe("debug.egl.force_msaa", "false");
        if (context == null) {
            return;
        }
        HookUtils.putGlobalIfChanged(context.getContentResolver(), GLOBAL_GPU_CFG_KEY, "off");
        HookUtils.writeBridgeFile(context, GPU_CFG_FILENAME, "off\n");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int readSavedGpuMode(ClassLoader classLoader, Context context, String str) {
        try {
            Object objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.common.utils.m", classLoader), "Y", new Object[]{context, str});
            if (objCallStaticMethod instanceof Integer) {
                return ((Integer) objCallStaticMethod).intValue();
            }
            return 0;
        } catch (Throwable unused) {
            return 0;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String safeStr(String str) {
        return str == null ? "" : str.trim();
    }

    private static String sanitize(String str) {
        return safeStr(str).replace("|", "").replace("\n", "").replace("\r", "");
    }
}
