package it.minimal.tvlauncher.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import it.minimal.tvlauncher.data.AppEntry;

/**
 * Pixel-faithful Obsidian TV / Silent Luxury Titanium App Card.
 * Uses CustomBannerView (exact radial gradient, top-right accent circle, custom lockup,
 * bottom hairline, tracked footer tagline & accent dot) + double Titanium focus ring
 * + clean title footer below the card + long-press hold progress bar.
 */
public final class AppCardView extends LinearLayout {
    public final AppEntry app;
    private final float cornerRadius;
    private final FrameLayout surface;
    private final CustomBannerView bannerView;
    private final View ringOverlay;
    private final View holdBar;
    private final TextView moveCue;
    private final TextView titleView;
    private final LinearLayout footerView;
    private final boolean colorful;
    private boolean focusedState;
    private boolean movingState;

    public AppCardView(Context c, AppEntry app, int cardWidthPx, int cardHeightPx, boolean showApkBadge) {
        this(c, app, cardWidthPx, cardHeightPx, showApkBadge, false);
    }

    public AppCardView(Context c, AppEntry app, int cardWidthPx, int cardHeightPx, boolean showApkBadge, boolean colorful) {
        super(c);
        this.app = app;
        this.colorful = colorful;
        this.cornerRadius = TvTokens.dpf(c, colorful ? 12 : 14);
        setOrientation(VERTICAL);
        setFocusable(false);
        setFocusableInTouchMode(false);
        setClipChildren(false);
        setClipToPadding(false);

        // 16:9 Card Surface
        surface = new FrameLayout(c);
        surface.setLayoutParams(new LayoutParams(cardWidthPx, cardHeightPx));
        surface.setClipChildren(true);
        surface.setClipToOutline(true);
        surface.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), cornerRadius);
            }
        });
        surface.setElevation(colorful ? TvTokens.dpf(c, 4) : 0f);
        surface.setBackgroundColor(TvTokens.SURFACE_1);

        // Custom minimalist vector banner (flat Titanium default vs colorful gradient)
        bannerView = new CustomBannerView(c, app, colorful);
        surface.addView(bannerView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Optional APK tag for non-Leanback apps (top-right, clean mono pill)
        if (app.banner == null && showApkBadge) {
            TextView tag = new TextView(c);
            tag.setText("APK");
            tag.setTextSize(9.5f);
            tag.setTypeface(TvTokens.FONT_MONO_SEMI);
            tag.setLetterSpacing(0.06f);
            tag.setTextColor(TvTokens.ACCENT);
            GradientDrawable tbg = new GradientDrawable();
            tbg.setColor(0xCC0B0D10);
            tbg.setCornerRadius(TvTokens.dpf(c, 5));
            tbg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_SUBTLE);
            tag.setBackground(tbg);
            tag.setPadding(TvTokens.dp(c, 6), TvTokens.dp(c, 2), TvTokens.dp(c, 6), TvTokens.dp(c, 2));
            FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            tlp.gravity = Gravity.TOP | Gravity.END;
            tlp.topMargin = TvTokens.dp(c, 8);
            tlp.rightMargin = TvTokens.dp(c, 8);
            surface.addView(tag, tlp);
        }

        // Move mode directional cue badge
        moveCue = new TextView(c);
        moveCue.setText("← →");
        moveCue.setTextSize(10f);
        moveCue.setTypeface(TvTokens.FONT_MONO_SEMI);
        moveCue.setTextColor(TvTokens.TEXT_INVERSE);
        GradientDrawable cueBg = new GradientDrawable();
        cueBg.setColor(TvTokens.ACCENT);
        cueBg.setCornerRadius(TvTokens.dpf(c, 999));
        moveCue.setBackground(cueBg);
        moveCue.setPadding(TvTokens.dp(c, 8), TvTokens.dp(c, 2), TvTokens.dp(c, 8), TvTokens.dp(c, 2));
        moveCue.setVisibility(GONE);
        FrameLayout.LayoutParams mlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        mlp.gravity = Gravity.TOP | Gravity.END;
        mlp.topMargin = TvTokens.dp(c, 8);
        mlp.rightMargin = TvTokens.dp(c, 8);
        surface.addView(moveCue, mlp);

        // Long-press progress hairline bar at bottom edge
        holdBar = new View(c);
        holdBar.setBackgroundColor(TvTokens.FOCUS_RING);
        holdBar.setPivotX(0f);
        holdBar.setScaleX(0f);
        holdBar.setAlpha(0f);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, TvTokens.dp(c, 3));
        hlp.gravity = Gravity.BOTTOM;
        surface.addView(holdBar, hlp);

        // Crisp double focus ring overlay (#0B0D10 inner gap + #E8EEF7 Ice Titanium outer ring)
        ringOverlay = new View(c) {
            private final Paint inner = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint outer = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF rf = new RectF();
            {
                inner.setStyle(Paint.Style.STROKE);
                outer.setStyle(Paint.Style.STROKE);
            }
            @Override protected void onDraw(Canvas canvas) {
                float w = getWidth(), h = getHeight();
                if (!focusedState && !movingState) {
                    outer.setColor(TvTokens.BORDER_HAIRLINE);
                    outer.setStrokeWidth(TvTokens.dpf(getContext(), 1f));
                    rf.set(0.5f, 0.5f, w - 0.5f, h - 0.5f);
                    canvas.drawRoundRect(rf, cornerRadius, cornerRadius, outer);
                    return;
                }
                float outerW = TvTokens.dpf(getContext(), movingState ? 3f : 2.6f);
                float innerW = TvTokens.dpf(getContext(), 2f);
                inner.setColor(TvTokens.FOCUS_RING_INNER);
                inner.setStrokeWidth(innerW);
                float iOff = outerW + innerW / 2f - 0.5f;
                rf.set(iOff, iOff, w - iOff, h - iOff);
                canvas.drawRoundRect(rf, Math.max(2f, cornerRadius - iOff), Math.max(2f, cornerRadius - iOff), inner);

                outer.setColor(TvTokens.FOCUS_RING);
                outer.setStrokeWidth(outerW);
                float oOff = outerW / 2f;
                rf.set(oOff, oOff, w - oOff, h - oOff);
                canvas.drawRoundRect(rf, Math.max(2f, cornerRadius - oOff), Math.max(2f, cornerRadius - oOff), outer);
            }
        };
        surface.addView(ringOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        addView(surface);

        // Clean title footer below card surface (shown in Colorful Theme mode like as-is screenshot)
        footerView = new LinearLayout(c);
        footerView.setOrientation(HORIZONTAL);
        footerView.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams flp = new LayoutParams(cardWidthPx, LayoutParams.WRAP_CONTENT);
        flp.topMargin = TvTokens.dp(c, 9);
        footerView.setPadding(TvTokens.dp(c, 2), 0, TvTokens.dp(c, 2), 0);

        titleView = new TextView(c);
        titleView.setText(app.title);
        titleView.setTypeface(TvTokens.FONT_MEDIUM);
        titleView.setTextSize(14f);
        titleView.setLetterSpacing(-0.008f);
        titleView.setTextColor(TvTokens.TEXT_SECONDARY);
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        footerView.addView(titleView, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        footerView.setVisibility(colorful ? VISIBLE : GONE);

        addView(footerView, flp);
    }

    public void setHolding(boolean holding) {
        holdBar.animate().cancel();
        if (holding) {
            holdBar.setScaleX(0f);
            holdBar.setAlpha(1f);
            holdBar.animate().scaleX(1f).setDuration(TvTokens.LONG_PRESS_MS - 40).start();
        } else {
            holdBar.setAlpha(0f);
            holdBar.setScaleX(0f);
        }
    }

    public void setCardState(boolean focused, boolean moving) {
        if (focused == focusedState && moving == movingState) return;
        focusedState = focused;
        movingState = moving;
        Context c = getContext();

        moveCue.setVisibility(moving ? VISIBLE : GONE);
        titleView.setTextColor(focused || moving ? TvTokens.TEXT_PRIMARY : TvTokens.TEXT_SECONDARY);
        bannerView.setCardFocused(focused || moving);
        ringOverlay.invalidate();

        float targetScale = moving ? 1.055f : (focused ? (colorful ? 1.06f : 1.028f) : 1f);
        float targetY = moving ? -TvTokens.dpf(c, 4) : (focused ? (colorful ? -TvTokens.dpf(c, 2) : 0f) : 0f);
        float targetZ = (colorful && (focused || moving)) ? TvTokens.dpf(c, 18) : (colorful ? TvTokens.dpf(c, 4) : 0f);

        animate().cancel();
        animate()
                .scaleX(targetScale)
                .scaleY(targetScale)
                .translationY(targetY)
                .setDuration(focused ? TvTokens.DURATION_FOCUS : TvTokens.DURATION_EXIT)
                .setInterpolator(focused ? TvTokens.EASE_TV : TvTokens.EASE_EXIT)
                .start();
        surface.setElevation(targetZ);
        if (getParent() instanceof View) {
            ((View) getParent()).invalidate();
        }
    }
}
