package com.originhooks.app.xposed.handlers;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

/**
 * Native OriginHooks Miuix/Monet full-screen settings page for iPhone Cylinder / Barrel
 * Home Screen Page Transitions, complete with an interactive swipeable 2-page mini preview.
 */
public final class LauncherCylinderDialog {
    private static final int[] PAGE1_COLORS = {
        0xFF3B82F6, 0xFF10B981, 0xFFF59E0B, 0xFFEC4899,
        0xFF8B5CF6, 0xFF06B6D4, 0xFFEF4444, 0xFF22C55E,
        0xFF6366F1, 0xFFF97316, 0xFF14B8A6, 0xFFA855F7
    };
    private static final String[] PAGE1_LABELS = {
        "G", "M", "Z", "F",
        "T", "Y", "S", "C",
        "P", "L", "W", "A"
    };
    private static final int[] PAGE2_COLORS = {
        0xFF0EA5E9, 0xFFE11D48, 0xFF84CC16, 0xFFD946EF,
        0xFF2563EB, 0xFF059669, 0xFFEA580C, 0xFF7C3AED,
        0xFF0284C7, 0xFFDC2626, 0xFF16A34A, 0xFF9333EA
    };
    private static final String[] PAGE2_LABELS = {
        "B", "N", "K", "V",
        "D", "R", "H", "Q",
        "X", "U", "O", "I"
    };

    private LauncherCylinderDialog() {}

    public static void show(Context rawContext) {
        show(rawContext, null);
    }

    public static void show(Context rawContext, final Runnable onDismiss) {
        final Context ctx = MiuixUiHelper.unwrapActivity(rawContext);
        if (ctx == null) return;

        final boolean isVi = MiuixUiHelper.resolveVietnamese(ctx);
        LauncherCylinderConfig.Snapshot init = LauncherCylinderConfig.readFromApp(ctx);
        final String[] stateStyle = { init.style };
        final int[] stateIntensity = { init.intensity };
        final boolean[] stateFade = { init.fade };
        final boolean[] stateSpin = { init.spinIcons };

        final MiuixUiHelper.PageScaffold page = MiuixUiHelper.createFullScreenPage(
            ctx,
            isVi ? "Vuốt trang iPhone (Cylinder)" : "iPhone Cylinder Swipe FX",
            LauncherCylinderConfig.styleLabel(init.style, isVi) + " • " + init.intensity + "%"
        );
        final MiuixUiHelper.Palette p = page.p;
        final LinearLayout body = page.body;
        final ArrayList<TextView> styleButtons = new ArrayList<>();

        // ---- Section 1: Interactive 2-Page Mini Home Screen Preview ----
        MiuixUiHelper.addSectionTitle(
            ctx, body, p,
            isVi ? "Xem thử trực tiếp (Vuốt trái / phải khung bên dưới)" : "Live Preview (Swipe Left / Right Below)"
        );
        LinearLayout previewCard = MiuixUiHelper.addCard(ctx, body, p);
        previewCard.setPadding(p.dp(10), p.dp(8), p.dp(10), p.dp(10));

        LinearLayout prevTop = new LinearLayout(ctx);
        prevTop.setOrientation(LinearLayout.HORIZONTAL);
        prevTop.setGravity(Gravity.CENTER_VERTICAL);
        prevTop.setPadding(p.dp(4), 0, p.dp(4), p.dp(8));

        TextView tvHint = new TextView(ctx);
        tvHint.setText(isVi ? "Kéo tay qua lại hoặc nhấn Chạy thử" : "Drag left/right or tap Demo");
        tvHint.setTextSize(12.5f);
        tvHint.setTextColor(p.onSurfaceSummary);
        tvHint.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        prevTop.addView(tvHint);

        TextView btnReplay = new TextView(ctx);
        btnReplay.setText(isVi ? "Chạy thử" : "Demo");
        btnReplay.setTextSize(12.5f);
        btnReplay.setTypeface(Typeface.DEFAULT_BOLD);
        btnReplay.setTextColor(p.onPrimaryContainer);
        btnReplay.setBackground(MiuixUiHelper.roundRect(p.primaryContainer, p.dp(12)));
        btnReplay.setPadding(p.dp(12), p.dp(6), p.dp(12), p.dp(6));
        prevTop.addView(btnReplay);
        previewCard.addView(prevTop);

        final CylinderPreviewStage stage = new CylinderPreviewStage(ctx, p);
        stage.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, p.dp(196)
        ));
        previewCard.addView(stage);

        final Runnable syncAndRefresh = new Runnable() {
            @Override
            public void run() {
                LauncherCylinderConfig.Snapshot snap = new LauncherCylinderConfig.Snapshot(
                    stateStyle[0], stateIntensity[0], stateFade[0], stateSpin[0]
                );
                LauncherCylinderConfig.writeFromApp(ctx, snap);
                stage.setConfig(snap);
                page.subtitleView.setText(
                    LauncherCylinderConfig.styleLabel(snap.style, isVi) + " • " + snap.intensity + "%"
                );
                for (int i = 0; i < styleButtons.size(); i++) {
                    MiuixUiHelper.styleChip(
                        styleButtons.get(i), p,
                        LauncherCylinderConfig.ALL_STYLE_IDS[i].equals(snap.style)
                    );
                }
            }
        };

        btnReplay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stage.playDemoSwipe();
            }
        });

        // ---- Section 2: 14 Curated Distinct Styles ----
        MiuixUiHelper.addSectionTitle(
            ctx, body, p,
            isVi ? "Kiểu hiệu ứng vuốt trang (14 kiểu)" : "Transition Style (14 Styles)"
        );
        LinearLayout cardStyles = MiuixUiHelper.addCard(ctx, body, p);
        cardStyles.setPadding(p.dp(12), p.dp(12), p.dp(12), p.dp(12));
        for (int i = 0; i < LauncherCylinderConfig.ALL_STYLE_IDS.length; i += 2) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            if (i + 2 < LauncherCylinderConfig.ALL_STYLE_IDS.length) rlp.bottomMargin = p.dp(8);
            row.setLayoutParams(rlp);

            for (int col = 0; col < 2; col++) {
                final int idx = i + col;
                if (idx >= LauncherCylinderConfig.ALL_STYLE_IDS.length) break;
                TextView chip = new TextView(ctx);
                chip.setText((idx + 1) + ". " + (isVi
                    ? LauncherCylinderConfig.STYLE_NAMES_VI[idx]
                    : LauncherCylinderConfig.STYLE_NAMES_EN[idx]));
                chip.setTextSize(12.8f);
                chip.setSingleLine(true);
                chip.setGravity(Gravity.CENTER_VERTICAL);
                chip.setPadding(p.dp(11), p.dp(10), p.dp(10), p.dp(10));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                );
                if (col == 0) clp.rightMargin = p.dp(8);
                chip.setLayoutParams(clp);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        stateStyle[0] = LauncherCylinderConfig.ALL_STYLE_IDS[idx];
                        syncAndRefresh.run();
                        stage.playDemoSwipe();
                    }
                });
                styleButtons.add(chip);
                row.addView(chip);
            }
            cardStyles.addView(row);
        }

        // ---- Section 3: Fine Tuning ----
        MiuixUiHelper.addSectionTitle(ctx, body, p, isVi ? "Tinh chỉnh hiệu ứng" : "Effect Tuning");
        LinearLayout cardTune = MiuixUiHelper.addCard(ctx, body, p);

        final TextView tvInt = new TextView(ctx);
        final MiuixUiHelper.MiuixSlider slInt = MiuixUiHelper.addSliderRow(
            ctx, cardTune, p,
            isVi ? "Độ mạnh chuyển động" : "Motion Intensity",
            tvInt, 40, 150, 5, stateIntensity[0], "%", false,
            new MiuixUiHelper.OnSliderListener() {
                @Override
                public void onChanged(int value, boolean finished) {
                    stateIntensity[0] = value;
                    syncAndRefresh.run();
                    if (finished) stage.playDemoSwipe();
                }
            }
        );

        final MiuixUiHelper.MiuixSwitch swFade = MiuixUiHelper.addSwitchRow(
            ctx, cardTune, p,
            isVi ? "Mờ dần khi chuyển trang (Fade)" : "Smooth Edge Fade",
            isVi ? "Trang cũ mờ dần và trang mới hiện rõ dần khi vuốt"
                 : "Fade icons smoothly while transitioning between pages",
            stateFade[0], true,
            new MiuixUiHelper.OnToggleListener() {
                @Override
                public void onToggled(boolean checked) {
                    stateFade[0] = checked;
                    syncAndRefresh.run();
                    stage.playDemoSwipe();
                }
            }
        );

        final MiuixUiHelper.MiuixSwitch swSpin = MiuixUiHelper.addSwitchRow(
            ctx, cardTune, p,
            isVi ? "Xoay thêm từng biểu tượng (Icon Spin)" : "Extra Icon Spin",
            isVi ? "Từng icon tự xoay theo lực vuốt trong các kiểu Vòng xoáy, Tung bay, Bánh xe, Rắn lượn"
                 : "Spin individual icons during Vortex, Scatter, Wheel & Snake swipes",
            stateSpin[0], true,
            new MiuixUiHelper.OnToggleListener() {
                @Override
                public void onToggled(boolean checked) {
                    stateSpin[0] = checked;
                    syncAndRefresh.run();
                    stage.playDemoSwipe();
                }
            }
        );

        MiuixUiHelper.addDivider(ctx, cardTune, p);
        LinearLayout resetWrap = new LinearLayout(ctx);
        resetWrap.setPadding(0, p.dp(10), 0, p.dp(10));
        TextView btnReset = MiuixUiHelper.createTonalButton(
            ctx, p,
            isVi ? "Khôi phục mặc định" : "Reset Defaults",
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    LauncherCylinderConfig.Snapshot def = LauncherCylinderConfig.Snapshot.defaults();
                    stateStyle[0] = def.style;
                    stateIntensity[0] = def.intensity;
                    stateFade[0] = def.fade;
                    stateSpin[0] = def.spinIcons;
                    slInt.setValue(def.intensity);
                    tvInt.setText(def.intensity + "%");
                    swFade.setChecked(def.fade);
                    swSpin.setChecked(def.spinIcons);
                    syncAndRefresh.run();
                    stage.playDemoSwipe();
                }
            }
        );
        btnReset.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        resetWrap.addView(btnReset);
        cardTune.addView(resetWrap);

        // ---- Section 4: LSPosed Tip ----
        MiuixUiHelper.addSectionTitle(ctx, body, p, isVi ? "Hướng dẫn kích hoạt" : "Activation Guide");
        LinearLayout cardTip = MiuixUiHelper.addCard(ctx, body, p);
        TextView tvTip = new TextView(ctx);
        tvTip.setText(isVi
            ? "1. Bật công tắc «Vuốt trang màn hình chính kiểu iPhone» ở màn hình chính OriginHooks.\n"
              + "2. Trong LSPosed tích chọn «Trình khởi chạy (com.bbk.launcher2)».\n"
              + "3. Nhấn nút Buộc dừng Launcher bên dưới 1 lần sau khi bật lần đầu. Từ lần sau đổi kiểu hiệu ứng sẽ áp dụng NGAY LẬP TỨC không cần buộc dừng lại!"
            : "1. Enable the feature toggle on OriginHooks main screen.\n"
              + "2. Tick Launcher (com.bbk.launcher2) in LSPosed scope.\n"
              + "3. Tap Force Stop Launcher below once after first install. Style changes sync live immediately!");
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
        stage.postDelayed(new Runnable() {
            @Override
            public void run() {
                stage.playDemoSwipe();
            }
        }, 180L);
    }

    /**
     * Interactive 2-page mini Home Screen preview using the EXACT same LauncherCylinderEngine
     * that runs inside com.bbk.launcher2 Workspace.
     */
    private static final class CylinderPreviewStage extends FrameLayout {
        private final MiuixUiHelper.Palette p;
        private final FrameLayout pageA;
        private final FrameLayout pageB;
        private final Random rng = new Random();
        private LauncherCylinderConfig.Snapshot cfg = LauncherCylinderConfig.Snapshot.defaults();

        // scrollOffset in [0f .. 1f]: 0 = pageA centered, 1 = pageB centered
        private float scrollOffset = 0f;
        private float downX;
        private float startOffset;
        private int resolvedRandomIdx = 0;
        private ValueAnimator anim;

        CylinderPreviewStage(Context ctx, MiuixUiHelper.Palette p) {
            super(ctx);
            this.p = p;
            setClipChildren(true);
            setClipToPadding(true);

            GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                p.dark
                    ? new int[] { 0xFF141824, 0xFF1F2740, 0xFF171E30 }
                    : new int[] { 0xFFDCE7FF, 0xFFEFE6FF, 0xFFD9EEFF }
            );
            bg.setCornerRadius(p.dp(16));
            setBackground(bg);

            pageA = buildIconGridPage(ctx, p, PAGE1_COLORS, PAGE1_LABELS);
            pageB = buildIconGridPage(ctx, p, PAGE2_COLORS, PAGE2_LABELS);
            addView(pageA, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            ));
            addView(pageB, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            ));
        }

        void setConfig(LauncherCylinderConfig.Snapshot snap) {
            this.cfg = snap != null ? snap : LauncherCylinderConfig.Snapshot.defaults();
            if (LauncherCylinderConfig.STYLE_RANDOM.equals(this.cfg.style)) {
                resolvedRandomIdx = rng.nextInt(LauncherCylinderConfig.CONCRETE_COUNT);
            }
            applyOffset(scrollOffset);
        }

        void playDemoSwipe() {
            if (anim != null) {
                anim.cancel();
            }
            if (LauncherCylinderConfig.STYLE_RANDOM.equals(cfg.style)) {
                resolvedRandomIdx = (resolvedRandomIdx + 1) % LauncherCylinderConfig.CONCRETE_COUNT;
            }
            final float from = scrollOffset < 0.5f ? 0f : 1f;
            final float to = scrollOffset < 0.5f ? 1f : 0f;
            anim = ValueAnimator.ofFloat(from, to);
            anim.setDuration(780L);
            anim.setInterpolator(new DecelerateInterpolator(1.35f));
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    applyOffset((Float) animation.getAnimatedValue());
                }
            });
            anim.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    applyOffset(to);
                }
            });
            anim.start();
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            super.onLayout(changed, left, top, right, bottom);
            layoutIconsInPage(pageA, right - left, bottom - top);
            layoutIconsInPage(pageB, right - left, bottom - top);
            applyOffset(scrollOffset);
        }

        private void layoutIconsInPage(FrameLayout page, int w, int h) {
            if (w <= 0 || h <= 0) return;
            int cols = 4;
            int rows = 3;
            int padX = p.dp(18);
            int padY = p.dp(14);
            int availW = Math.max(1, w - padX * 2);
            int availH = Math.max(1, h - padY * 2);
            int cellW = availW / cols;
            int cellH = availH / rows;
            int iconSz = Math.min(p.dp(38), Math.min(cellW - p.dp(10), cellH - p.dp(8)));
            for (int i = 0; i < page.getChildCount(); i++) {
                View icon = page.getChildAt(i);
                int r = i / cols;
                int c = i % cols;
                int l = padX + c * cellW + (cellW - iconSz) / 2;
                int t = padY + r * cellH + (cellH - iconSz) / 2;
                icon.measure(
                    MeasureSpec.makeMeasureSpec(iconSz, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(iconSz, MeasureSpec.EXACTLY)
                );
                icon.layout(l, t, l + iconSz, t + iconSz);
            }
        }

        private void applyOffset(float offset) {
            scrollOffset = Math.max(0f, Math.min(1f, offset));
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            int styleIdx = LauncherCylinderConfig.STYLE_RANDOM.equals(cfg.style)
                ? resolvedRandomIdx
                : LauncherCylinderConfig.styleIndex(cfg.style);

            // Simulate native Workspace horizontal slide (pageA at -offset*w, pageB at (1-offset)*w)
            // then layer LauncherCylinderEngine transforms on top!
            float pA = scrollOffset;       // 0 -> +1 (leaving left)
            float pB = scrollOffset - 1f;  // -1 -> 0 (entering from right)

            if (pA <= 0.002f) {
                pageA.setVisibility(View.VISIBLE);
                pageB.setVisibility(View.INVISIBLE);
                LauncherCylinderEngine.resetPage(pageA, pageA);
                LauncherCylinderEngine.resetPage(pageB, pageB);
                return;
            }
            if (pA >= 0.998f) {
                pageA.setVisibility(View.INVISIBLE);
                pageB.setVisibility(View.VISIBLE);
                LauncherCylinderEngine.resetPage(pageA, pageA);
                LauncherCylinderEngine.resetPage(pageB, pageB);
                return;
            }

            pageA.setVisibility(View.VISIBLE);
            pageB.setVisibility(View.VISIBLE);

            LauncherCylinderEngine.applyPageTransform(pageA, pageA, pA, w, h, p.d, cfg, styleIdx);
            pageA.setTranslationX(pageA.getTranslationX() - pA * w);

            LauncherCylinderEngine.applyPageTransform(pageB, pageB, pB, w, h, p.d, cfg, styleIdx);
            pageB.setTranslationX(pageB.getTranslationX() - pB * w);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                if (anim != null) anim.cancel();
                downX = event.getX();
                startOffset = scrollOffset;
                if (LauncherCylinderConfig.STYLE_RANDOM.equals(cfg.style)) {
                    resolvedRandomIdx = rng.nextInt(LauncherCylinderConfig.CONCRETE_COUNT);
                }
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                float dx = downX - event.getX();
                float w = Math.max(1f, getWidth());
                applyOffset(startOffset + dx / w);
                return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                final float target = scrollOffset >= 0.5f ? 1f : 0f;
                if (anim != null) anim.cancel();
                anim = ValueAnimator.ofFloat(scrollOffset, target);
                anim.setDuration(260L);
                anim.setInterpolator(new DecelerateInterpolator(1.5f));
                anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator animation) {
                        applyOffset((Float) animation.getAnimatedValue());
                    }
                });
                anim.start();
                return true;
            }
            return super.onTouchEvent(event);
        }

        private static FrameLayout buildIconGridPage(Context ctx, MiuixUiHelper.Palette p,
                                                     int[] colors, String[] labels) {
            FrameLayout page = new FrameLayout(ctx);
            page.setClipChildren(false);
            page.setClipToPadding(false);
            for (int i = 0; i < colors.length; i++) {
                TextView icon = new TextView(ctx);
                icon.setText(labels[i]);
                icon.setTextColor(Color.WHITE);
                icon.setTextSize(14f);
                icon.setTypeface(Typeface.DEFAULT_BOLD);
                icon.setGravity(Gravity.CENTER);
                icon.setBackground(MiuixUiHelper.roundRect(colors[i], p.dp(11)));
                page.addView(icon);
            }
            return page;
        }
    }
}
