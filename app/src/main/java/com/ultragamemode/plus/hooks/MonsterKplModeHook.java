package com.ultragamemode.plus.hooks;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedHelpers;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.security.CodeSource;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/* JADX INFO: loaded from: /data/user/0/ai.antigem/files/home/projects/ugmp/apkdex/classes.dex */
public final class MonsterKplModeHook {
    private static final String SYS_KPL_DIR = "/system/etc/gamecube/res/skin/kpl";
    private static final String TMP_KPL_DIR = "/data/local/tmp/kpl_skin";
    private static final String[] KPL_MODELS = {"PD2606", "PD2606F", "DPD2605"};
    private static final String[] GATE_CLASSES = {"yc.b", "tc.b"};
    private static final String[] THEME_CLASSES = {"yg.d", "tg.d"};
    private static volatile boolean sExtracting = false;

    private MonsterKplModeHook() {
    }

    public static void hookGameCube(final ClassLoader classLoader) {
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "z0", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "I1", new Object[0]);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.common.a", "J1", new Object[0]);
        final String str = "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.a";
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.a", "a", new Object[0]);
        XC_MethodHook xC_MethodHook = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.MonsterKplModeHook.1
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                if (methodHookParam.args == null || methodHookParam.args.length <= 0) {
                    return;
                }
                methodHookParam.args[0] = Boolean.TRUE;
            }
        };
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.a", "f", Boolean.TYPE, xC_MethodHook);
        HookUtils.safeReturnTrue(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.o", "j", new Object[0]);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.ModeShiftBar", "f0", Boolean.TYPE, xC_MethodHook);
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.ModeShiftBar", "onAttachedToWindow", new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.MonsterKplModeHook.2
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    XposedHelpers.callMethod(methodHookParam.thisObject, "f0", new Object[]{Boolean.TRUE});
                } catch (Throwable unused) {
                }
            }
        });
        HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.ModeShiftBar", "getRealEnhancedModeStr", new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.MonsterKplModeHook.3
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                try {
                    Context context = (Context) XposedHelpers.callMethod(methodHookParam.thisObject, "getContext", new Object[0]);
                    Object objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass(str, classLoader), "b", new Object[0]);
                    if (context == null || objCallStaticMethod == null) {
                        return;
                    }
                    Object objCallMethod = XposedHelpers.callMethod(objCallStaticMethod, "d", new Object[]{context});
                    if (!(objCallMethod instanceof String) || ((String) objCallMethod).isEmpty()) {
                        return;
                    }
                    methodHookParam.setResult(objCallMethod);
                } catch (Throwable unused) {
                }
            }
        });
        try {
            Class clsFindClass = XposedHelpers.findClass("com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.ModeType", classLoader);
            final Object staticObjectField = XposedHelpers.getStaticObjectField(clsFindClass, "MONSTER_PLUS");
            final Object staticObjectField2 = XposedHelpers.getStaticObjectField(clsFindClass, "MONSTER");
            final Object staticObjectField3 = XposedHelpers.getStaticObjectField(clsFindClass, "ENHANCED");
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.a", "e", XC_MethodReplacement.returnConstant(staticObjectField));
            XC_MethodHook xC_MethodHook2 = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.MonsterKplModeHook.4
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    Object result = methodHookParam.getResult();
                    if (result == staticObjectField2 || result == staticObjectField3) {
                        methodHookParam.setResult(staticObjectField);
                    }
                }
            };
            XC_MethodHook xC_MethodHook3 = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.MonsterKplModeHook.5
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    if (methodHookParam.args == null || methodHookParam.args.length <= 0) {
                        return;
                    }
                    Object obj = methodHookParam.args[0];
                    if (obj == staticObjectField2 || obj == staticObjectField3) {
                        methodHookParam.args[0] = staticObjectField;
                    }
                }
            };
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.o", "g", String.class, xC_MethodHook2);
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.o", "w", clsFindClass, xC_MethodHook3);
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.o", "p", clsFindClass, xC_MethodHook3);
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.o", "s", String.class, clsFindClass, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.MonsterKplModeHook.6
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    if (methodHookParam.args == null || methodHookParam.args.length <= 1) {
                        return;
                    }
                    Object obj = methodHookParam.args[1];
                    if (obj == staticObjectField2 || obj == staticObjectField3) {
                        methodHookParam.args[1] = staticObjectField;
                    }
                }
            });
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.ModeShiftBar", "c0", clsFindClass, xC_MethodHook3);
            HookUtils.safeHook(classLoader, "com.vivo.gameassistant.homegui.sideslide.panels.performance.modeshift.ModeShiftBar", "J", clsFindClass, xC_MethodHook3);
        } catch (Throwable th) {
            HookUtils.log("ModeType hook skip: " + th.getMessage());
        }
        if (!hookKplGate(classLoader)) {
            hookModelFallback(classLoader);
        }
        hookKplSkinAssets(classLoader);
        kickAssetRelease(currentApplication());
        HookUtils.log("Clean 3-Mode (Battery / Balanced / Monster+ Only) & KPL Skin hooks active.");
    }

    public static void hookGameWatch(ClassLoader classLoader) {
        hookKplGate(classLoader);
    }

    private static boolean hookKplGate(ClassLoader classLoader) {
        for (String str : GATE_CLASSES) {
            try {
                Class clsFindClass = XposedHelpers.findClass(str, classLoader);
                Method declaredMethod = clsFindClass.getDeclaredMethod("f", new Class[0]);
                if (declaredMethod.getReturnType() == Boolean.TYPE || declaredMethod.getReturnType() == Boolean.class) {
                    XposedHelpers.findAndHookMethod(clsFindClass, "f", new Object[]{XC_MethodReplacement.returnConstant(Boolean.TRUE)});
                    HookUtils.log("KPL skin gate hooked: " + str + ".f()");
                    return true;
                }
            } catch (Throwable unused) {
            }
        }
        return false;
    }

    private static void hookModelFallback(ClassLoader classLoader) {
        HookUtils.safeHook(classLoader, "com.vivo.common.utils.p", "n", String.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.MonsterKplModeHook.7
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                if (methodHookParam.args == null || methodHookParam.args.length < 1) {
                    return;
                }
                if (methodHookParam.args[0] instanceof String) {
                    String str = (String) methodHookParam.args[0];
                    for (String str2 : MonsterKplModeHook.KPL_MODELS) {
                        if (str2.equals(str)) {
                            methodHookParam.setResult(Boolean.TRUE);
                            return;
                        }
                    }
                }
            }
        });
    }

    private static void hookKplSkinAssets(ClassLoader classLoader) {
        for (String str : THEME_CLASSES) {
            try {
                Class clsFindClass = XposedHelpers.findClass(str, classLoader);
                if (clsFindClass.getDeclaredMethod("v", new Class[0]).getReturnType() == String.class) {
                    XposedHelpers.findAndHookMethod(clsFindClass, "v", new Object[]{new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.MonsterKplModeHook.8
                        protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                            Object result = methodHookParam.getResult();
                            String str2 = result instanceof String ? (String) result : null;
                            if (str2 == null || !MonsterKplModeHook.dirReady(new File(str2))) {
                                Context contextCurrentApplication = MonsterKplModeHook.currentApplication();
                                MonsterKplModeHook.kickAssetRelease(contextCurrentApplication);
                                String strAltDir = MonsterKplModeHook.altDir(contextCurrentApplication);
                                if (strAltDir != null) {
                                    methodHookParam.setResult(strAltDir);
                                }
                            }
                        }
                    }});
                    HookUtils.log("KPL skin assets dir hooked: " + str + ".v()");
                    return;
                }
            } catch (Throwable unused) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Context currentApplication() {
        try {
            Object objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass("android.app.AndroidAppHelper", (ClassLoader) null), "currentApplication", new Object[0]);
            if (objCallStaticMethod instanceof Context) {
                return (Context) objCallStaticMethod;
            }
            return null;
        } catch (Throwable unused) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean dirReady(File file) {
        File[] fileArrListFiles;
        return file != null && file.isDirectory() && (fileArrListFiles = file.listFiles()) != null && fileArrListFiles.length > 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String altDir(Context context) {
        if (dirReady(new File(SYS_KPL_DIR))) {
            return "/system/etc/gamecube/res/skin/kpl/";
        }
        if (dirReady(new File(TMP_KPL_DIR))) {
            return "/data/local/tmp/kpl_skin/";
        }
        if (context == null) {
            return null;
        }
        File file = new File(context.getFilesDir(), "kpl_skin");
        if (dirReady(file)) {
            return file.getAbsolutePath() + "/";
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void kickAssetRelease(final Context context) {
        if (sExtracting || altDir(context) != null) {
            return;
        }
        sExtracting = true;
        new Thread(new Runnable() { // from class: com.ultragamemode.plus.hooks.MonsterKplModeHook$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                MonsterKplModeHook.lambda$kickAssetRelease$0(context);
            }
        }, "ultra-kpl-assets").start();
    }

    static /* synthetic */ void lambda$kickAssetRelease$0(Context context) {
        try {
            if (extractAssets(new File(TMP_KPL_DIR))) {
                HookUtils.log("KPL skin assets extracted to /data/local/tmp/kpl_skin");
            } else if (context != null) {
                File file = new File(context.getFilesDir(), "kpl_skin");
                if (extractAssets(file)) {
                    HookUtils.log("KPL skin assets extracted to " + file.getAbsolutePath());
                }
            }
        } catch (Throwable th) {
            try {
                HookUtils.log("KPL skin extract err: " + th.getMessage());
            } finally {
                sExtracting = false;
            }
        }
    }

    /* JADX WARN: Code duplicated, block: B:72:0x0098 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    private static boolean extractAssets(File file) {
        File fileModuleApk = moduleApk();
        if (fileModuleApk != null && fileModuleApk.isFile()) {
            try (ZipFile zipFile = new ZipFile(fileModuleApk)) {
                if (file != null) {
                    file.mkdirs();
                    file.setReadable(true, false);
                    file.setExecutable(true, false);
                }
                Enumeration<? extends ZipEntry> enumerationEntries = zipFile.entries();
                byte[] bArr = new byte[8192];
                int i = 0;
                while (enumerationEntries.hasMoreElements()) {
                    ZipEntry zipEntryNextElement = enumerationEntries.nextElement();
                    String name = zipEntryNextElement.getName();
                    if (name.startsWith("assets/kpl_skin/") && !zipEntryNextElement.isDirectory()) {
                        File file2 = new File(file, name.substring("assets/kpl_skin/".length()));
                        File parentFile = file2.getParentFile();
                        if (parentFile != null && !parentFile.exists()) {
                            parentFile.mkdirs();
                            parentFile.setReadable(true, false);
                            parentFile.setExecutable(true, false);
                        }
                        try (InputStream inputStream = zipFile.getInputStream(zipEntryNextElement);
                             FileOutputStream fileOutputStream = new FileOutputStream(file2)) {
                            int i2;
                            while ((i2 = inputStream.read(bArr)) > 0) {
                                fileOutputStream.write(bArr, 0, i2);
                            }
                        }
                        file2.setReadable(true, false);
                        i++;
                    }
                }
                return i > 0 && dirReady(file);
            } catch (Throwable unused) {
            }
        }
        return false;
    }

    private static File moduleApk() {
        try {
            CodeSource codeSource = UltraGameModeEntry.class.getProtectionDomain().getCodeSource();
            if (codeSource != null && codeSource.getLocation() != null) {
                return new File(codeSource.getLocation().toURI());
            }
        } catch (Throwable unused) {
        }
        return null;
    }
}
