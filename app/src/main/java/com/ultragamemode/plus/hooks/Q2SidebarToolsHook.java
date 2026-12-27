package com.ultragamemode.plus.hooks;

import android.content.Context;
import android.text.TextUtils;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/* JADX INFO: loaded from: /data/user/0/ai.antigem/files/home/projects/ugmp/apkdex/classes.dex */
public final class Q2SidebarToolsHook {
    private static final Set<String> PASS_THROUGH_FUNCS = new HashSet(Arrays.asList("GAME_WATCH_HOOK", "game_watch_hook", "GAME_FILTER_FOR_IRIS", "game_filter_for_iris", "AI_RESOLUTION", "ai_resolution", "AUTO_RESOLUTION", "auto_resolution", "GAME_MANIPULATION_COMPETITION_PARAM", "game_manipulation_competition_param"));

    private Q2SidebarToolsHook() {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Boolean classifyFunction(String str) {
        if (str == null) {
            return null;
        }
        String upperCase = str.toUpperCase();
        if (upperCase.contains("BLACK_LIST") || upperCase.contains("BLACK_IRIS") || upperCase.contains("HIGH_FPS_LIMIT")) {
            return Boolean.FALSE;
        }
        Set<String> set = PASS_THROUGH_FUNCS;
        if (set.contains(str) || set.contains(upperCase)) {
            return null;
        }
        return Boolean.TRUE;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String resolveActivePkg(ClassLoader classLoader) {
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

    /* JADX INFO: Access modifiers changed from: private */
    public static Context resolveAssistantCtx(ClassLoader classLoader, Context context) {
        return HookUtils.resolveAssistantCtx(classLoader, context);
    }

    public static void hookGameCube(final ClassLoader classLoader) {
        String str = "dd.b";
        String str2 = "i";
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "I0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "h1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.electronic.a", "e", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.electronic.a", "d", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "x0", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "b2", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "d2", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "V", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "L0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.gamemanipulation.a", "d", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.gamemanipulation.a", "e", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.gamemanipulation.a", "f", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.gamemanipulation.a", "g", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.gamemanipulation.b", "g", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.gamemanipulation.b", "f", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.gamemanipulation.b", "i", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.gamemanipulation.b", "j", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.gamemanipulation.b", "l", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.gamemanipulation.f", "h", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.samplingrate.i", "o", String.class);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.samplingrate.i", "d", String.class);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.samplingrate.i", "f", String.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SidebarToolsHook.1
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Object result = methodHookParam.getResult();
                    int iIntValue = result instanceof Integer ? ((Integer) result).intValue() : 1;
                    int iMax = Math.max(iIntValue, Math.max(((Integer) XposedHelpers.callMethod(XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.common.a", classLoader), "q", new Object[0]), "I", new Object[0])).intValue(), 1));
                    if (iMax != iIntValue) {
                        methodHookParam.setResult(Integer.valueOf(iMax));
                    }
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.samplingrate.i", "i", Context.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SidebarToolsHook.2
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Object result = methodHookParam.getResult();
                    int iIntValue = result instanceof Integer ? ((Integer) result).intValue() : 1;
                    int iMax = Math.max(iIntValue, Math.max(((Integer) XposedHelpers.callMethod(XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.common.a", classLoader), "q", new Object[0]), "I", new Object[0])).intValue(), 1));
                    if (iMax != iIntValue) {
                        methodHookParam.setResult(Integer.valueOf(iMax));
                    }
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.samplingrate.i", "l", Context.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SidebarToolsHook.3
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                Object objCallStaticMethod;
                int iMax;
                try {
                    Object result = methodHookParam.getResult();
                    int iIntValue = result instanceof Integer ? ((Integer) result).intValue() : -1;
                    Context context = (methodHookParam.args == null || methodHookParam.args.length <= 0 || !(methodHookParam.args[0] instanceof Context)) ? null : (Context) methodHookParam.args[0];
                    String strResolveActivePkg = Q2SidebarToolsHook.resolveActivePkg(classLoader);
                    if (context == null || strResolveActivePkg.isEmpty() || (objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.common.gamemanipulation.b", classLoader), "d", new Object[0])) == null || !Boolean.TRUE.equals(XposedHelpers.callMethod(objCallStaticMethod, "e", new Object[]{context, strResolveActivePkg})) || (iMax = Math.max(iIntValue, Math.max(((Integer) XposedHelpers.callMethod(XposedHelpers.callStaticMethod(XposedHelpers.findClass("com.vivo.common.a", classLoader), "q", new Object[0]), "I", new Object[0])).intValue(), 1))) == iIntValue) {
                        return;
                    }
                    methodHookParam.setResult(Integer.valueOf(iMax));
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.samplingrate.i", "r", Integer.TYPE, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SidebarToolsHook.4
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Object objectField = XposedHelpers.getObjectField(methodHookParam.thisObject, "a");
                    Object objectField2 = XposedHelpers.getObjectField(methodHookParam.thisObject, "b");
                    if (objectField == null || objectField2 == null) {
                        Class<?> cls = Class.forName("com.vivo.framework.touchscreen.TouchScreenManager");
                        Object objInvoke = cls.getMethod("getInstance", new Class[0]).invoke(null, new Object[0]);
                        XposedHelpers.setObjectField(methodHookParam.thisObject, "a", cls);
                        XposedHelpers.setObjectField(methodHookParam.thisObject, "b", objInvoke);
                    }
                } catch (Throwable unused) {
                }
            }
        });
        XC_MethodHook xC_MethodHook = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SidebarToolsHook.5
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                Context contextResolveAssistantCtx;
                try {
                    Object objectField = XposedHelpers.getObjectField(methodHookParam.thisObject, "a");
                    Object objectField2 = XposedHelpers.getObjectField(methodHookParam.thisObject, "c");
                    if ((objectField == null || objectField2 == null) && (contextResolveAssistantCtx = Q2SidebarToolsHook.resolveAssistantCtx(classLoader, null)) != null) {
                        XposedHelpers.setObjectField(methodHookParam.thisObject, "a", contextResolveAssistantCtx);
                        try {
                            XposedHelpers.setObjectField(methodHookParam.thisObject, "c", XposedHelpers.newInstance(XposedHelpers.findClass("com.google.gson.Gson", classLoader), new Object[0]));
                        } catch (Throwable unused) {
                        }
                        XposedHelpers.setObjectField(methodHookParam.thisObject, "b", XposedHelpers.callMethod(XposedHelpers.newInstance(XposedHelpers.findClass("com.vivo.gameassistant.homegui.sideslide.panels.performance.samplingrate.c$a", classLoader), new Object[]{methodHookParam.thisObject}), "getType", new Object[0]));
                    }
                } catch (Throwable unused2) {
                }
            }
        };
        try {
            Class clsFindClass = XposedHelpers.findClass("com.vivo.gameassistant.homegui.sideslide.panels.performance.samplingrate.SamplingRateType", classLoader);
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.samplingrate.c", "f", String.class, xC_MethodHook);
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.samplingrate.c", "k", String.class, clsFindClass, xC_MethodHook);
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.samplingrate.c", "l", String.class, clsFindClass, xC_MethodHook);
        } catch (Throwable th) {
            HookUtils.log("samplingrate.c hook skip: " + th.getMessage());
        }
        try {
            XposedBridge.hookAllConstructors(XposedHelpers.findClass("wh.k", classLoader), new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SidebarToolsHook.6
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    if (methodHookParam.args == null || methodHookParam.args.length < 9) {
                        return;
                    }
                    methodHookParam.args[1] = Boolean.TRUE;
                    methodHookParam.args[2] = Boolean.TRUE;
                    methodHookParam.args[3] = Boolean.TRUE;
                    methodHookParam.args[4] = Boolean.TRUE;
                    methodHookParam.args[5] = Boolean.TRUE;
                    methodHookParam.args[7] = Boolean.TRUE;
                    methodHookParam.args[8] = Boolean.TRUE;
                }
            });
            String[] strArr = {"a", "c", "d", "e", "f", "g", "h"};
            for (int i = 0; i < 7; i++) {
                HookUtils.safeReturnTrue(classLoader, "wh.k", strArr[i], new Object[0]);
            }
        } catch (Throwable th4) {
            HookUtils.log("wh.k hook skip: " + th4.getMessage());
        }
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "i1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "j1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "k1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "A1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "p1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "L1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "y0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "Q0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "g1", new Object[0]);
        HookUtils.safeReturnConst(classLoader, "com.vivo.common.a", "A", 0, new Object[0]);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.gamefilter.a", "m0", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.gamefilter.a", "n0", new Object[0]);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.gamefilter.a", "U", new Object[0]);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.displayenhance.a", "U", new Object[0]);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.displayenhance.b", "U", new Object[0]);
        try {
            final Class clsFindClass2 = XposedHelpers.findClass("com.vivo.gameassistant.gamefilter.bean.GameFilterBean", classLoader);
            XC_MethodHook xC_MethodHook2 = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SidebarToolsHook.7
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    Object objCallMethod;
                    try {
                        for (Object obj : methodHookParam.args) {
                            if (clsFindClass2.isInstance(obj)) {
                                if (XposedHelpers.callMethod(obj, "getUniversalFilterBean", new Object[0]) != null || (objCallMethod = XposedHelpers.callMethod(methodHookParam.thisObject, "e", new Object[0])) == null) {
                                    return;
                                }
                                XposedHelpers.callMethod(obj, "setUniversalFilterBean", new Object[]{objCallMethod});
                                return;
                            }
                        }
                    } catch (Throwable unused) {
                    }
                }
            };
            HookUtils.safeHook(classLoader, "hg.d", "c", clsFindClass2, String.class, Context.class, xC_MethodHook2);
            HookUtils.safeHook(classLoader, "hg.d", "f", Context.class, clsFindClass2, String.class, Boolean.TYPE, Boolean.TYPE, xC_MethodHook2);
        } catch (Throwable th5) {
            HookUtils.log("hg.d null guard skip: " + th5.getMessage());
        }
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "z1", Context.class, String.class);
        HookUtils.safeReturnTrue(classLoader, "qg.l", "b", Context.class, String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "W0", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "X1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "P1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "M1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "G0", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "t1", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "Y1", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "J0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "i2", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "Z1", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "B1", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "C1", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "D0", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "F0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "m1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "Q1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "Z0", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "t0", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "a1", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "b1", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "d1", Context.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "e1", Context.class);
        HookUtils.safeReturnTrue(classLoader, "tk.b", "Z", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "vf.a", "c", String.class);
        HookUtils.safeReturnTrue(classLoader, "re.d", "r", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "R0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "q0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "w1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "x1", new Object[0]);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.common.a", "a0", String.class);
        try {
            Class clsFindClass3 = XposedHelpers.findClass("com.vivo.common.supportlist.pojo.ConfiguredFunction", classLoader);
            XC_MethodHook xC_MethodHook3 = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SidebarToolsHook.8
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    Boolean boolClassifyFunction;
                    if (methodHookParam.args == null || methodHookParam.args.length < 1 || methodHookParam.args[0] == null || (boolClassifyFunction = Q2SidebarToolsHook.classifyFunction(methodHookParam.args[0].toString())) == null) {
                        return;
                    }
                    methodHookParam.setResult(boolClassifyFunction);
                }
            };
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.utils.i0", "W0", clsFindClass3, String.class, xC_MethodHook3);
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.utils.i0", "p0", clsFindClass3, String.class, xC_MethodHook3);
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.utils.i0", "q0", clsFindClass3, xC_MethodHook3);
        } catch (Throwable th6) {
            HookUtils.log("ConfiguredFunction hook skip: " + th6.getMessage());
        }
        try {
            Class clsFindClass4 = XposedHelpers.findClass("bd.b", classLoader);
            XC_MethodHook xC_MethodHook4 = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2SidebarToolsHook.9
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    Boolean boolClassifyFunction;
                    if (methodHookParam.args == null || methodHookParam.args.length < 1 || !(methodHookParam.args[0] instanceof String) || (boolClassifyFunction = Q2SidebarToolsHook.classifyFunction((String) methodHookParam.args[0])) == null) {
                        return;
                    }
                    methodHookParam.setResult(boolClassifyFunction);
                }
            };
            String str3 = str;
            HookUtils.safeHook(classLoader, str3, "f", String.class, String.class, clsFindClass4, xC_MethodHook4);
            HookUtils.safeHook(classLoader, str3, "j", String.class, String.class, clsFindClass4, xC_MethodHook4);
            HookUtils.safeHook(classLoader, str3, str2, String.class, clsFindClass4, xC_MethodHook4);
        } catch (Throwable th7) {
            HookUtils.log("dd.b hook skip: " + th7.getMessage());
        }
        HookUtils.log("Stabilized Super Touch + HW Max Sampling Rate + 4D Shock + ALL Q2 Sidebar Tools active.");
    }
}
