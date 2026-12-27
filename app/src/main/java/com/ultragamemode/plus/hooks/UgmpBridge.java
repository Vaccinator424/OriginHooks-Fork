package com.ultragamemode.plus.hooks;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/**
 * Bridges classic Xposed callbacks from the merged Ultra Game Mode Plus hooks
 * onto libxposed's hook chain API.
 */
public final class UgmpBridge {
    private static volatile XposedModule sModule;
    private static volatile boolean sEnabled = false;

    private UgmpBridge() {
    }

    public static void init(XposedModule module) {
        sModule = module;
    }

    public static void setEnabled(boolean enabled) {
        sEnabled = enabled;
    }

    public static boolean isEnabled() {
        return sEnabled;
    }

    public static void hook(Method method, XC_MethodHook callback) {
        install(method, callback);
    }

    public static void hook(Constructor<?> constructor, XC_MethodHook callback) {
        install(constructor, callback);
    }

    private static void install(Executable executable, XC_MethodHook callback) {
        XposedModule module = sModule;
        if (module == null) {
            XposedBridge.log("[UltraGameMode+] bridge not initialized, skip " + executable);
            return;
        }
        executable.setAccessible(true);
        module.hook(executable)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept(chain -> {
                    if (!sEnabled) {
                        return chain.proceed();
                    }
                    return dispatch(chain, callback);
                });
    }

    private static Object dispatch(XposedInterface.Chain chain, XC_MethodHook callback) throws Throwable {
        XC_MethodHook.MethodHookParam param = new XC_MethodHook.MethodHookParam();
        param.method = chain.getExecutable();
        param.thisObject = chain.getThisObject();
        List<Object> chainArgs = chain.getArgs();
        param.args = chainArgs == null ? new Object[0] : chainArgs.toArray(new Object[0]);
        Object[] originalArgs = param.args.clone();

        try {
            callback.callBefore(param);
        } catch (Throwable t) {
            XposedBridge.log(t);
        }

        Object result = null;
        Throwable thrown = null;
        boolean skipOriginal = param.didSetResult();
        if (!skipOriginal && param.hasThrowable()) {
            skipOriginal = true;
            thrown = param.getThrowable();
        }
        if (skipOriginal) {
            result = param.getResult();
        } else {
            try {
                if (Arrays.equals(originalArgs, param.args)) {
                    result = chain.proceed();
                } else {
                    result = chain.proceed(param.args);
                }
            } catch (Throwable t) {
                thrown = t;
            }
        }

        param.prepareAfterOriginal(result, thrown);
        try {
            callback.callAfter(param);
        } catch (Throwable t) {
            XposedBridge.log(t);
        }

        if (param.didSetResult()) {
            return param.getResult();
        }
        if (param.hasThrowable()) {
            throw param.getThrowable();
        }
        return param.getResult();
    }
}
