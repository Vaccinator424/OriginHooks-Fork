package com.ultragamemode.plus.hooks;

import android.content.Context;

/** Runtime helpers replacing Xposed's AndroidAppHelper. */
public final class UgmpRuntime {
    private UgmpRuntime() {
    }

    public static Context currentApplication() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object app = at.getMethod("currentApplication").invoke(null);
            if (app instanceof Context) {
                return (Context) app;
            }
        } catch (Throwable ignored) {
        }
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object thread = at.getMethod("currentActivityThread").invoke(null);
            if (thread != null) {
                Object app = at.getMethod("getApplication").invoke(thread);
                if (app instanceof Context) {
                    return (Context) app;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
