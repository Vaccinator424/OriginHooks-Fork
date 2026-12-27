package com.ultragamemode.plus.hooks;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.provider.Settings;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/* JADX INFO: loaded from: /data/user/0/ai.antigem/files/home/projects/ugmp/apkdex/classes.dex */
public final class HookUtils {
    public static final String TAG = "[UltraGameMode+] ";

    private HookUtils() {
    }

    public static void log(String str) {
        XposedBridge.log(TAG + str);
    }

    public static void safeHook(ClassLoader classLoader, String str, String str2, Object... objArr) {
        try {
            XposedHelpers.findAndHookMethod(str, classLoader, str2, objArr);
        } catch (Throwable th) {
            log("Skip " + str + "." + str2 + ": " + th.getMessage());
        }
    }

    public static void safeReturnConst(ClassLoader classLoader, String str, String str2, Object obj, Object... objArr) {
        Object[] objArr2 = new Object[objArr.length + 1];
        System.arraycopy(objArr, 0, objArr2, 0, objArr.length);
        objArr2[objArr.length] = XC_MethodReplacement.returnConstant(obj);
        safeHook(classLoader, str, str2, objArr2);
    }

    public static void safeReturnTrue(ClassLoader classLoader, String str, String str2, Object... objArr) {
        safeReturnConst(classLoader, str, str2, Boolean.TRUE, objArr);
    }

    public static void safeReturnFalse(ClassLoader classLoader, String str, String str2, Object... objArr) {
        safeReturnConst(classLoader, str, str2, Boolean.FALSE, objArr);
    }

    public static void putSystemIfChanged(ContentResolver contentResolver, String str, String str2) {
        try {
            if (str2.equals(Settings.System.getString(contentResolver, str))) {
                return;
            }
            Settings.System.putString(contentResolver, str, str2);
        } catch (Throwable th) {
            log("Settings.System put fail " + str + ": " + th.getMessage());
        }
    }

    public static void putGlobalIfChanged(ContentResolver contentResolver, String str, String str2) {
        try {
            if (str2.equals(Settings.Global.getString(contentResolver, str))) {
                return;
            }
            Settings.Global.putString(contentResolver, str, str2);
        } catch (Throwable th) {
            log("Settings.Global put fail " + str + ": " + th.getMessage());
        }
    }

    public static void ensureGlobalListContains(ContentResolver contentResolver, String str, String str2) {
        if (contentResolver == null || str == null || str2 == null || str2.isEmpty()) {
            return;
        }
        try {
            String string = Settings.Global.getString(contentResolver, str);
            if (string != null && !string.isEmpty()) {
                for (String str3 : string.split(";")) {
                    if (str2.equals(str3.trim())) {
                        return;
                    }
                }
                Settings.Global.putString(contentResolver, str, string + ";" + str2);
                return;
            }
            Settings.Global.putString(contentResolver, str, str2);
        } catch (Throwable th) {
            log("Settings.Global list append fail " + str + ": " + th.getMessage());
        }
    }

    public static void removeFromGlobalList(ContentResolver contentResolver, String str, String str2) {
        if (contentResolver == null || str == null || str2 == null || str2.isEmpty()) {
            return;
        }
        try {
            String string = Settings.Global.getString(contentResolver, str);
            if (string != null && !string.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                boolean z = false;
                for (String str3 : string.split(";")) {
                    String strTrim = str3.trim();
                    if (!strTrim.isEmpty()) {
                        if (str2.equals(strTrim)) {
                            z = true;
                        } else {
                            if (sb.length() > 0) {
                                sb.append(';');
                            }
                            sb.append(strTrim);
                        }
                    }
                }
                if (z) {
                    Settings.Global.putString(contentResolver, str, sb.toString());
                }
            }
        } catch (Throwable th) {
            log("Settings.Global list remove fail " + str + ": " + th.getMessage());
        }
    }

    public static void filterGlobalList(ContentResolver contentResolver, String str, Set<String> set) {
        if (contentResolver == null || str == null || set == null) {
            return;
        }
        try {
            String string = Settings.Global.getString(contentResolver, str);
            if (string != null && !string.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                LinkedHashSet linkedHashSet = new LinkedHashSet();
                boolean z = false;
                for (String str2 : string.split(";")) {
                    String strTrim = str2.trim();
                    if (!strTrim.isEmpty()) {
                        if (set.contains(strTrim) && linkedHashSet.add(strTrim)) {
                            if (sb.length() > 0) {
                                sb.append(';');
                            }
                            sb.append(strTrim);
                        } else {
                            z = true;
                        }
                    }
                }
                if (z) {
                    Settings.Global.putString(contentResolver, str, sb.toString());
                }
            }
        } catch (Throwable th) {
            log("Settings.Global list filter fail " + str + ": " + th.getMessage());
        }
    }

    public static void writeFileAtomic(File file, String str) {
        if (file == null || str == null) {
            return;
        }
        try {
            File parentFile = file.getParentFile();
            if (parentFile != null) {
                if (!parentFile.exists()) {
                    parentFile.mkdirs();
                }
                parentFile.setReadable(true, false);
                parentFile.setExecutable(true, false);
            }
            File file2 = new File(file.getAbsolutePath() + ".tmp");
            FileOutputStream fileOutputStream = new FileOutputStream(file2);
            try {
                fileOutputStream.write(str.getBytes(StandardCharsets.UTF_8));
                fileOutputStream.getFD().sync();
                fileOutputStream.close();
                file2.setReadable(true, false);
                if (!file2.renameTo(file)) {
                    FileOutputStream fileOutputStream2 = new FileOutputStream(file);
                    try {
                        fileOutputStream2.write(str.getBytes(StandardCharsets.UTF_8));
                        fileOutputStream2.close();
                        file2.delete();
                    } catch (Throwable th) {
                        try {
                            fileOutputStream2.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                        throw th;
                    }
                }
                file.setReadable(true, false);
            } catch (Throwable th3) {
                try {
                    fileOutputStream.close();
                } catch (Throwable th4) {
                    th3.addSuppressed(th4);
                }
                throw th3;
            }
        } catch (Throwable th5) {
            log("writeFileAtomic fail " + file + ": " + th5.getMessage());
        }
    }

    public static void writeBridgeFile(Context context, String str, String str2) {
        File filesDir;
        if (context == null || str == null || str2 == null) {
            return;
        }
        try {
            Context contextCreateDeviceProtectedStorageContext = context.createDeviceProtectedStorageContext();
            if (contextCreateDeviceProtectedStorageContext != null && (filesDir = contextCreateDeviceProtectedStorageContext.getFilesDir()) != null) {
                writeFileAtomic(new File(filesDir, str), str2);
            }
        } catch (Throwable th) {
            log("writeBridgeFile DE fail: " + th.getMessage());
        }
        try {
            File filesDir2 = context.getFilesDir();
            if (filesDir2 != null) {
                writeFileAtomic(new File(filesDir2, str), str2);
            }
        } catch (Throwable th2) {
            log("writeBridgeFile CE fail: " + th2.getMessage());
        }
    }

    public static Context resolveAssistantCtx(ClassLoader classLoader, Context context) {
        if (context != null) {
            return context;
        }
        try {
            Object staticObjectField = XposedHelpers.getStaticObjectField(XposedHelpers.findClass("com.vivo.gameassistant.AssistantUIService", classLoader), "f");
            if (staticObjectField instanceof Context) {
                return (Context) staticObjectField;
            }
        } catch (Throwable unused) {
        }
        try {
            Object objCallStaticMethod = XposedHelpers.callStaticMethod(XposedHelpers.findClass("android.app.AndroidAppHelper", (ClassLoader) null), "currentApplication", new Object[0]);
            if (objCallStaticMethod instanceof Context) {
                return (Context) objCallStaticMethod;
            }
        } catch (Throwable unused2) {
        }
        return null;
    }

    public static void setSysPropSafe(String str, String str2) {
        if (str == null || str2 == null) {
            return;
        }
        try {
            Class.forName("android.os.SystemProperties").getMethod("set", String.class, String.class).invoke(null, str, str2);
        } catch (Throwable unused) {
        }
    }

    /* JADX WARN: Code duplicated, block: B:41:0x009a A[Catch: all -> 0x009d, DONT_GENERATE, TRY_ENTER, TRY_LEAVE, TryCatch #6 {all -> 0x009d, blocks: (B:31:0x006d, B:41:0x009a), top: B:67:0x0009 }] */
    /* JADX WARN: Code duplicated, block: B:60:0x0095 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    public static List<String> readSelectedGames(Context context) {
        ArrayList<String> arrayList = new ArrayList<>();
        if (context == null) {
            return arrayList;
        }
        SQLiteDatabase db = null;
        Cursor cursor = null;
        try {
            File databasePath = context.getDatabasePath("game_cube.db");
            if (databasePath == null || !databasePath.isFile()) {
                databasePath = new File("/data/data/com.vivo.gamecube/databases/game_cube.db");
            }
            if (!databasePath.isFile()) {
                databasePath = new File("/data/user/0/com.vivo.gamecube/databases/game_cube.db");
            }
            if (!databasePath.isFile()) {
                return arrayList;
            }
            db = SQLiteDatabase.openDatabase(databasePath.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
            cursor = db.rawQuery("SELECT package_name FROM supportGamesTable WHERE package_name IS NOT NULL AND package_name != ''", null);
            LinkedHashSet<String> linkedHashSet = new LinkedHashSet<>();
            while (cursor != null && cursor.moveToNext()) {
                String string = cursor.getString(0);
                if (string != null) {
                    String strTrim = string.trim();
                    if (!strTrim.isEmpty()) {
                        linkedHashSet.add(strTrim);
                    }
                }
            }
            arrayList.addAll(linkedHashSet);
        } catch (Throwable th) {
            log("readSelectedGames skip: " + th.getMessage());
        } finally {
            if (cursor != null) {
                try {
                    cursor.close();
                } catch (Throwable ignored) {
                }
            }
            if (db != null) {
                try {
                    db.close();
                } catch (Throwable ignored) {
                }
            }
        }
        return arrayList;
    }
}
