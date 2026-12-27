package de.robv.android.xposed.callbacks;

import android.content.pm.ApplicationInfo;

/** Stub for compatibility with the original UGMP entry point class. */
public class XC_LoadPackage {
    public static class LoadPackageParam {
        public String packageName;
        public String processName;
        public ClassLoader classLoader;
        public ApplicationInfo appInfo;
        public boolean isFirstApplication;
    }
}
