package it.minimal.tvlauncher.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** System & Library chip — matches redesigned Onyx .system-chip (hairline divider + mono meta). */
public final class UtilityPillView extends LinearLayout {
    private final GradientDrawable bg;
    private final TextView labelView;
    private final View metaDivider;
    private final TextView metaView;
    private boolean focusedState;

    public UtilityPillView(Context c, int iconId, String label, String meta) {
        super(c);
        setFocusable(false);
        setFocusableInTouchMode(false);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(TvTokens.dp(c, 18), 0, TvTokens.dp(c, 18), 0);

        bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_1);
        bg.setCornerRadius(TvTokens.dpf(c, 10));
        bg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        setBackground(bg);

        addView(TvIcons.iconView(c, iconId, TvTokens.TEXT_SECONDARY, 18));

        labelView = new TextView(c);
        labelView.setText(label);
        labelView.setTextSize(14.5f);
        labelView.setTypeface(TvTokens.FONT_MEDIUM);
        labelView.setLetterSpacing(-0.008f);
        labelView.setSingleLine(true);
        labelView.setTextColor(TvTokens.TEXT_PRIMARY);
        LayoutParams llp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        llp.leftMargin = TvTokens.dp(c, 10);
        addView(labelView, llp);

        metaDivider = new View(c);
        metaDivider.setBackgroundColor(TvTokens.DIVIDER_MARK);
        LayoutParams dlp = new LayoutParams(TvTokens.dp(c, 1), TvTokens.dp(c, 16));
        dlp.leftMargin = TvTokens.dp(c, 12);
        dlp.rightMargin = TvTokens.dp(c, 10);
        addView(metaDivider, dlp);

        metaView = new TextView(c);
        metaView.setTextSize(11.5f);
        metaView.setSingleLine(true);
        metaView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        metaView.setMaxWidth(TvTokens.dp(c, 120));
        metaView.setTypeface(TvTokens.FONT_MONO);
        metaView.setFontFeatureSettings("tnum");
        metaView.setTextColor(TvTokens.TEXT_TERTIARY);
        addView(metaView, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        setMeta(meta);

        setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, TvTokens.dp(c, 50)));
    }

    public void setLabel(String label) {
        labelView.setText(label);
    }

    public void setMeta(String meta) {
        if (meta == null || meta.length() == 0) {
            metaDivider.setVisibility(GONE);
            metaView.setVisibility(GONE);
        } else {
            metaDivider.setVisibility(VISIBLE);
            metaView.setVisibility(VISIBLE);
            metaView.setText(meta);
        }
    }

    public void setPillFocused(boolean focused) {
        if (focused == focusedState) return;
        focusedState = focused;
        Context c = getContext();

        bg.setColor(focused ? TvTokens.SURFACE_3 : TvTokens.SURFACE_1);
        bg.setStroke(TvTokens.dp(c, focused ? 1.8f : 1f),
                focused ? TvTokens.FOCUS_RING : TvTokens.BORDER_HAIRLINE);
        labelView.setTextColor(TvTokens.TEXT_PRIMARY);
        metaView.setTextColor(focused ? TvTokens.TEXT_SECONDARY : TvTokens.TEXT_TERTIARY);

        animate().cancel();
        animate()
                .scaleX(focused ? 1.022f : 1f)
                .scaleY(focused ? 1.022f : 1f)
                .setDuration(focused ? TvTokens.DURATION_FOCUS : TvTokens.DURATION_EXIT)
                .setInterpolator(focused ? TvTokens.EASE_TV : TvTokens.EASE_EXIT)
                .start();
    }
}
