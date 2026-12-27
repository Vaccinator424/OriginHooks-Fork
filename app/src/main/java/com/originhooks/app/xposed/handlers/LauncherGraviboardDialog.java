package com.originhooks.app.xposed.handlers;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Collections;

/**
 * Native OriginHooks Miuix/Monet full-screen settings page for Shake-to-Gravity (Graviboard),
 * complete with a LIVE physics sandbox preview that responds to BOTH real phone tilt & finger throws!
 */
public final class LauncherGraviboardDialog {
    private static final int[] ICON_COLORS = {
        0xFF3B82F6, 0xFF10B981, 0xFFF59E0B, 0xFFEC4899,
        0xFF8B5CF6, 0xFF06B6D4, 0xFFEF4444, 0xFF22C55E,
        0xFF6366F1, 0xFFF97316
    };
    private static final String[] ICON_LABELS = {
        "G", "M", "Z", "F", "T", "Y", "S", "C", "P", "W"
    };

    private LauncherGraviboardDialog() {}

    public static void show(Context rawContext) {
        show(rawContext, null);
    }

    public static void show(Context rawContext, final Runnable onDismiss) {
        final Context ctx = MiuixUiHelper.unwrapActivity(rawContext);
        if (ctx == null) return;

        final boolean isVi = MiuixUiHelper.resolveVietnamese(ctx);
        LauncherGraviboardConfig.Snapshot init = LauncherGraviboardConfig.readFromApp(ctx);
        final int[] stateShake = { init.shakeTenths };
        final int[] stateGravity = { init.gravityPct };
        final int[] stateBounce = { init.bouncePct };
        final boolean[] stateTilt = { init.tiltEnabled };
        final boolean[] stateTouch = { init.touchInteract };
        final boolean[] stateWidgets = { init.includeWidgets };
        final boolean[] stateHaptic = { init.haptic };

        final MiuixUiHelper.PageScaffold page = MiuixUiHelper.createFullScreenPage(
            ctx,
            isVi ? "Trọng lực màn hình (Graviboard)" : "Home Screen Gravity (Graviboard)",
            formatSub(init, isVi)
        );
        final MiuixUiHelper.Palette p = page.p;
        final LinearLayout body = page.body;

        // ---- Section 1: Live Interactive Physics Sandbox ----
        MiuixUiHelper.addSectionTitle(
            ctx, body, p,
            isVi ? "Xem thử vật lý thật (Nghiêng máy hoặc ném icon)" : "Live Physics Sandbox (Tilt Phone or Fling Icons)"
        );
        LinearLayout previewCard = MiuixUiHelper.addCard(ctx, body, p);
        previewCard.setPadding(p.dp(10), p.dp(8), p.dp(10), p.dp(10));

        LinearLayout prevTop = new LinearLayout(ctx);
        prevTop.setOrientation(LinearLayout.HORIZONTAL);
        prevTop.setGravity(Gravity.CENTER_VERTICAL);
        prevTop.setPadding(p.dp(4), 0, p.dp(4), p.dp(8));

        TextView tvHint = new TextView(ctx);
        tvHint.setText(isVi ? "Nhấn Thả rơi rồi nghiêng máy / hất icon!" : "Tap Drop, then tilt phone or fling icons!");
        tvHint.setTextSize(12.2f);
        tvHint.setTextColor(p.onSurfaceSummary);
        tvHint.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        prevTop.addView(tvHint);

        final TextView btnToggleDrop = new TextView(ctx);
        btnToggleDrop.setText(isVi ? "Thả rơi" : "Drop");
        btnToggleDrop.setTextSize(12.5f);
        btnToggleDrop.setTypeface(Typeface.DEFAULT_BOLD);
        btnToggleDrop.setTextColor(p.onPrimaryContainer);
        btnToggleDrop.setBackground(MiuixUiHelper.roundRect(p.primaryContainer, p.dp(12)));
        btnToggleDrop.setPadding(p.dp(12), p.dp(6), p.dp(12), p.dp(6));
        prevTop.addView(btnToggleDrop);
        previewCard.addView(prevTop);

        final GraviboardPreviewStage stage = new GraviboardPreviewStage(ctx, p, isVi, btnToggleDrop);
        stage.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, p.dp(220)
        ));
        previewCard.addView(stage);

        final Runnable syncAndRefresh = new Runnable() {
            @Override
            public void run() {
                LauncherGraviboardConfig.Snapshot snap = new LauncherGraviboardConfig.Snapshot(
                    stateShake[0], stateGravity[0], stateBounce[0],
                    stateTilt[0], stateTouch[0], stateWidgets[0], stateHaptic[0]
                );
                LauncherGraviboardConfig.writeFromApp(ctx, snap);
                stage.setConfig(snap);
                page.subtitleView.setText(formatSub(snap, isVi));
            }
        };

        btnToggleDrop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stage.toggleGravity();
            }
        });

        // ---- Section 2: Physics & Shake Tuning ----
        MiuixUiHelper.addSectionTitle(ctx, body, p, isVi ? "Tinh chỉnh lắc & vật lý" : "Shake & Physics Tuning");
        LinearLayout cardSliders = MiuixUiHelper.addCard(ctx, body, p);

        final TextView tvShake = new TextView(ctx);
        final MiuixUiHelper.MiuixSlider slShake = MiuixUiHelper.addSliderRow(
            ctx, cardSliders, p,
            isVi ? "Lực lắc kích hoạt (1.3G nhẹ – 5.0G rất mạnh)" : "Shake Force Threshold (1.3G Light – 5.0G Very Hard)",
            tvShake, 13, 50, 1, stateShake[0], " /10G", false,
            new MiuixUiHelper.OnSliderListener() {
                @Override
                public void onChanged(int value, boolean finished) {
                    stateShake[0] = value;
                    tvShake.setText(formatG(value));
                    syncAndRefresh.run();
                }
            }
        );
        tvShake.setText(formatG(stateShake[0]));

        final TextView tvGrav = new TextView(ctx);
        final MiuixUiHelper.MiuixSlider slGrav = MiuixUiHelper.addSliderRow(
            ctx, cardSliders, p,
            isVi ? "Cường độ trọng lực" : "Gravity Strength",
            tvGrav, 50, 180, 5, stateGravity[0], "%", true,
            new MiuixUiHelper.OnSliderListener() {
                @Override
                public void onChanged(int value, boolean finished) {
                    stateGravity[0] = value;
                    syncAndRefresh.run();
                }
            }
        );

        final TextView tvBounce = new TextView(ctx);
        final MiuixUiHelper.MiuixSlider slBounce = MiuixUiHelper.addSliderRow(
            ctx, cardSliders, p,
            isVi ? "Độ nảy va chạm (Bounciness)" : "Collision Bounciness",
            tvBounce, 15, 85, 5, stateBounce[0], "%", true,
            new MiuixUiHelper.OnSliderListener() {
                @Override
                public void onChanged(int value, boolean finished) {
                    stateBounce[0] = value;
                    syncAndRefresh.run();
                }
            }
        );

        // ---- Section 3: Behavior Toggles ----
        MiuixUiHelper.addSectionTitle(ctx, body, p, isVi ? "Hành vi & Tương tác" : "Behavior & Interaction");
        LinearLayout cardOpts = MiuixUiHelper.addCard(ctx, body, p);

        final MiuixUiHelper.MiuixSwitch swTilt = MiuixUiHelper.addSwitchRow(
            ctx, cardOpts, p,
            isVi ? "Nghiêng máy theo cảm biến thật" : "Follow Phone Tilt (Accelerometer)",
            isVi ? "Nghiêng hoặc lật ngược điện thoại để icon trượt, lăn theo hướng trọng lực"
                 : "Tilt or flip your phone so icons roll & slide with real gravity",
            stateTilt[0], false,
            new MiuixUiHelper.OnToggleListener() {
                @Override
                public void onToggled(boolean checked) {
                    stateTilt[0] = checked;
                    syncAndRefresh.run();
                }
            }
        );

        final MiuixUiHelper.MiuixSwitch swTouch = MiuixUiHelper.addSwitchRow(
            ctx, cardOpts, p,
            isVi ? "Chạm tay hất / ném icon" : "Finger Grab & Fling Icons",
            isVi ? "Giữ kéo để ném icon bay tung tóe; chạm nhanh vẫn mở app bình thường"
                 : "Grab & fling fallen icons with your finger; quick taps still open apps",
            stateTouch[0], true,
            new MiuixUiHelper.OnToggleListener() {
                @Override
                public void onToggled(boolean checked) {
                    stateTouch[0] = checked;
                    syncAndRefresh.run();
                }
            }
        );

        final MiuixUiHelper.MiuixSwitch swWidgets = MiuixUiHelper.addSwitchRow(
            ctx, cardOpts, p,
            isVi ? "Cho rơi cả Widget lớn" : "Drop Large Widgets Too",
            isVi ? "Tắt nếu chỉ muốn rơi Icon & Thư mục, giữ nguyên Widget đứng yên"
                 : "Disable to keep large widgets anchored while icons fall",
            stateWidgets[0], true,
            new MiuixUiHelper.OnToggleListener() {
                @Override
                public void onToggled(boolean checked) {
                    stateWidgets[0] = checked;
                    syncAndRefresh.run();
                }
            }
        );

        final MiuixUiHelper.MiuixSwitch swHaptic = MiuixUiHelper.addSwitchRow(
            ctx, cardOpts, p,
            isVi ? "Rung nhẹ khi lắc kích hoạt / hồi phục" : "Haptic Feedback on Shake",
            isVi ? "Tạo cảm giác rung gọn tay mỗi khi bật hoặc thu hồi trọng lực"
                 : "Light haptic pulse whenever shake toggles gravity ON/OFF",
            stateHaptic[0], true,
            new MiuixUiHelper.OnToggleListener() {
                @Override
                public void onToggled(boolean checked) {
                    stateHaptic[0] = checked;
                    syncAndRefresh.run();
                }
            }
        );

        MiuixUiHelper.addDivider(ctx, cardOpts, p);
        LinearLayout resetWrap = new LinearLayout(ctx);
        resetWrap.setPadding(0, p.dp(10), 0, p.dp(10));
        TextView btnReset = MiuixUiHelper.createTonalButton(
            ctx, p,
            isVi ? "Khôi phục mặc định" : "Reset Defaults",
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    LauncherGraviboardConfig.Snapshot def = LauncherGraviboardConfig.Snapshot.defaults();
                    stateShake[0] = def.shakeTenths;
                    stateGravity[0] = def.gravityPct;
                    stateBounce[0] = def.bouncePct;
                    stateTilt[0] = def.tiltEnabled;
                    stateTouch[0] = def.touchInteract;
                    stateWidgets[0] = def.includeWidgets;
                    stateHaptic[0] = def.haptic;

                    slShake.setValue(def.shakeTenths);
                    tvShake.setText(formatG(def.shakeTenths));
                    slGrav.setValue(def.gravityPct);
                    tvGrav.setText(def.gravityPct + "%");
                    slBounce.setValue(def.bouncePct);
                    tvBounce.setText(def.bouncePct + "%");
                    swTilt.setChecked(def.tiltEnabled);
                    swTouch.setChecked(def.touchInteract);
                    swWidgets.setChecked(def.includeWidgets);
                    swHaptic.setChecked(def.haptic);
                    syncAndRefresh.run();
                }
            }
        );
        btnReset.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        resetWrap.addView(btnReset);
        cardOpts.addView(resetWrap);

        // ---- Section 4: Usage Tip ----
        MiuixUiHelper.addSectionTitle(ctx, body, p, isVi ? "Cách dùng & Tiết kiệm pin" : "Usage & Battery Info");
        LinearLayout cardTip = MiuixUiHelper.addCard(ctx, body, p);
        TextView tvTip = new TextView(ctx);
        tvTip.setText(isVi
            ? "• Ra màn hình chính → lắc mạnh điện thoại 1 cái để bật Chế độ Trọng lực trên TẤT CẢ các trang!\n"
              + "• Vuốt qua các tab khác → icon/widget ở trang mới cũng tự động rơi xuống theo!\n"
              + "• Nghiêng máy hoặc lấy tay kéo/ném icon thoải mái.\n"
              + "• Lắc mạnh thêm 1 lần nữa (ở bất kỳ trang nào) để hút nam châm hồi phục mượt mà về vị trí cũ.\n"
              + "• Khi mở app khác hoặc tắt màn hình, cảm biến gia tốc tự động ngắt hoàn toàn (0% pin)."
            : "• On Home Screen, shake firmly once to enable Gravity Mode across ALL pages!\n"
              + "• Swipe to other tabs — icons & widgets on every tab drop automatically too!\n"
              + "• Tilt your phone or grab & fling icons with your finger.\n"
              + "• Shake firmly again (on any tab) to magnetically restore all pages.\n"
              + "• Accelerometer automatically unregisters when screen is off or in other apps (0% battery drain).");
        tvTip.setTextSize(12.5f);
        tvTip.setLineSpacing(p.dp(2), 1f);
        tvTip.setTextColor(p.onSurfaceSummary);
        tvTip.setPadding(0, p.dp(12), 0, p.dp(12));
        cardTip.addView(tvTip);

        // ---- Sticky Native Bottom Force Stop Launcher Button ----
        TextView btnForceLauncher = MiuixUiHelper.createPrimaryButton(
            ctx, p,
            isVi ? "Buộc dừng Launcher (com.bbk.launcher2)" : "Force Stop Launcher",
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    MiuixUiHelper.triggerForceStop(
                        ctx,
                        Collections.singletonList(WindowStyleConfig.PKG_BBK_LAUNCHER),
                        "Trình khởi chạy (Launcher)",
                        "Launcher"
                    );
                }
            }
        );
        btnForceLauncher.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        page.bottomBar.addView(btnForceLauncher);

        page.dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                stage.stopAndRelease();
            }
        });

        syncAndRefresh.run();
        if (onDismiss != null) {
            page.dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    onDismiss.run();
                }
            });
        }
        page.dialog.show();
    }

    private static String formatG(int tenths) {
        return (tenths / 10) + "." + (tenths % 10) + "G";
    }

    private static String formatSub(LauncherGraviboardConfig.Snapshot s, boolean isVi) {
        return (isVi ? "Lắc " : "Shake ") + formatG(s.shakeTenths)
            + " • " + (isVi ? "Trọng lực " : "Gravity ") + s.gravityPct + "%"
            + " • " + (isVi ? "Nảy " : "Bounce ") + s.bouncePct + "%";
    }

    private static final class GraviboardPreviewStage extends FrameLayout {
        private final MiuixUiHelper.Palette p;
        private final boolean isVi;
        private final TextView toggleBtn;
        private final FrameLayout iconsLayer;
        private final GraviboardPhysicsEngine engine = new GraviboardPhysicsEngine();
        private LauncherGraviboardConfig.Snapshot cfg = LauncherGraviboardConfig.Snapshot.defaults();

        private SensorManager sm;
        private Sensor accel;
        private boolean sensorActive;
        private boolean framePosted;
        private long lastNanos;

        private final SensorEventListener previewSensor = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent event) {
                if (event == null || event.values == null || event.values.length < 3) return;
                if (engine.isFalling()) {
                    engine.setGravityVectorG(-event.values[0] / 9.80665f, event.values[1] / 9.80665f);
                }
            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {}
        };

        private final Choreographer.FrameCallback frameCb = new Choreographer.FrameCallback() {
            @Override
            public void doFrame(long frameTimeNanos) {
                framePosted = false;
                if (!engine.isRunning()) {
                    updateBtnText();
                    return;
                }
                float dt = lastNanos == 0L ? 0.016f : ((frameTimeNanos - lastNanos) * 1e-9f);
                lastNanos = frameTimeNanos;
                if (engine.step(dt, cfg)) {
                    postFrame();
                } else {
                    stopSensor();
                    updateBtnText();
                }
            }
        };

        GraviboardPreviewStage(Context ctx, MiuixUiHelper.Palette p, boolean isVi, TextView toggleBtn) {
            super(ctx);
            this.p = p;
            this.isVi = isVi;
            this.toggleBtn = toggleBtn;

            GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                p.dark
                    ? new int[] { 0xFF141824, 0xFF1D2640, 0xFF161D30 }
                    : new int[] { 0xFFDCE7FF, 0xFFEFE6FF, 0xFFD9EEFF }
            );
            bg.setCornerRadius(p.dp(16));
            setBackground(bg);
            setClipChildren(true);
            setClipToPadding(true);

            iconsLayer = new FrameLayout(ctx);
            iconsLayer.setClipChildren(false);
            iconsLayer.setClipToPadding(false);
            addView(iconsLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            ));

            // 1 mini 2x1 widget + 10 colorful mini icons
            TextView widget = new TextView(ctx);
            widget.setText("18:20 • 22°C");
            widget.setTextColor(Color.WHITE);
            widget.setTextSize(12.5f);
            widget.setTypeface(Typeface.DEFAULT_BOLD);
            widget.setGravity(Gravity.CENTER);
            widget.setBackground(MiuixUiHelper.roundRect(0xFF0EA5E9, p.dp(13)));
            iconsLayer.addView(widget);

            for (int i = 0; i < ICON_COLORS.length; i++) {
                TextView ic = new TextView(ctx);
                ic.setText(ICON_LABELS[i]);
                ic.setTextColor(Color.WHITE);
                ic.setTextSize(13f);
                ic.setTypeface(Typeface.DEFAULT_BOLD);
                ic.setGravity(Gravity.CENTER);
                ic.setBackground(MiuixUiHelper.roundRect(ICON_COLORS[i], p.dp(10)));
                iconsLayer.addView(ic);
            }

            try {
                sm = (SensorManager) ctx.getSystemService(Context.SENSOR_SERVICE);
                if (sm != null) accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            } catch (Throwable ignored) {}
        }

        void setConfig(LauncherGraviboardConfig.Snapshot s) {
            this.cfg = s != null ? s : LauncherGraviboardConfig.Snapshot.defaults();
        }

        void toggleGravity() {
            if (engine.isFalling()) {
                engine.startReturning();
                updateBtnText();
                return;
            }
            if (engine.isRunning()) return;

            boolean started = engine.startFalling(
                iconsLayer,
                p.dp(6), p.dp(6), p.dp(6), p.dp(6),
                cfg.includeWidgets,
                140f * p.d, -60f * p.d
            );
            if (started) {
                startSensor();
                lastNanos = 0L;
                postFrame();
                updateBtnText();
            }
        }

        void stopAndRelease() {
            if (framePosted) {
                Choreographer.getInstance().removeFrameCallback(frameCb);
                framePosted = false;
            }
            stopSensor();
            engine.resetImmediate();
        }

        private void updateBtnText() {
            if (engine.isFalling()) {
                toggleBtn.setText(isVi ? "Hồi phục" : "Restore");
            } else {
                toggleBtn.setText(isVi ? "Thả rơi" : "Drop");
            }
        }

        private void startSensor() {
            if (sensorActive || sm == null || accel == null) return;
            try {
                sensorActive = sm.registerListener(previewSensor, accel, SensorManager.SENSOR_DELAY_GAME);
            } catch (Throwable ignored) {}
        }

        private void stopSensor() {
            if (sensorActive && sm != null) {
                try {
                    sm.unregisterListener(previewSensor);
                } catch (Throwable ignored) {}
            }
            sensorActive = false;
        }

        private void postFrame() {
            if (framePosted) return;
            framePosted = true;
            Choreographer.getInstance().postFrameCallback(frameCb);
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            super.onLayout(changed, left, top, right, bottom);
            if (engine.isRunning()) return;
            int w = right - left;
            int h = bottom - top;
            if (w <= 0 || h <= 0) return;

            int padX = p.dp(16);
            int padY = p.dp(12);
            int cols = 4;
            int rows = 3;
            int cellW = Math.max(1, (w - padX * 2) / cols);
            int cellH = Math.max(1, (h - padY * 2) / rows);
            int iconSz = Math.min(p.dp(36), Math.min(cellW - p.dp(10), cellH - p.dp(8)));

            // Child 0 = 2x1 widget at (row 0, col 0..1)
            View wv = iconsLayer.getChildAt(0);
            int ww = cellW * 2 - p.dp(10);
            int wh = iconSz;
            int wl = padX + p.dp(5);
            int wt = padY + (cellH - wh) / 2;
            wv.measure(MeasureSpec.makeMeasureSpec(ww, MeasureSpec.EXACTLY),
                       MeasureSpec.makeMeasureSpec(wh, MeasureSpec.EXACTLY));
            wv.layout(wl, wt, wl + ww, wt + wh);

            // Remaining 10 slots starting from slot index 2 (row 0 col 2 .. row 2 col 3)
            for (int i = 1; i < iconsLayer.getChildCount(); i++) {
                int slot = i + 1;
                int r = slot / cols;
                int c = slot % cols;
                View ic = iconsLayer.getChildAt(i);
                int il = padX + c * cellW + (cellW - iconSz) / 2;
                int it = padY + r * cellH + (cellH - iconSz) / 2;
                ic.measure(MeasureSpec.makeMeasureSpec(iconSz, MeasureSpec.EXACTLY),
                           MeasureSpec.makeMeasureSpec(iconSz, MeasureSpec.EXACTLY));
                ic.layout(il, it, il + iconSz, it + iconSz);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (engine.isFalling()) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                engine.handleLocalTouch(event, event.getX(), event.getY(), cfg);
                return true;
            }
            return super.onTouchEvent(event);
        }
    }
}
