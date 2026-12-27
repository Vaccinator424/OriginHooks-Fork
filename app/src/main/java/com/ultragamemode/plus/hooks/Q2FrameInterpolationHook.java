package com.ultragamemode.plus.hooks;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.provider.Settings;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/* JADX INFO: loaded from: /data/user/0/ai.antigem/files/home/projects/ugmp/apkdex/classes.dex */
public final class Q2FrameInterpolationHook {
    private Q2FrameInterpolationHook() {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Object build144FrameProfile(ClassLoader classLoader, String str) {
        try {
            String str2 = (str == null || str.isEmpty()) ? "default" : str;
            Constructor constructor = XposedHelpers.findClass("tb.b", classLoader).getConstructor(Integer.TYPE, Integer.TYPE, Integer.TYPE);
            ArrayList arrayList = new ArrayList();
            arrayList.add(constructor.newInstance(60, 48, 144));
            arrayList.add(constructor.newInstance(90, 72, 144));
            arrayList.add(constructor.newInstance(120, 72, 144));
            ArrayList arrayList2 = new ArrayList();
            arrayList2.add(constructor.newInstance(60, 45, 90));
            arrayList2.add(constructor.newInstance(90, 60, 120));
            arrayList2.add(constructor.newInstance(120, 60, 120));
            return XposedHelpers.findClass("com.vivo.common.frameintersupportlist.entity.b", classLoader).getConstructor(String.class, String.class, String.class, Integer.TYPE, Boolean.TYPE, List.class, List.class, Map.class, Double.TYPE, Double.TYPE, Integer.TYPE, Integer.TYPE, String.class, Integer.TYPE, Integer.TYPE, Integer.TYPE, String.class).newInstance(str2, str2, "vivo", 1, false, arrayList, arrayList2, new HashMap(), Double.valueOf(85.0d), Double.valueOf(75.0d), 0, 0, "", 144, 48, 144, "fixed");
        } catch (Throwable th) {
            HookUtils.log("MEMC profile synth err: " + th.getMessage());
            return null;
        }
    }

    public static void hookGameCube(final ClassLoader classLoader) {
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "o1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "R0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "S0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "v0", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.utils.i0", "w0", String.class);
        String[] strArr = {"b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l"};
        for (int i = 0; i < strArr.length; i++) {
            HookUtils.safeReturnTrue(classLoader, "jf.k", strArr[i], String.class);
        }
        XC_MethodHook xC_MethodHook = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2FrameInterpolationHook.1
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                if (methodHookParam.getResult() == null) {
                    try {
                        Object objNewInstance = XposedHelpers.newInstance(XposedHelpers.findClass("xc.b", classLoader), new Object[0]);
                        XposedHelpers.setIntField(objNewInstance, "h", 1);
                        XposedHelpers.setBooleanField(objNewInstance, "i", false);
                        methodHookParam.setResult(objNewInstance);
                    } catch (Throwable th) {
                        HookUtils.log("cd.b synth err: " + th.getMessage());
                    }
                }
            }
        };
        HookUtils.safeHook(classLoader, "jf.i", "e", String.class, xC_MethodHook);
        HookUtils.safeHook(classLoader, "jf.j", "e", String.class, xC_MethodHook);
        XC_MethodHook xC_MethodHook2 = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2FrameInterpolationHook.2
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                Object result = methodHookParam.getResult();
                if (result != null && (result instanceof int[])) {
                    int[] iArr = (int[]) result;
                    if (iArr.length >= 3 && iArr[1] > 0 && iArr[2] > 0) {
                        return;
                    }
                }
                Object obj = (methodHookParam.args == null || methodHookParam.args.length <= 4) ? null : methodHookParam.args[4];
                if (obj != null && obj.toString().contains("OPTIMIZE_POWER")) {
                    methodHookParam.setResult(new int[]{30, 120, 60});
                } else {
                    methodHookParam.setResult(new int[]{48, 144, 60});
                }
            }
        };
        HookUtils.safeHook(classLoader, "jf.i", "d", Context.class, Integer.TYPE, Integer.TYPE, Integer.TYPE, "com.vivo.gameassistant.frameinterpolation.FrameInterpolationState", xC_MethodHook2);
        HookUtils.safeHook(classLoader, "jf.j", "d", Context.class, Integer.TYPE, Integer.TYPE, Integer.TYPE, "com.vivo.gameassistant.frameinterpolation.FrameInterpolationState", xC_MethodHook2);
        HookUtils.safeHook(classLoader, "jf.j", "y", String.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2FrameInterpolationHook.3
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                String str = (methodHookParam.args == null || methodHookParam.args.length <= 0 || !(methodHookParam.args[0] instanceof String)) ? "" : (String) methodHookParam.args[0];
                Object result = methodHookParam.getResult();
                if (result != null) {
                    try {
                        List list = (List) XposedHelpers.getObjectField(result, "k");
                        if (list == null || list.isEmpty()) {
                            Constructor constructor = XposedHelpers.findClass("tb.b", classLoader).getConstructor(Integer.TYPE, Integer.TYPE, Integer.TYPE);
                            ArrayList arrayList = new ArrayList();
                            arrayList.add(constructor.newInstance(60, 48, 144));
                            arrayList.add(constructor.newInstance(90, 72, 144));
                            arrayList.add(constructor.newInstance(120, 72, 144));
                            XposedHelpers.setObjectField(result, "k", arrayList);
                        }
                        List list2 = (List) XposedHelpers.getObjectField(result, "l");
                        if (list2 == null || list2.isEmpty()) {
                            Constructor constructor2 = XposedHelpers.findClass("tb.b", classLoader).getConstructor(Integer.TYPE, Integer.TYPE, Integer.TYPE);
                            ArrayList arrayList2 = new ArrayList();
                            arrayList2.add(constructor2.newInstance(60, 45, 90));
                            arrayList2.add(constructor2.newInstance(90, 60, 120));
                            arrayList2.add(constructor2.newInstance(120, 60, 120));
                            XposedHelpers.setObjectField(result, "l", arrayList2);
                        }
                        XposedHelpers.setIntField(result, "g", 0);
                        if (XposedHelpers.getIntField(result, "o") < 144) {
                            XposedHelpers.setIntField(result, "o", 144);
                            return;
                        }
                        return;
                    } catch (Throwable th) {
                        HookUtils.log("of.j.y upgrade err: " + th.getMessage());
                        return;
                    }
                }
                Object objBuild144FrameProfile = Q2FrameInterpolationHook.build144FrameProfile(classLoader, str);
                if (objBuild144FrameProfile != null) {
                    methodHookParam.setResult(objBuild144FrameProfile);
                }
            }
        });
        HookUtils.safeReturnTrue(classLoader, "jf.j", "j", String.class);
        HookUtils.safeReturnTrue(classLoader, "jf.j", "k", String.class);
        HookUtils.safeReturnFalse(classLoader, "jf.j", "l", String.class);
        HookUtils.safeReturnTrue(classLoader, "jf.j", "h", Integer.TYPE);
        HookUtils.safeReturnTrue(classLoader, "jf.j", "i", Integer.TYPE);
        HookUtils.safeReturnTrue(classLoader, "jf.i", "j", String.class);
        HookUtils.safeReturnTrue(classLoader, "jf.i", "k", String.class);
        HookUtils.safeReturnFalse(classLoader, "jf.i", "l", String.class);
        HookUtils.safeReturnTrue(classLoader, "jf.i", "h", Integer.TYPE);
        HookUtils.safeReturnTrue(classLoader, "jf.i", "i", Integer.TYPE);
        HookUtils.safeReturnTrue(classLoader, "jf.h", "p", String.class);
        HookUtils.safeReturnTrue(classLoader, "jf.h", "q", String.class);
        HookUtils.safeReturnFalse(classLoader, "jf.h", "s", String.class);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.frameinterpolation.h", "P0", String.class, Boolean.TYPE);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.frameinterpolation.h", "W0", new Object[0]);
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.frameinterpolation.h", "Q0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.frameinterpolation.i", "m", String.class);
        HookUtils.safeReturnConst(classLoader, "com.vivo.gameassistant.frameinterpolation.i", "g", new int[]{48, 144}, new Object[0]);
        try {
            Class clsFindClass = XposedHelpers.findClass("com.vivo.gameassistant.frameinterpolation.FrameInterpolationState", classLoader);
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.frameinterpolation.h", "z0", clsFindClass, String.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2FrameInterpolationHook.4
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    Object obj = (methodHookParam.args == null || methodHookParam.args.length <= 0) ? null : methodHookParam.args[0];
                    if (obj != null && obj.toString().contains("OPTIMIZE_POWER")) {
                        methodHookParam.setResult(120);
                    } else {
                        methodHookParam.setResult(144);
                    }
                }
            });
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.frameinterpolation.h", "B0", clsFindClass, String.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2FrameInterpolationHook.5
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    Object obj = (methodHookParam.args == null || methodHookParam.args.length <= 0) ? null : methodHookParam.args[0];
                    if (obj != null && obj.toString().contains("OPTIMIZE_POWER")) {
                        methodHookParam.setResult(new int[]{30, 120});
                    } else {
                        methodHookParam.setResult(new int[]{48, 144});
                    }
                }
            });
        } catch (Throwable th) {
            HookUtils.log("FIState hook skip: " + th.getMessage());
        }
        HookUtils.safeHook(classLoader, "com.vivo.common.utils.s0", "b", Context.class, Boolean.TYPE, Integer.TYPE, Integer.TYPE, int[].class, int[].class, int[].class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2FrameInterpolationHook.6
            /* JADX WARN: Code duplicated, block: B:27:0x005e  */
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                int iMin;
                if (methodHookParam.args == null || methodHookParam.args.length < 7) {
                    return;
                }
                if (methodHookParam.args[0] instanceof Context) {
                    Context context = (Context) methodHookParam.args[0];
                    boolean zBooleanValue = ((Boolean) methodHookParam.args[1]).booleanValue();
                    int[] iArr = methodHookParam.args[5] instanceof int[] ? (int[]) methodHookParam.args[5] : null;
                    ContentResolver contentResolver = context.getContentResolver();
                    if (zBooleanValue) {
                        if (iArr == null || iArr.length <= 0) {
                            iMin = 144;
                        } else {
                            int i3 = 0;
                            for (int i4 : iArr) {
                                if (i4 > i3) {
                                    i3 = i4;
                                }
                            }
                            if (i3 > 0) {
                                iMin = Math.min(i3, 144);
                            } else {
                                iMin = 144;
                            }
                        }
                        String str = iMin >= 144 ? "1:1:0:48:144" : "1:1:0:30:120";
                        Settings.System.putString(contentResolver, "gamecube_frame_interpolation", str);
                        HookUtils.putSystemIfChanged(contentResolver, "nova_memc_status", "1");
                        HookUtils.putGlobalIfChanged(contentResolver, "game_memc_request_touch_rate", "180");
                        HookUtils.log("Q2 Global MEMC ON -> ".concat(str));
                    } else {
                        Settings.System.putString(contentResolver, "gamecube_frame_interpolation", "0:-1:0:0:0");
                        HookUtils.putSystemIfChanged(contentResolver, "nova_memc_status", "0");
                        HookUtils.putGlobalIfChanged(contentResolver, "game_memc_request_touch_rate", "0");
                        HookUtils.log("Q2 Global MEMC OFF");
                    }
                    methodHookParam.setResult((Object) null);
                }
            }
        });
        HookUtils.safeReturnFalse(classLoader, "com.vivo.gameassistant.frameinterpolation.h", "X0", Double.TYPE);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.frameinterpolation.h", "V0", new Object[0]);
        try {
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.frameinterpolation.h", "u0", XposedHelpers.findClass("com.vivo.gameassistant.frameinterpolation.ChangeFrameReason", classLoader), new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2FrameInterpolationHook.7
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    Object obj = methodHookParam.args[0];
                    if (obj == null || !obj.toString().contains("OVERHEAT")) {
                        return;
                    }
                    methodHookParam.setResult((Object) null);
                }
            });
        } catch (Throwable th2) {
            HookUtils.log("MEMC thermal reason skip: " + th2.getMessage());
        }
        HookUtils.log("Q2 144FPS MEMC (In-Place Profile Upgrade + Dual Synth Engine) active.");
    }

    public static void hookGameWatch(final ClassLoader classLoader) {
        HookUtils.safeHook(classLoader, "p2.h", "g", Integer.TYPE, int[].class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2FrameInterpolationHook.8
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                if (methodHookParam.args == null || methodHookParam.args.length <= 0 || !(methodHookParam.args[0] instanceof Integer) || ((Integer) methodHookParam.args[0]).intValue() != 34004480) {
                    return;
                }
                methodHookParam.setResult(0);
            }
        });
        try {
            HookUtils.safeHook(classLoader, "m0.f", "k", XposedHelpers.findClass("m0.f$a", classLoader), XC_MethodReplacement.returnConstant(0L));
        } catch (Throwable th) {
            HookUtils.log("GameWatch m0.f skip: " + th.getMessage());
        }
        HookUtils.safeReturnFalse(classLoader, "j0.l", "y0", Double.TYPE, Boolean.TYPE);
        HookUtils.safeReturnFalse(classLoader, "j0.z0", "p3", Double.TYPE, Boolean.TYPE);
        HookUtils.safeReturnFalse(classLoader, "j0.z0", "u3", Double.TYPE, Boolean.TYPE);
        HookUtils.safeHook(classLoader, "j0.l$a", "onChange", Boolean.TYPE, Uri.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2FrameInterpolationHook.9
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                ContentResolver contentResolver;
                String string;
                try {
                    Context context = (Context) XposedHelpers.callStaticMethod(XposedHelpers.findClass("d.a", classLoader), "e", new Object[0]);
                    if (context == null || (string = Settings.System.getString((contentResolver = context.getContentResolver()), "gamecube_frame_interpolation")) == null) {
                        return;
                    }
                    if (string.startsWith("1:1:0:")) {
                        HookUtils.putSystemIfChanged(contentResolver, "nova_memc_status", "1");
                        HookUtils.putGlobalIfChanged(contentResolver, "game_memc_request_touch_rate", "180");
                    } else if (string.startsWith("0:")) {
                        HookUtils.putSystemIfChanged(contentResolver, "nova_memc_status", "0");
                        HookUtils.putGlobalIfChanged(contentResolver, "game_memc_request_touch_rate", "0");
                    }
                } catch (Throwable th2) {
                    HookUtils.log("GW sync skip: " + th2.getMessage());
                }
            }
        });
        HookUtils.safeHook(classLoader, "e0.a", "o", Integer.TYPE, int[].class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.Q2FrameInterpolationHook.10
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                if (methodHookParam.args == null || methodHookParam.args.length < 2 || !(methodHookParam.args[0] instanceof Integer) || ((Integer) methodHookParam.args[0]).intValue() != 258) {
                    return;
                }
                HookUtils.log("Q2 IC cmd type=258 vals=" + Arrays.toString(methodHookParam.args[1] instanceof int[] ? (int[]) methodHookParam.args[1] : null) + " ret=" + methodHookParam.getResult());
            }
        });
        HookUtils.log("GameWatch BlueRiver-Q2 hooks active.");
    }
}
