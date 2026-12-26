package it.minimal.tvlauncher.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.FrameLayout;

/**
 * Dual-layer GPU opacity-only ambient light cross-fade + matte vignette overlay.
 * Mirrors Obsidian TV _crossFadeAmbient():
 *   radial-gradient(62% 58% at 24% 26%, rgba(r,g,b,0.18) 0%, rgba(r,g,b,0.04) 46%, transparent 78%)
 */
public final class AmbientBackdropView extends FrameLayout {
    private final View layerA;
    private final View layerB;
    private boolean useA = true;
    private int currentColor = Integer.MIN_VALUE;
    private boolean glowEnabled = false;

    public AmbientBackdropView(Context c) {
        super(c);
        setBackgroundColor(TvTokens.BG_CANVAS);

        layerA = new View(c);
        layerB = new View(c);
        layerA.setAlpha(0f);
        layerB.setAlpha(0f);
        addView(layerA, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(layerB, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        // Matte vignette anchoring edges & bottom cleanly (from styles.css .ambient-vignette)
        View vignetteTop = new View(c);
        GradientDrawable vt = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x400B0D10, 0x000B0D10, 0xA60B0D10});
        vignetteTop.setBackground(vt);
        addView(vignetteTop, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        View vignetteRadial = new View(c);
        GradientDrawable vr = new GradientDrawable();
        vr.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        vr.setGradientCenter(0.5f, 0.1f);
        vr.setGradientRadius(1450f);
        vr.setColors(new int[]{0x000B0D10, 0x000B0D10, 0xB80B0D10});
        vignetteRadial.setBackground(vr);
        addView(vignetteRadial, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    public void setGlowEnabled(boolean enabled) {
        if (this.glowEnabled == enabled) return;
        this.glowEnabled = enabled;
        if (!enabled) {
            layerA.animate().cancel();
            layerB.animate().cancel();
            layerA.animate().alpha(0f).setDuration(260L).setInterpolator(TvTokens.EASE_AMBIENT).start();
            layerB.animate().alpha(0f).setDuration(260L).setInterpolator(TvTokens.EASE_AMBIENT).start();
        } else if (currentColor != Integer.MIN_VALUE) {
            int c = currentColor;
            currentColor = Integer.MIN_VALUE;
            setAccentColor(c);
        }
    }

    public void setAccentColor(int accentColor) {
        if (accentColor == currentColor) return;
        currentColor = accentColor;

        if (!glowEnabled) {
            layerA.animate().cancel();
            layerB.animate().cancel();
            layerA.setAlpha(0f);
            layerB.setAlpha(0f);
            return;
        }

        int w = getWidth() > 0 ? getWidth() : 1920;
        int r = accentColor == 0 ? 140 : Color.red(accentColor);
        int g = accentColor == 0 ? 154 : Color.green(accentColor);
        int b = accentColor == 0 ? 174 : Color.blue(accentColor);

        int peak = Color.argb(Math.round(255f * TvTokens.AMBIENT_OPACITY), r, g, b);
        int mid = Color.argb(Math.round(255f * 0.045f), r, g, b);
        int edge = Color.argb(0, 11, 13, 16);

        GradientDrawable gd = new GradientDrawable();
        gd.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        gd.setGradientCenter(0.24f, 0.26f);
        gd.setGradientRadius(w * 0.68f);
        gd.setColors(new int[]{peak, mid, edge});

        View incoming = useA ? layerB : layerA;
        View outgoing = useA ? layerA : layerB;
        incoming.setBackground(gd);
        incoming.animate().cancel();
        outgoing.animate().cancel();
        incoming.animate().alpha(1f)
                .setDuration(TvTokens.DURATION_BACKDROP)
                .setInterpolator(TvTokens.EASE_AMBIENT)
                .start();
        outgoing.animate().alpha(0f)
                .setDuration(TvTokens.DURATION_BACKDROP)
                .setInterpolator(TvTokens.EASE_AMBIENT)
                .start();
        useA = !useA;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w != oldw && currentColor != Integer.MIN_VALUE) {
            int c = currentColor;
            currentColor = Integer.MIN_VALUE;
            setAccentColor(c);
        }
    }
}
