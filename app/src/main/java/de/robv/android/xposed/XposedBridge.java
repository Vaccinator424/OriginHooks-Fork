package de.robv.android.xposed;

import android.util.Log;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

import com.ultragamemode.plus.hooks.UgmpBridge;

/** Minimal classic-Xposed bridge shim backed by libxposed. */
public final class XposedBridge {
    private static final String TAG = "OriginHooks";

    private XposedBridge() {
    }

    public static void log(String text) {
        Log.i(TAG, text == null ? "[UltraGameMode+] null" : text);
    }

    public static void log(Throwable throwable) {
        Log.e(TAG, "[UltraGameMode+] hook error", throwable);
    }

    public static void hookAllMethods(Class<?> clazz, String methodName, XC_MethodHook callback) {
        if (clazz == null) {
            throw new IllegalArgumentException("clazz must not be null");
        }
        boolean found = false;
        for (Method method : clazz.getDeclaredMethods()) {
            if (method.getName().equals(methodName)) {
                UgmpBridge.hook(method, callback);
                found = true;
            }
        }
        if (!found) {
            throw new NoSuchMethodError(clazz.getName() + "." + methodName + "()");
        }
    }

    public static void hookAllConstructors(Class<?> clazz, XC_MethodHook callback) {
        if (clazz == null) {
            throw new IllegalArgumentException("clazz must not be null");
        }
        for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
            UgmpBridge.hook(constructor, callback);
        }
    }
}
