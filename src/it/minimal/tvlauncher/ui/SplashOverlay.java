package it.minimal.tvlauncher.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Animated Onyx Launcher Splash Screen — faithful native port of OnyxSplashScreen (SplashScreen.kt).
 * Uses pure Matte Onyx ground (#0B0D10), hardware-cached O × Canvas primitives,
 * Choreographer settle frames so cold-start stalls never clip the animation,
 * EaseOutExpo / EaseSnap curves, GPU-only scaleX readiness hairline, and TV overscan safe area.
 */
public final class SplashOverlay extends FrameLayout {
    public enum BootMode {
        COLD_BOOT,
        WARM_RESUME
    }

    private static final int COLOR_GROUND = 0xFF0B0D10;
    private static final int COLOR_ICE_TITANIUM = 0xFFE4ECF5;
    private static final int COLOR_SILVER = 0xFFA8B6C8;
    private static final int COLOR_TRACK = 0xFF222936;

    private static final PathInterpolator EASE_OUT_EXPO =
            new PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f);
    private static final PathInterpolator EASE_SNAP =
            new PathInterpolator(0.16f, 1.0f, 0.30f, 1.0f);

    private static final float O_INITIAL_SHIFT_FRACTION = 27f / 128f;
    private static final float X_INITIAL_SHIFT_FRACTION = -0.06f;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final BootMode bootMode;
    private final boolean reducedMotion;

    private final FrameLayout markBox;
    private final CircleMarkView oMark;
    private final CrossMarkView xMark;
    private final LinearLayout wordmarkGroup;
    private final View barFill;

    private boolean started;
    private boolean finished;

    public SplashOverlay(Context c) {
        this(c, BootMode.COLD_BOOT);
    }

    public SplashOverlay(Context c, BootMode mode) {
        super(c);
        this.bootMode = mode != null ? mode : BootMode.COLD_BOOT;
        this.reducedMotion = isReducedMotionEnabled(c);

        setBackgroundColor(COLOR_GROUND);
        setClickable(true);
        setFocusable(false);
        setClipChildren(false);
        setClipToPadding(false);

        // Fire OS / Android TV 5% H / 4% V overscan safe area
        int screenW = c.getResources().getDisplayMetrics().widthPixels;
        int screenH = c.getResources().getDisplayMetrics().heightPixels;
        int safeH = Math.round(screenW * 0.05f);
        int safeV = Math.round(screenH * 0.04f);
        setPadding(safeH, safeV, safeH, safeV);

        LinearLayout centerStack = new LinearLayout(c);
        centerStack.setOrientation(LinearLayout.VERTICAL);
        centerStack.setGravity(Gravity.CENTER_HORIZONTAL);
        centerStack.setClipChildren(false);
        centerStack.setClipToPadding(false);

        // Geometric O × mark container (128:80 aspect ratio)
        int markWidth = TvTokens.dp(c, bootMode == BootMode.WARM_RESUME ? 112 : 176);
        int markHeight = Math.round(markWidth * 80f / 128f);

        markBox = new FrameLayout(c);
        markBox.setClipChildren(false);
        markBox.setClipToPadding(false);

        oMark = new CircleMarkView(c);
        oMark.setLayerType(LAYER_TYPE_HARDWARE, null);
        oMark.setAlpha(0f);
        oMark.setScaleX(reducedMotion || bootMode == BootMode.WARM_RESUME ? 1f : 0.92f);
        oMark.setScaleY(reducedMotion || bootMode == BootMode.WARM_RESUME ? 1f : 0.92f);
        markBox.addView(oMark, new LayoutParams(markWidth, markHeight));

        xMark = new CrossMarkView(c);
        xMark.setLayerType(LAYER_TYPE_HARDWARE, null);
        xMark.setAlpha(0f);
        xMark.setScaleX(reducedMotion || bootMode == BootMode.WARM_RESUME ? 1f : 0.82f);
        xMark.setScaleY(reducedMotion || bootMode == BootMode.WARM_RESUME ? 1f : 0.82f);
        markBox.addView(xMark, new LayoutParams(markWidth, markHeight));

        if (!reducedMotion && bootMode == BootMode.COLD_BOOT) {
            oMark.setTranslationX(markWidth * O_INITIAL_SHIFT_FRACTION);
            xMark.setTranslationX(markWidth * X_INITIAL_SHIFT_FRACTION);
        }
        oMark.setPivotX(markWidth * (37f / 128f));
        oMark.setPivotY(markHeight * 0.5f);
        xMark.setPivotX(markWidth * (100f / 128f));
        xMark.setPivotY(markHeight * 0.5f);

        centerStack.addView(markBox, new LinearLayout.LayoutParams(markWidth, markHeight));

        // Wordmark (Cold Boot only): ONYX / LAUNCHER
        if (bootMode == BootMode.COLD_BOOT) {
            wordmarkGroup = new LinearLayout(c);
            wordmarkGroup.setLayerType(LAYER_TYPE_HARDWARE, null);
            wordmarkGroup.setOrientation(LinearLayout.VERTICAL);
            wordmarkGroup.setGravity(Gravity.CENTER_HORIZONTAL);
            wordmarkGroup.setAlpha(0f);
            wordmarkGroup.setTranslationY(reducedMotion ? 0f : TvTokens.dpf(c, 12));

            TextView title = new TextView(c);
            title.setText("ONYX");
            title.setTextColor(COLOR_ICE_TITANIUM);
            title.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            title.setTextSize(34f);
            title.setLetterSpacing(8f / 34f);
            title.setIncludeFontPadding(false);
            wordmarkGroup.addView(title, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            TextView subtitle = new TextView(c);
            subtitle.setText("LAUNCHER");
            subtitle.setTextColor(COLOR_SILVER);
            subtitle.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            subtitle.setTextSize(12f);
            subtitle.setLetterSpacing(6f / 12f);
            subtitle.setIncludeFontPadding(false);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = TvTokens.dp(c, 4);
            wordmarkGroup.addView(subtitle, slp);

            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            wlp.topMargin = TvTokens.dp(c, 22);
            centerStack.addView(wordmarkGroup, wlp);
        } else {
            wordmarkGroup = null;
        }

        // GPU-only scaleX readiness hairline (192dp × 2dp)
        int barW = TvTokens.dp(c, 192);
        int barH = TvTokens.dp(c, 2);

        FrameLayout barTrack = new FrameLayout(c);
        barTrack.setBackgroundColor(COLOR_TRACK);

        barFill = new View(c);
        barFill.setLayerType(LAYER_TYPE_HARDWARE, null);
        barFill.setBackgroundColor(COLOR_ICE_TITANIUM);
        barFill.setPivotX(0f);
        barFill.setPivotY(barH * 0.5f);
        barFill.setScaleX(0f);
        barTrack.addView(barFill, new LayoutParams(LayoutParams.MATCH_PARENT, barH));

        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(barW, barH);
        blp.topMargin = TvTokens.dp(c, 24);
        centerStack.addView(barTrack, blp);

        LayoutParams clp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.CENTER;
        addView(centerStack, clp);
    }

    public void play(final Runnable onDone) {
        if (started) return;
        started = true;
        // Wait for 2 real vsync frames so cold-start layout/PackageManager stalls finish BEFORE t=0
        waitFrames(2, new Runnable() {
            @Override public void run() {
                if (finished) return;
                if (bootMode == BootMode.WARM_RESUME) {
                    runWarmResume(onDone);
                } else {
                    runColdBoot(onDone);
                }
            }
        });
    }

    private void waitFrames(final int remaining, final Runnable after) {
        if (remaining <= 0) {
            after.run();
            return;
        }
        Choreographer.getInstance().postFrameCallback(new Choreographer.FrameCallback() {
            @Override public void doFrame(long frameTimeNanos) {
                waitFrames(remaining - 1, after);
            }
        });
    }

    private void runWarmResume(final Runnable onDone) {
        final long barDur = reducedMotion ? 140L : 280L;

        oMark.animate().alpha(1f).setDuration(160L).setInterpolator(EASE_OUT_EXPO).start();
        xMark.animate().alpha(1f).setDuration(160L).setInterpolator(EASE_OUT_EXPO).start();
        barFill.animate().scaleX(1f).setDuration(barDur).setInterpolator(EASE_OUT_EXPO).start();

        handler.postDelayed(new Runnable() {
            @Override public void run() {
                fadeOutAndFinish(220L, onDone);
            }
        }, Math.max(160L, barDur) + 40L);
    }

    private void runColdBoot(final Runnable onDone) {
        // Unified timeline scheduled on RenderThread from a clean settled frame (zero drift)
        final long tSettle = 80L;

        // Phase 1: Solo O fades in at screen center (+27/128 shift)
        final long oAlphaDur = reducedMotion ? 160L : 320L;
        final long oScaleDur = 360L;
        final long phase1Total = reducedMotion ? oAlphaDur : Math.max(oAlphaDur, oScaleDur);

        oMark.animate()
                .alpha(1f)
                .setStartDelay(tSettle)
                .setDuration(oAlphaDur)
                .setInterpolator(EASE_OUT_EXPO)
                .start();
        if (!reducedMotion) {
            oMark.animate()
                    .scaleX(1f).scaleY(1f)
                    .setStartDelay(tSettle)
                    .setDuration(oScaleDur)
                    .setInterpolator(EASE_OUT_EXPO)
                    .start();
        }

        // Phase 2: O slides left, × snaps into optical seat
        final long tPhase2 = tSettle + phase1Total + 60L;
        final long xDelay = reducedMotion ? 0L : 95L;
        final long xAlphaDur = reducedMotion ? 160L : 150L;
        final long phase2Total = reducedMotion ? 160L : Math.max(320L, xDelay + 190L);

        if (!reducedMotion) {
            oMark.animate()
                    .translationX(0f)
                    .setStartDelay(tPhase2)
                    .setDuration(320L)
                    .setInterpolator(EASE_OUT_EXPO)
                    .start();
        }
        xMark.animate()
                .alpha(1f)
                .setStartDelay(tPhase2 + xDelay)
                .setDuration(xAlphaDur)
                .setInterpolator(EASE_SNAP)
                .start();
        if (!reducedMotion) {
            xMark.animate()
                    .scaleX(1f).scaleY(1f).translationX(0f)
                    .setStartDelay(tPhase2 + xDelay)
                    .setDuration(190L)
                    .setInterpolator(EASE_SNAP)
                    .start();
        }

        // Phase 3: ONYX LAUNCHER rise + GPU-only scaleX readiness hairline
        final long tPhase3 = tPhase2 + phase2Total;
        final long wordAlphaDur = reducedMotion ? 160L : 360L;
        final long wordMoveDur = 380L;
        final long barDelay = 140L;
        final long barDur = reducedMotion ? 180L : 780L;
        final long phase3Total = Math.max(
                reducedMotion ? wordAlphaDur : wordMoveDur,
                barDelay + barDur);

        if (wordmarkGroup != null) {
            wordmarkGroup.animate()
                    .alpha(1f)
                    .setStartDelay(tPhase3)
                    .setDuration(wordAlphaDur)
                    .setInterpolator(EASE_OUT_EXPO)
                    .start();
            if (!reducedMotion) {
                wordmarkGroup.animate()
                        .translationY(0f)
                        .setStartDelay(tPhase3)
                        .setDuration(wordMoveDur)
                        .setInterpolator(EASE_OUT_EXPO)
                        .start();
            }
        }
        barFill.animate()
                .scaleX(1f)
                .setStartDelay(tPhase3 + barDelay)
                .setDuration(barDur)
                .setInterpolator(EASE_OUT_EXPO)
                .start();

        // Phase 4: Hold 160ms then fade out cleanly
        final long tFade = tPhase3 + phase3Total + 160L;
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                fadeOutAndFinish(reducedMotion ? 160L : 380L, onDone);
            }
        }, tFade);
    }

    private void fadeOutAndFinish(long durationMs, final Runnable onDone) {
        if (finished) return;
        finished = true;
        animate().alpha(0f).setDuration(durationMs).setInterpolator(EASE_OUT_EXPO)
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        releaseHardwareLayers();
                        setVisibility(GONE);
                        if (onDone != null) onDone.run();
                    }
                }).start();
    }

    private void releaseHardwareLayers() {
        oMark.setLayerType(LAYER_TYPE_NONE, null);
        xMark.setLayerType(LAYER_TYPE_NONE, null);
        if (wordmarkGroup != null) wordmarkGroup.setLayerType(LAYER_TYPE_NONE, null);
        barFill.setLayerType(LAYER_TYPE_NONE, null);
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null);
        releaseHardwareLayers();
        super.onDetachedFromWindow();
    }

    private static boolean isReducedMotionEnabled(Context c) {
        try {
            float scale = Settings.Global.getFloat(
                    c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
            return scale == 0f;
        } catch (Exception e) {
            return false;
        }
    }

    /** Crisp anti-aliased O circle primitive matching SplashScreen.kt (128x80 unit space). */
    private static final class CircleMarkView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        CircleMarkView(Context c) {
            super(c);
            paint.setColor(COLOR_ICE_TITANIUM);
            paint.setStyle(Paint.Style.STROKE);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float u = getWidth() / 128f;
            if (u <= 0f) return;
            paint.setStrokeWidth(9f * u);
            canvas.drawCircle(37f * u, 40f * u, 23.5f * u, paint);
        }
    }

    /** Crisp anti-aliased × cross primitive matching SplashScreen.kt (128x80 unit space). */
    private static final class CrossMarkView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        CrossMarkView(Context c) {
            super(c);
            paint.setColor(COLOR_ICE_TITANIUM);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.BUTT);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float u = getWidth() / 128f;
            if (u <= 0f) return;
            paint.setStrokeWidth(9f * u);
            canvas.drawLine(84f * u, 24f * u, 116f * u, 56f * u, paint);
            canvas.drawLine(116f * u, 24f * u, 84f * u, 56f * u, paint);
        }
    }
}
