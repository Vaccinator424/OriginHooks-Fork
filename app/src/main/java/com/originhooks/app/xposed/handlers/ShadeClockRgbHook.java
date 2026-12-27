package com.originhooks.app.xposed.handlers;

import android.view.ViewGroup;

import io.github.libxposed.api.XposedModule;

/**
 * Companion module to the fan-submitted Window Style effects.
 *
 * The original ShadeClockRgbHook source was not part of the submitted archive, so this
 * placeholder keeps the Window Style feature compiling and fully functional for its own
 * effects. Clock RGB / seconds ticker customization is already provided by
 * CustomStatusBarHook in this fork, so no behavior is lost.
 */
final class ShadeClockRgbHook {

    ShadeClockRgbHook(XposedModule module) {
    }

    void onShadeRootAttached(ViewGroup shade) {
    }

    void onRemotePrefsChanged(String key) {
    }

    void onShadeVisibilityChanged(boolean visible) {
    }

    void cleanupForHotReload() {
    }
}
