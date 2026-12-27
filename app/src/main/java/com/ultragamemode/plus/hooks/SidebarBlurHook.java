package com.ultragamemode.plus.hooks;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.util.WeakHashMap;

/* JADX INFO: loaded from: /data/user/0/ai.antigem/files/home/projects/ugmp/apkdex/classes.dex */
public final class SidebarBlurHook {
    private static final String ANIMATED_PANEL_ID = "window_panel_root_layout";
    private static final int BLUR_RADIUS_DP = 13;
    private static final String DOCK = "com.vivo.gameassistant.homegui.sideslide.dock.view.EdgeDockView";
    private static final String DOCK_CALLBACK = "com.vivo.gameassistant.gametheme.BaseEdgeDockView$a";
    private static final String PANEL = "com.vivo.gameassistant.homegui.sideslide.expandpage.window.EdgeExpandPageView";
    private static final String PANEL_CONTAINER_ID = "edv_edge_window_panel";
    private static final String PANEL_DECOR_ID = "fl_decor";
    private static final String PANEL_MASK_ID = "background_non_blur_expand_page";
    private static final String STOCK_PANEL_COLOR = "expand_page_view_back_color";
    private static final String TARGET = "com.vivo.gamecube";
    private static final WeakHashMap<View, SurfaceState> SURFACES = new WeakHashMap<>();
    private static final ThreadLocal<Boolean> APPLYING = new ThreadLocal<>();

    private SidebarBlurHook() {
    }

    public static void hookAssistantUi(ClassLoader classLoader) {
        configureOverlayWindow();
        wrapDockArtwork(classLoader);
        watchPanelBackground(classLoader);
        watchDefaultDock(classLoader);
        HookUtils.log("Sidebar Real-Time G2 Liquid Glass Blur active.");
    }

    private static void configureOverlayWindow() {
        try {
            Class clsFindClass = XposedHelpers.findClass("android.view.WindowManagerGlobal", (ClassLoader) null);
            XC_MethodHook xC_MethodHook = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.SidebarBlurHook.1
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    if (methodHookParam.args.length < 2 || !(methodHookParam.args[1] instanceof WindowManager.LayoutParams)) {
                        return;
                    }
                    WindowManager.LayoutParams layoutParams = (WindowManager.LayoutParams) methodHookParam.args[1];
                    if ("EdgeGameModeView".contentEquals(layoutParams.getTitle())) {
                        layoutParams.flags |= 16777216;
                    }
                }
            };
            XposedBridge.hookAllMethods(clsFindClass, "addView", xC_MethodHook);
            XposedBridge.hookAllMethods(clsFindClass, "updateViewLayout", xC_MethodHook);
        } catch (Throwable th) {
            HookUtils.log("Blur window setup skip: " + th.getMessage());
        }
    }

    private static void wrapDockArtwork(ClassLoader classLoader) {
        HookUtils.safeHook(classLoader, DOCK_CALLBACK, "b", Drawable.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.SidebarBlurHook.2
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                View view = (View) XposedHelpers.getObjectField(methodHookParam.thisObject, "a");
                if (view == null || methodHookParam.args[0] == null) {
                    return;
                }
                SidebarBlurHook.trackSurface(view, "dock").stock = (Drawable) methodHookParam.args[0];
                methodHookParam.args[0] = SidebarBlurHook.glassFor(view, "dock");
            }
        });
    }

    private static void watchDefaultDock(ClassLoader classLoader) {
        HookUtils.safeHook(classLoader, DOCK, "H0", View.class, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.SidebarBlurHook.3
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                View view = (View) methodHookParam.thisObject;
                if (methodHookParam.hasThrowable()) {
                    return;
                }
                SidebarBlurHook.trackSurface(view, "dock");
                SidebarBlurHook.applySurface(view);
            }
        });
    }

    private static void watchPanelBackground(ClassLoader classLoader) {
        try {
            final Class clsFindClass = XposedHelpers.findClass(PANEL, classLoader);
            XC_MethodHook xC_MethodHook = new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.SidebarBlurHook.4
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    if (Boolean.TRUE.equals(SidebarBlurHook.APPLYING.get())) {
                        return;
                    }
                    View view = (View) methodHookParam.thisObject;
                    Drawable drawable = (Drawable) methodHookParam.args[0];
                    if (drawable instanceof GlassDrawable) {
                        return;
                    }
                    if (clsFindClass.isInstance(view) && SidebarBlurHook.hasId(view, SidebarBlurHook.PANEL_CONTAINER_ID)) {
                        SidebarBlurHook.trackSurface(view, "viewport");
                    } else if (clsFindClass.isInstance(view) && SidebarBlurHook.hasId(view, SidebarBlurHook.ANIMATED_PANEL_ID)) {
                        SidebarBlurHook.trackSurface(view, "panel");
                    }
                    SurfaceState surfaceState = (SurfaceState) SidebarBlurHook.SURFACES.get(view);
                    if (surfaceState == null) {
                        return;
                    }
                    Drawable background = view.getBackground();
                    if ((background instanceof GlassDrawable) && background != drawable) {
                        methodHookParam.setObjectExtra("previousGlass", background);
                    }
                    surfaceState.stock = drawable;
                    if ("viewport".equals(surfaceState.label)) {
                        methodHookParam.args[0] = null;
                    } else if ("panel".equals(surfaceState.label)) {
                        methodHookParam.args[0] = SidebarBlurHook.glassFor(view, "panel");
                    }
                }

                protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    GlassDrawable glassDrawable = (GlassDrawable) methodHookParam.getObjectExtra("previousGlass");
                    if (glassDrawable == null || ((View) methodHookParam.thisObject).getBackground() == glassDrawable) {
                        return;
                    }
                    glassDrawable.releaseBlur();
                }
            };
            XposedHelpers.findAndHookMethod(View.class, "setBackground", new Object[]{Drawable.class, xC_MethodHook});
            XposedHelpers.findAndHookMethod(View.class, "setBackgroundDrawable", new Object[]{Drawable.class, xC_MethodHook});
            XposedHelpers.findAndHookMethod(View.class, "setBackgroundColor", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.SidebarBlurHook.5
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    if (Boolean.TRUE.equals(SidebarBlurHook.APPLYING.get())) {
                        return;
                    }
                    View view = (View) methodHookParam.thisObject;
                    if (SidebarBlurHook.hasId(view, SidebarBlurHook.PANEL_DECOR_ID)) {
                        int iIntValue = ((Integer) methodHookParam.args[0]).intValue();
                        int identifier = view.getResources().getIdentifier(SidebarBlurHook.STOCK_PANEL_COLOR, "color", "com.vivo.gamecube");
                        if (identifier == 0) {
                            return;
                        }
                        int color = view.getContext().getColor(identifier);
                        if (iIntValue == color || SidebarBlurHook.SURFACES.containsKey(view)) {
                            SidebarBlurHook.trackSurface(view, "decor").stockColor = iIntValue;
                        }
                        if (iIntValue == color) {
                            methodHookParam.args[0] = 0;
                        }
                    }
                }
            }});
            XposedHelpers.findAndHookMethod(View.class, "setAlpha", new Object[]{Float.TYPE, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.SidebarBlurHook.6
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    View view = (View) methodHookParam.thisObject;
                    if (SidebarBlurHook.hasId(view, SidebarBlurHook.ANIMATED_PANEL_ID) && clsFindClass.isInstance(view)) {
                        Drawable background = view.getBackground();
                        if (background instanceof GlassDrawable) {
                            ((GlassDrawable) background).updateBlurAlpha();
                        }
                    }
                }
            }});
            XposedBridge.hookAllConstructors(clsFindClass, new XC_MethodHook() { // from class: com.ultragamemode.plus.hooks.SidebarBlurHook.7
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    if (methodHookParam.hasThrowable()) {
                        return;
                    }
                    ((View) methodHookParam.thisObject).addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() { // from class: com.ultragamemode.plus.hooks.SidebarBlurHook.7.1
                        @Override // android.view.View.OnAttachStateChangeListener
                        public void onViewDetachedFromWindow(View view) {
                        }

                        @Override // android.view.View.OnAttachStateChangeListener
                        public void onViewAttachedToWindow(View view) {
                            if (SidebarBlurHook.hasId(view, SidebarBlurHook.PANEL_CONTAINER_ID)) {
                                SidebarBlurHook.trackSurface(view, "viewport");
                                SidebarBlurHook.applySurface(view);
                            } else if (SidebarBlurHook.hasId(view, SidebarBlurHook.ANIMATED_PANEL_ID)) {
                                SidebarBlurHook.trackSurface(view, "panel");
                                SidebarBlurHook.applySurface(view);
                            }
                        }
                    });
                }
            });
        } catch (Throwable th) {
            HookUtils.log("Blur panel setup skip: " + th.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static SurfaceState trackSurface(View view, String str) {
        WeakHashMap<View, SurfaceState> weakHashMap = SURFACES;
        SurfaceState surfaceState = weakHashMap.get(view);
        if (surfaceState != null) {
            return surfaceState;
        }
        Drawable background = view.getBackground();
        if (background instanceof GlassDrawable) {
            background = null;
        }
        SurfaceState surfaceState2 = new SurfaceState(str, background);
        weakHashMap.put(view, surfaceState2);
        return surfaceState2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void applySurface(View view) {
        SurfaceState surfaceState = SURFACES.get(view);
        if (surfaceState == null) {
            return;
        }
        String str = surfaceState.label;
        str.hashCode();
        switch (str) {
            case "decor":
                int identifier = view.getResources().getIdentifier(STOCK_PANEL_COLOR, "color", "com.vivo.gamecube");
                int i = surfaceState.stockColor;
                int i2 = (identifier == 0 || i != view.getContext().getColor(identifier)) ? i : 0;
                APPLYING.set(true);
                try {
                    view.setBackgroundColor(i2);
                    return;
                } finally {
                    APPLYING.remove();
                }
            case "panel":
                View viewFindViewById = view.findViewById(resourceId(view, PANEL_MASK_ID));
                if (viewFindViewById != null && viewFindViewById.getForeground() != null) {
                    viewFindViewById.setForeground(null);
                    break;
                }
                break;
            case "viewport":
                if (((OverlayGlass) XposedHelpers.getAdditionalInstanceField(view, "ultraBlurOverlay")) == null) {
                    setMaterialBackground(view, null);
                    OverlayGlass overlayGlass = new OverlayGlass((ViewGroup) view);
                    XposedHelpers.setAdditionalInstanceField(view, "ultraBlurOverlay", overlayGlass);
                    view.addOnAttachStateChangeListener(overlayGlass);
                    overlayGlass.onViewAttachedToWindow(view);
                    return;
                }
                return;
        }
        setMaterialBackground(view, glassFor(view, surfaceState.label));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void setMaterialBackground(View view, Drawable drawable) {
        if (view.getBackground() == drawable) {
            return;
        }
        APPLYING.set(true);
        try {
            view.setBackground(drawable);
        } finally {
            APPLYING.remove();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static GlassDrawable glassFor(View view, String str) {
        Drawable background = view.getBackground();
        return background instanceof GlassDrawable ? (GlassDrawable) background : new GlassDrawable(view, str);
    }

    private static int resourceId(View view, String str) {
        return view.getResources().getIdentifier(str, "id", "com.vivo.gamecube");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean hasId(View view, String str) {
        int iResourceId = resourceId(view, str);
        return iResourceId != 0 && view.getId() == iResourceId;
    }

    private static final class SurfaceState {
        final String label;
        Drawable stock;
        int stockColor;

        SurfaceState(String str, Drawable drawable) {
            this.label = str;
            this.stock = drawable;
        }
    }

    private static final class OverlayGlass implements ViewTreeObserver.OnPreDrawListener, View.OnAttachStateChangeListener {
        private GlassDrawable fixedGlass;
        private ViewTreeObserver observer;
        private Rect previousClip;
        private final ViewGroup viewport;
        private final Rect frame = new Rect();
        private final Rect appliedClip = new Rect();

        OverlayGlass(ViewGroup viewGroup) {
            this.viewport = viewGroup;
        }

        @Override // android.view.View.OnAttachStateChangeListener
        public void onViewAttachedToWindow(View view) {
            ViewTreeObserver viewTreeObserver = view.getViewTreeObserver();
            this.observer = viewTreeObserver;
            viewTreeObserver.addOnPreDrawListener(this);
        }

        @Override // android.view.View.OnAttachStateChangeListener
        public void onViewDetachedFromWindow(View view) {
            ViewTreeObserver viewTreeObserver = this.observer;
            if (viewTreeObserver != null && viewTreeObserver.isAlive()) {
                this.observer.removeOnPreDrawListener(this);
            }
            this.observer = null;
            setSliding(false);
            view.removeOnAttachStateChangeListener(this);
            XposedHelpers.removeAdditionalInstanceField(view, "ultraBlurOverlay");
        }

        @Override // android.view.ViewTreeObserver.OnPreDrawListener
        public boolean onPreDraw() {
            boolean z = false;
            if (this.viewport.getWindowVisibility() != 0 || !this.viewport.isShown()) {
                setSliding(false);
                return true;
            }
            boolean z2 = false;
            boolean z3 = false;
            boolean z4 = false;
            for (int i = 0; i < this.viewport.getChildCount(); i++) {
                View childAt = this.viewport.getChildAt(i);
                if (SidebarBlurHook.hasId(childAt, SidebarBlurHook.ANIMATED_PANEL_ID) && childAt.getVisibility() == 0) {
                    if (childAt.getScaleX() != 1.0f || childAt.getScaleY() != 1.0f) {
                        z4 = true;
                    } else if (childAt.getAlpha() > 0.0f && Math.abs(childAt.getTranslationX()) > 0.5f) {
                        z2 = true;
                    } else if (childAt.getAlpha() == 1.0f) {
                        z3 = true;
                    }
                }
            }
            if (z2 || (this.fixedGlass != null && z3 && !z4)) {
                z = true;
            }
            setSliding(z);
            return true;
        }

        private void setSliding(boolean z) {
            if (z) {
                if (this.fixedGlass == null) {
                    this.previousClip = this.viewport.getClipBounds();
                    this.fixedGlass = new GlassDrawable(this.viewport, "overlay frame");
                    this.appliedClip.setEmpty();
                }
                SidebarBlurHook.setMaterialBackground(this.viewport, this.fixedGlass);
                this.frame.set(0, 0, this.viewport.getWidth(), this.viewport.getHeight());
                Rect rect = this.previousClip;
                if (rect != null && !this.frame.intersect(rect)) {
                    this.frame.setEmpty();
                }
                if (!this.appliedClip.equals(this.frame)) {
                    this.viewport.setClipBounds(this.frame);
                    this.appliedClip.set(this.frame);
                }
            } else if (this.fixedGlass != null) {
                SidebarBlurHook.setMaterialBackground(this.viewport, null);
                this.viewport.setClipBounds(this.previousClip);
                this.fixedGlass = null;
                this.previousClip = null;
            }
            for (int i = 0; i < this.viewport.getChildCount(); i++) {
                View childAt = this.viewport.getChildAt(i);
                if (SidebarBlurHook.hasId(childAt, SidebarBlurHook.ANIMATED_PANEL_ID)) {
                    Drawable background = childAt.getBackground();
                    if (background instanceof GlassDrawable) {
                        ((GlassDrawable) background).setSuppressed(z);
                    }
                }
            }
        }
    }

    private static final class GlassDrawable extends Drawable implements Drawable.Callback, View.OnAttachStateChangeListener {
        private Object attemptedRoot;
        private Drawable blur;
        private final float density;
        private final View host;
        private final String label;
        private float radius;
        private Shader rimLight;
        private boolean suppressed;
        private final Paint paint = new Paint(1);
        private final RectF rect = new RectF();
        private final RectF rim = new RectF();
        private int alpha = 255;

        @Override // android.graphics.drawable.Drawable
        public int getOpacity() {
            return -3;
        }

        @Override // android.view.View.OnAttachStateChangeListener
        public void onViewAttachedToWindow(View view) {
        }

        @Override // android.graphics.drawable.Drawable
        public void setColorFilter(ColorFilter colorFilter) {
        }

        GlassDrawable(View view, String str) {
            this.host = view;
            this.label = str;
            this.density = view.getResources().getDisplayMetrics().density;
        }

        @Override // android.graphics.drawable.Drawable
        protected void onBoundsChange(Rect rect) {
            this.rect.set(rect);
            this.radius = Math.min(this.density * 24.0f, Math.min(this.rect.width(), this.rect.height()) * 0.5f);
            this.rim.set(this.rect);
            RectF rectF = this.rim;
            float f = this.density;
            rectF.inset(f, f);
            if (!this.rect.isEmpty()) {
                this.rimLight = new LinearGradient(this.rect.left, this.rect.top, this.rect.right, this.rect.bottom, new int[]{-1023410177, 939524095, 352321535, -1997867265}, new float[]{0.0f, 0.26f, 0.62f, 1.0f}, Shader.TileMode.CLAMP);
            }
            Drawable drawable = this.blur;
            if (drawable != null) {
                configure(drawable, "setCornerRadius", Float.valueOf(this.radius));
                this.blur.setBounds(rect);
            }
        }

        @Override // android.graphics.drawable.Drawable
        public void draw(Canvas canvas) {
            if (this.suppressed || this.rect.isEmpty()) {
                return;
            }
            if (canvas.isHardwareAccelerated()) {
                ensureNativeBlur();
            }
            if (this.blur != null && canvas.isHardwareAccelerated()) {
                this.blur.draw(canvas);
            }
            this.paint.setStyle(Paint.Style.FILL);
            this.paint.setShader(null);
            this.paint.setColor(this.blur == null ? 1544952358 : 1142036005);
            Paint paint = this.paint;
            paint.setAlpha((paint.getAlpha() * this.alpha) / 255);
            RectF rectF = this.rect;
            float f = this.radius;
            canvas.drawRoundRect(rectF, f, f, this.paint);
            this.paint.setColor(-1);
            this.paint.setStyle(Paint.Style.STROKE);
            this.paint.setStrokeWidth(this.density * 1.2f);
            this.paint.setShader(this.rimLight);
            this.paint.setAlpha(this.alpha);
            float fMax = Math.max(0.0f, this.radius - this.density);
            canvas.drawRoundRect(this.rim, fMax, fMax, this.paint);
            this.paint.setShader(null);
        }

        private void ensureNativeBlur() {
            if (this.host.isAttachedToWindow()) {
                try {
                    Object objCallMethod = XposedHelpers.callMethod(this.host, "getViewRootImpl", new Object[0]);
                    if (objCallMethod != null && objCallMethod != this.attemptedRoot) {
                        releaseBlur();
                        this.attemptedRoot = objCallMethod;
                        Drawable drawable = (Drawable) XposedHelpers.callMethod(objCallMethod, "createBackgroundBlurDrawable", new Object[0]);
                        configure(drawable, "enableWindowBlurG2Style", 1);
                        configure(drawable, "setColorGain", Float.valueOf(1.0f), Float.valueOf(1.0f), Float.valueOf(1.4f));
                        configure(drawable, "setGlassEffect", Float.valueOf(0.82f), Float.valueOf(0.32f));
                        configure(drawable, "setGlassEffectLensRefraction", Float.valueOf(0.3f));
                        configure(drawable, "setGlassEffectDispersion", Float.valueOf(0.1f));
                        configure(drawable, "setGlassEffectDispersionSaturation", Float.valueOf(1.25f));
                        configure(drawable, "setGlassEffectInnerStrokeLight", -1, Float.valueOf(0.42f), Float.valueOf(135.0f), Float.valueOf(0.48f), Float.valueOf(0.48f), 2, Float.valueOf(1.0f));
                        configure(drawable, "setCornerRadius", Float.valueOf(this.radius));
                        configure(drawable, "setBlurRadius", Integer.valueOf(Math.round(this.density * 13.0f)));
                        drawable.setBounds(getBounds());
                        drawable.setVisible(isVisible(), false);
                        drawable.setCallback(this);
                        this.blur = drawable;
                        updateBlurAlpha();
                        this.host.addOnAttachStateChangeListener(this);
                    }
                } catch (Throwable unused) {
                }
            }
        }

        void releaseBlur() {
            Drawable drawable = this.blur;
            if (drawable != null) {
                drawable.setVisible(false, false);
                this.blur.setCallback(null);
                this.blur = null;
                this.host.removeOnAttachStateChangeListener(this);
            }
            this.attemptedRoot = null;
        }

        @Override // android.view.View.OnAttachStateChangeListener
        public void onViewDetachedFromWindow(View view) {
            releaseBlur();
        }

        private static boolean configure(Drawable drawable, String str, Object... objArr) {
            try {
                XposedHelpers.callMethod(drawable, str, objArr);
                return true;
            } catch (Throwable unused) {
                return false;
            }
        }

        @Override // android.graphics.drawable.Drawable
        public boolean setVisible(boolean z, boolean z2) {
            Drawable drawable = this.blur;
            if (drawable != null) {
                drawable.setVisible(z && !this.suppressed, z2);
            }
            return super.setVisible(z, z2);
        }

        void setSuppressed(boolean z) {
            if (this.suppressed == z) {
                return;
            }
            this.suppressed = z;
            Drawable drawable = this.blur;
            if (drawable != null) {
                drawable.setVisible(isVisible() && !z, false);
            }
            invalidateSelf();
        }

        @Override // android.graphics.drawable.Drawable
        public void getOutline(Outline outline) {
            Rect bounds = getBounds();
            if (bounds == null || bounds.isEmpty()) {
                return;
            }
            outline.setRoundRect(bounds, this.radius);
            outline.setAlpha(0.36f);
        }

        @Override // android.graphics.drawable.Drawable
        public void setAlpha(int i) {
            this.alpha = i;
            updateBlurAlpha();
            invalidateSelf();
        }

        void updateBlurAlpha() {
            Drawable drawable = this.blur;
            if (drawable != null) {
                drawable.setAlpha(Math.round(this.alpha * this.host.getAlpha()));
            }
        }

        @Override // android.graphics.drawable.Drawable.Callback
        public void invalidateDrawable(Drawable drawable) {
            invalidateSelf();
        }

        @Override // android.graphics.drawable.Drawable.Callback
        public void scheduleDrawable(Drawable drawable, Runnable runnable, long j) {
            scheduleSelf(runnable, j);
        }

        @Override // android.graphics.drawable.Drawable.Callback
        public void unscheduleDrawable(Drawable drawable, Runnable runnable) {
            unscheduleSelf(runnable);
        }
    }
}
