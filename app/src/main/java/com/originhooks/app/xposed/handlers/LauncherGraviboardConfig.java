package com.originhooks.app.xposed.handlers;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import com.originhooks.app.OriginHooksApplication;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.service.XposedService;

public final class LauncherGraviboardConfig {
    public static final String TAG = "OriginHooks.Graviboard";
    public static final String FEATURE_ID = "launcher_graviboard";
    public static final String PREF_ENABLED_KEY = "feature_launcher_graviboard";
    public static final String ACTION_CONFIG_CHANGED = "io.github.doctor1911.originhooks.ACTION_GRAVIBOARD_CONFIG";

    // Shake threshold stored as tenths of G: 13..50 => 1.3G..5.0G
    public static final String KEY_SHAKE_TENTHS = "grav_shake_tenths";
    public static final String KEY_GRAVITY_PCT = "grav_strength_pct";
    public static final String KEY_BOUNCE_PCT = "grav_bounce_pct";
    public static final String KEY_TILT = "grav_tilt";
    public static final String KEY_TOUCH_INTERACT = "grav_touch_interact";
    public static final String KEY_INCLUDE_WIDGETS = "grav_include_widgets";
    public static final String KEY_HAPTIC = "grav_haptic";

    public static final class Snapshot {
        public final int shakeTenths;     // 13..50 (default 22 = 2.2G)
        public final int gravityPct;      // 50..180 (default 105%)
        public final int bouncePct;       // 15..85 (default 52%)
        public final boolean tiltEnabled;
        public final boolean touchInteract;
        public final boolean includeWidgets;
        public final boolean haptic;

        public Snapshot(int shakeTenths, int gravityPct, int bouncePct,
                        boolean tiltEnabled, boolean touchInteract,
                        boolean includeWidgets, boolean haptic) {
            this.shakeTenths = clamp(shakeTenths, 13, 50);
            this.gravityPct = clamp(gravityPct, 50, 180);
            this.bouncePct = clamp(bouncePct, 15, 85);
            this.tiltEnabled = tiltEnabled;
            this.touchInteract = touchInteract;
            this.includeWidgets = includeWidgets;
            this.haptic = haptic;
        }

        public static Snapshot defaults() {
            return new Snapshot(22, 105, 52, true, true, true, true);
        }

        public float shakeThresholdG() {
            return shakeTenths * 0.1f;
        }
    }

    private LauncherGraviboardConfig() {}

    public static boolean isGraviboardPrefKey(String key) {
        if (key == null) return true;
        return PREF_ENABLED_KEY.equals(key) || key.startsWith("grav_");
    }

    public static boolean isFeatureEnabled(XposedModule module) {
        if (module == null) return false;
        try {
            SharedPreferences prefs = module.getRemotePreferences(WindowStyleConfig.REMOTE_PREFS_NAME);
            if (prefs != null) {
                return prefs.getBoolean(PREF_ENABLED_KEY, false);
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static Snapshot readFromXposed(XposedModule module) {
        if (module == null) return Snapshot.defaults();
        try {
            SharedPreferences prefs = module.getRemotePreferences(WindowStyleConfig.REMOTE_PREFS_NAME);
            if (prefs != null) {
                return readFromPrefs(prefs);
            }
        } catch (Throwable ignored) {}
        return Snapshot.defaults();
    }

    public static Snapshot readFromApp(Context context) {
        SharedPreferences remote = getAppRemotePrefs();
        if (remote != null && remote.contains(KEY_SHAKE_TENTHS)) {
            return readFromPrefs(remote);
        }
        if (context != null) {
            SharedPreferences local = context.getSharedPreferences(
                WindowStyleConfig.LOCAL_MIRROR_PREFS_NAME, Context.MODE_PRIVATE
            );
            if (local.contains(KEY_SHAKE_TENTHS)) {
                return readFromPrefs(local);
            }
        }
        if (remote != null) {
            return readFromPrefs(remote);
        }
        return Snapshot.defaults();
    }

    public static void writeFromApp(Context context, Snapshot s) {
        if (s == null) return;
        if (context != null) {
            try {
                SharedPreferences local = context.getSharedPreferences(
                    WindowStyleConfig.LOCAL_MIRROR_PREFS_NAME, Context.MODE_PRIVATE
                );
                writeToPrefs(local, s);
            } catch (Throwable ignored) {}
        }
        try {
            SharedPreferences remote = getAppRemotePrefs();
            if (remote != null) {
                writeToPrefs(remote, s);
            }
        } catch (Throwable ignored) {}
        if (context != null) {
            sendSyncBroadcast(context, WindowStyleConfig.PKG_BBK_LAUNCHER, s);
            sendSyncBroadcast(context, WindowStyleConfig.PKG_AOSP_LAUNCHER, s);
        }
    }

    private static void sendSyncBroadcast(Context context, String pkg, Snapshot s) {
        try {
            Intent i = new Intent(ACTION_CONFIG_CHANGED);
            i.setPackage(pkg);
            i.putExtra(KEY_SHAKE_TENTHS, s.shakeTenths);
            i.putExtra(KEY_GRAVITY_PCT, s.gravityPct);
            i.putExtra(KEY_BOUNCE_PCT, s.bouncePct);
            i.putExtra(KEY_TILT, s.tiltEnabled);
            i.putExtra(KEY_TOUCH_INTERACT, s.touchInteract);
            i.putExtra(KEY_INCLUDE_WIDGETS, s.includeWidgets);
            i.putExtra(KEY_HAPTIC, s.haptic);
            i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            context.sendBroadcast(i);
        } catch (Throwable ignored) {}
    }

    private static Snapshot readFromPrefs(SharedPreferences prefs) {
        Snapshot def = Snapshot.defaults();
        return new Snapshot(
            prefs.getInt(KEY_SHAKE_TENTHS, def.shakeTenths),
            prefs.getInt(KEY_GRAVITY_PCT, def.gravityPct),
            prefs.getInt(KEY_BOUNCE_PCT, def.bouncePct),
            prefs.getBoolean(KEY_TILT, def.tiltEnabled),
            prefs.getBoolean(KEY_TOUCH_INTERACT, def.touchInteract),
            prefs.getBoolean(KEY_INCLUDE_WIDGETS, def.includeWidgets),
            prefs.getBoolean(KEY_HAPTIC, def.haptic)
        );
    }

    private static void writeToPrefs(SharedPreferences prefs, Snapshot s) {
        prefs.edit()
            .putInt(KEY_SHAKE_TENTHS, s.shakeTenths)
            .putInt(KEY_GRAVITY_PCT, s.gravityPct)
            .putInt(KEY_BOUNCE_PCT, s.bouncePct)
            .putBoolean(KEY_TILT, s.tiltEnabled)
            .putBoolean(KEY_TOUCH_INTERACT, s.touchInteract)
            .putBoolean(KEY_INCLUDE_WIDGETS, s.includeWidgets)
            .putBoolean(KEY_HAPTIC, s.haptic)
            .apply();
    }

    private static SharedPreferences getAppRemotePrefs() {
        try {
            XposedService svc = OriginHooksApplication.Companion.getCurrentService();
            if (svc != null) {
                return svc.getRemotePreferences(WindowStyleConfig.REMOTE_PREFS_NAME);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
