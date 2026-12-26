package it.minimal.tvlauncher.ui;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import it.minimal.tvlauncher.data.I18n;

/**
 * Onyx Launcher — Dual-mode Dialog & Right Side Sheet component.
 *  - showSideSheet(...): Right-anchored side sheet for Launcher Settings & Inputs/HDMI
 *    with section group labels, mono counter badge (1 / N), 40dp icon boxes, and footer keycaps.
 *  - show(...): Centered Titanium modal dialog for Context Menu, App Info & Room Picker.
 *  - showCustom(...): Centered modal for custom content (e.g. Buy Me a Coffee QR).
 */
public final class SheetDialog extends FrameLayout {

    public static final class Option {
        public final String id;
        public final String sectionLabel; // Optional group header shown above this row
        public final int iconId;
        public final String title;
        public final String subtitle;
        public final String value;
        public final int dotColor;
        public final boolean isToggle;
        public final boolean toggleOn;
        public final boolean isDanger;
        public final Runnable action;

        public Option(String id, int iconId, String title, String subtitle, String value, int dotColor, Runnable action) {
            this(id, null, iconId, title, subtitle, value, dotColor, false, false, false, action);
        }

        public Option(String id, int iconId, String title, String subtitle, String value, int dotColor,
                      boolean isToggle, boolean toggleOn, boolean isDanger, Runnable action) {
            this(id, null, iconId, title, subtitle, value, dotColor, isToggle, toggleOn, isDanger, action);
        }

        public Option(String id, String sectionLabel, int iconId, String title, String subtitle, String value, int dotColor,
                      boolean isToggle, boolean toggleOn, boolean isDanger, Runnable action) {
            this.id = id;
            this.sectionLabel = sectionLabel;
            this.iconId = iconId;
            this.title = title;
            this.subtitle = subtitle;
            this.value = value;
            this.dotColor = dotColor;
            this.isToggle = isToggle;
            this.toggleOn = toggleOn;
            this.isDanger = isDanger;
            this.action = action;
        }
    }

    public static final class KvRow {
        public final String label;
        public final String value;
        public final boolean mono;

        public KvRow(String label, String value, boolean mono) {
            this.label = label;
            this.value = value;
            this.mono = mono;
        }
    }

    private final LinearLayout card;
    private final LinearLayout headerView;
    private final View dividerView;
    private final FrameLayout iconBox;
    private final TextView titleView;
    private final TextView subtitleView;
    private final TextView closePill;
    private final TextView counterPill;
    private final LinearLayout kvContainer;
    private final FrameLayout customContainer;
    private final ScrollView scroller;
    private final LinearLayout listContainer;
    private final View footerDivider;
    private final LinearLayout footerView;
    private final TextView footerOkLabel;
    private final TextView footerCloseLabel;

    private final List<Option> options = new ArrayList<Option>();
    private final List<LinearLayout> optionViews = new ArrayList<LinearLayout>();
    private int focusedIndex;
    private boolean open;
    private boolean sideSheetMode;
    private Runnable onDismissListener;

    public SheetDialog(final Context c) {
        super(c);
        setBackgroundColor(TvTokens.SURFACE_SCRIM);
        setVisibility(GONE);
        setAlpha(0f);
        setClickable(true);
        setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (onDismissListener != null) onDismissListener.run();
            }
        });

        card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClipChildren(true);
        card.setClipToPadding(true);
        card.setClickable(true);

        // Header bar
        headerView = new LinearLayout(c);
        headerView.setBackgroundColor(TvTokens.SURFACE_1);
        headerView.setOrientation(LinearLayout.HORIZONTAL);
        headerView.setGravity(Gravity.CENTER_VERTICAL);
        headerView.setPadding(TvTokens.dp(c, 26), TvTokens.dp(c, 22), TvTokens.dp(c, 24), TvTokens.dp(c, 18));

        iconBox = new FrameLayout(c);
        GradientDrawable ibBg = new GradientDrawable();
        ibBg.setColor(TvTokens.SURFACE_2);
        ibBg.setCornerRadius(TvTokens.dpf(c, 10));
        ibBg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        iconBox.setBackground(ibBg);
        LinearLayout.LayoutParams ibLp = new LinearLayout.LayoutParams(TvTokens.dp(c, 44), TvTokens.dp(c, 44));
        ibLp.rightMargin = TvTokens.dp(c, 14);
        headerView.addView(iconBox, ibLp);

        LinearLayout headerText = new LinearLayout(c);
        headerText.setOrientation(LinearLayout.VERTICAL);
        titleView = new TextView(c);
        titleView.setTextColor(TvTokens.TEXT_PRIMARY);
        titleView.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
        titleView.setTextSize(22f);
        titleView.setLetterSpacing(-0.02f);
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        headerText.addView(titleView);

        subtitleView = new TextView(c);
        subtitleView.setTextColor(TvTokens.TEXT_SECONDARY);
        subtitleView.setTypeface(TvTokens.FONT_REGULAR);
        subtitleView.setTextSize(13f);
        subtitleView.setSingleLine(true);
        subtitleView.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        subLp.topMargin = TvTokens.dp(c, 3);
        headerText.addView(subtitleView, subLp);
        headerView.addView(headerText, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        // Mono Counter Badge (Side sheet mode: "1 / 8")
        counterPill = new TextView(c);
        counterPill.setTextColor(TvTokens.TEXT_TERTIARY);
        counterPill.setTypeface(TvTokens.FONT_MONO);
        counterPill.setTextSize(11.5f);
        counterPill.setFontFeatureSettings("tnum");
        GradientDrawable cntBg = new GradientDrawable();
        cntBg.setColor(TvTokens.SURFACE_2);
        cntBg.setCornerRadius(TvTokens.dpf(c, 6));
        cntBg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        counterPill.setBackground(cntBg);
        counterPill.setPadding(TvTokens.dp(c, 10), TvTokens.dp(c, 4), TvTokens.dp(c, 10), TvTokens.dp(c, 4));
        counterPill.setVisibility(GONE);
        headerView.addView(counterPill);

        // Close / Done pill (Modal mode)
        closePill = new TextView(c);
        closePill.setText("Fine");
        closePill.setTextColor(TvTokens.TEXT_SECONDARY);
        closePill.setTypeface(TvTokens.FONT_MEDIUM);
        closePill.setTextSize(12.5f);
        GradientDrawable cpBg = new GradientDrawable();
        cpBg.setColor(TvTokens.SURFACE_2);
        cpBg.setCornerRadius(TvTokens.dpf(c, 8));
        cpBg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_STRONG);
        closePill.setBackground(cpBg);
        closePill.setPadding(TvTokens.dp(c, 14), TvTokens.dp(c, 7), TvTokens.dp(c, 14), TvTokens.dp(c, 7));
        closePill.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (onDismissListener != null) onDismissListener.run();
            }
        });
        headerView.addView(closePill);
        card.addView(headerView);

        // Header bottom hairline
        dividerView = new View(c);
        dividerView.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        card.addView(dividerView, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, TvTokens.dp(c, 1)));

        // Optional Key-Value Spec Grid (for App Info)
        kvContainer = new LinearLayout(c);
        kvContainer.setOrientation(LinearLayout.VERTICAL);
        kvContainer.setVisibility(GONE);
        kvContainer.setBackgroundColor(TvTokens.SURFACE_1);
        kvContainer.setPadding(TvTokens.dp(c, 22), TvTokens.dp(c, 16), TvTokens.dp(c, 22), TvTokens.dp(c, 6));
        card.addView(kvContainer);

        // Optional custom content slot (used for Buy Me a Coffee QR view)
        customContainer = new FrameLayout(c);
        customContainer.setVisibility(GONE);
        customContainer.setBackgroundColor(TvTokens.SURFACE_1);
        card.addView(customContainer, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        // Scrollable action rows
        scroller = new ScrollView(c) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                if (sideSheetMode) {
                    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
                    return;
                }
                int maxH = Math.round(c.getResources().getDisplayMetrics().heightPixels * 0.86f);
                int fixedH = headerView.getMeasuredHeight() + dividerView.getMeasuredHeight()
                        + (kvContainer.getVisibility() == VISIBLE ? kvContainer.getMeasuredHeight() : 0);
                int maxScrollH = Math.max(TvTokens.dp(c, 120), maxH - fixedH);
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(maxScrollH, MeasureSpec.AT_MOST));
            }
        };
        scroller.setVerticalScrollBarEnabled(false);
        scroller.setOverScrollMode(OVER_SCROLL_NEVER);
        scroller.setFillViewport(false);
        scroller.setClipChildren(true);
        scroller.setClipToPadding(true);

        listContainer = new LinearLayout(c);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        listContainer.setClipChildren(false);
        listContainer.setClipToPadding(false);
        listContainer.setPadding(TvTokens.dp(c, 22), TvTokens.dp(c, 14), TvTokens.dp(c, 22), TvTokens.dp(c, 22));
        scroller.addView(listContainer);
        card.addView(scroller, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        // Side Sheet Footer
        footerDivider = new View(c);
        footerDivider.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        footerDivider.setVisibility(GONE);
        card.addView(footerDivider, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, TvTokens.dp(c, 1)));

        footerView = new LinearLayout(c);
        footerView.setOrientation(LinearLayout.HORIZONTAL);
        footerView.setGravity(Gravity.CENTER_VERTICAL);
        footerView.setBackgroundColor(TvTokens.SURFACE_1);
        footerView.setPadding(TvTokens.dp(c, 26), TvTokens.dp(c, 14), TvTokens.dp(c, 26), TvTokens.dp(c, 18));
        footerView.setVisibility(GONE);

        footerOkLabel = addFooterKeyHint(c, footerView, "OK", I18n.hintEdit(c));
        footerCloseLabel = addFooterKeyHint(c, footerView, I18n.hintBackKey(c), I18n.labelClose(c));
        card.addView(footerView);

        LayoutParams clp = new LayoutParams(TvTokens.dp(c, 520), LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.CENTER;
        addView(card, clp);
    }

    private TextView addFooterKeyHint(Context c, LinearLayout parent, String key, String label) {
        TextView b = new TextView(c);
        b.setText(key);
        b.setTextColor(TvTokens.TEXT_PRIMARY);
        b.setTypeface(TvTokens.FONT_MONO_MED);
        b.setTextSize(10f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_2);
        bg.setCornerRadius(TvTokens.dpf(c, 5));
        bg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_STRONG);
        b.setBackground(bg);
        b.setPadding(TvTokens.dp(c, 8), TvTokens.dp(c, 2), TvTokens.dp(c, 8), TvTokens.dp(c, 2));
        parent.addView(b);

        TextView l = new TextView(c);
        l.setText(label);
        l.setTextColor(TvTokens.TEXT_SECONDARY);
        l.setTypeface(TvTokens.FONT_REGULAR);
        l.setTextSize(12f);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        llp.leftMargin = TvTokens.dp(c, 7);
        llp.rightMargin = TvTokens.dp(c, 18);
        parent.addView(l, llp);
        return l;
    }

    public boolean isOpen() { return open; }
    public int getFocusedIndex() { return focusedIndex; }
    public void setOnDismissListener(Runnable r) { onDismissListener = r; }

    private void applyCardMode(boolean isSideSheet, int widthDp) {
        Context c = getContext();
        this.sideSheetMode = isSideSheet;
        int screenW = c.getResources().getDisplayMetrics().widthPixels;
        int targetW = isSideSheet
                ? Math.min(TvTokens.dp(c, widthDp), Math.round(screenW * 0.92f))
                : Math.min(TvTokens.dp(c, widthDp), Math.round(screenW * 0.92f));

        LayoutParams clp = (LayoutParams) card.getLayoutParams();
        clp.width = targetW;
        clp.height = isSideSheet ? LayoutParams.MATCH_PARENT : LayoutParams.WRAP_CONTENT;
        clp.gravity = isSideSheet ? (Gravity.END | Gravity.FILL_VERTICAL) : Gravity.CENTER;
        card.setLayoutParams(clp);

        LinearLayout.LayoutParams scLp = (LinearLayout.LayoutParams) scroller.getLayoutParams();
        scLp.height = isSideSheet ? 0 : LayoutParams.WRAP_CONTENT;
        scLp.weight = isSideSheet ? 1f : 0f;
        scroller.setLayoutParams(scLp);

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(TvTokens.SURFACE_1);
        if (isSideSheet) {
            cardBg.setCornerRadius(0f);
            // Left hairline border via stroke trick or layer
            cardBg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_STRONG);
            card.setClipToOutline(false);
            card.setElevation(TvTokens.dpf(c, 24));
            headerView.setPadding(TvTokens.dp(c, 28), TvTokens.dp(c, 28), TvTokens.dp(c, 26), TvTokens.dp(c, 18));
            listContainer.setPadding(TvTokens.dp(c, 24), TvTokens.dp(c, 16), TvTokens.dp(c, 24), TvTokens.dp(c, 28));
            closePill.setVisibility(GONE);
            counterPill.setVisibility(VISIBLE);
            footerDivider.setVisibility(VISIBLE);
            footerView.setVisibility(VISIBLE);
        } else {
            cardBg.setCornerRadius(TvTokens.dpf(c, 14));
            cardBg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_STRONG);
            card.setClipToOutline(true);
            card.setElevation(TvTokens.dpf(c, 28));
            headerView.setPadding(TvTokens.dp(c, 24), TvTokens.dp(c, 20), TvTokens.dp(c, 22), TvTokens.dp(c, 16));
            listContainer.setPadding(TvTokens.dp(c, 20), TvTokens.dp(c, 14), TvTokens.dp(c, 20), TvTokens.dp(c, 18));
            closePill.setVisibility(VISIBLE);
            counterPill.setVisibility(GONE);
            footerDivider.setVisibility(GONE);
            footerView.setVisibility(GONE);
        }
        card.setBackground(cardBg);
    }

    /** Right-anchored Side Sheet (for Settings & Inputs / HDMI). */
    public void showSideSheet(String title, String subtitle, List<Option> items, int initialIndex, int widthDp, String okHint) {
        Context c = getContext();
        applyCardMode(true, widthDp);

        titleView.setText(title);
        subtitleView.setText(subtitle == null ? "" : subtitle);
        subtitleView.setVisibility(subtitle == null || subtitle.length() == 0 ? GONE : VISIBLE);
        iconBox.setVisibility(GONE);
        kvContainer.setVisibility(GONE);
        customContainer.removeAllViews();
        customContainer.setVisibility(GONE);
        scroller.setVisibility(VISIBLE);
        footerOkLabel.setText(okHint != null ? okHint : I18n.hintEdit(c));
        footerCloseLabel.setText(I18n.labelClose(c));

        updateOptions(items, initialIndex);
        card.requestLayout();
        scrollToFocused(false);

        if (!open) {
            open = true;
            setVisibility(VISIBLE);
            animate().cancel();
            card.animate().cancel();
            card.setTranslationX(TvTokens.dpf(c, 32));
            card.setTranslationY(0f);
            card.setScaleX(1f);
            card.setScaleY(1f);
            animate().alpha(1f).setDuration(TvTokens.DURATION_MODAL).setInterpolator(TvTokens.EASE_TV).start();
            card.animate().translationX(0f)
                    .setDuration(TvTokens.DURATION_MODAL).setInterpolator(TvTokens.EASE_TV).start();
        }
    }

    /** Centered Titanium Modal Dialog (for Context Menu, App Info, Room Picker). */
    public void show(Drawable appIcon, String title, String subtitle, List<KvRow> kvRows, List<Option> items, int initialIndex) {
        show(appIcon, title, subtitle, kvRows, items, initialIndex, 520, I18n.btnDone(getContext()));
    }

    public void show(Drawable appIcon, String title, String subtitle, List<KvRow> kvRows, List<Option> items,
                     int initialIndex, int widthDp, String closeLabel) {
        Context c = getContext();
        applyCardMode(false, widthDp);
        closePill.setText(closeLabel);

        titleView.setText(title);
        subtitleView.setText(subtitle == null ? "" : subtitle);
        subtitleView.setVisibility(subtitle == null || subtitle.length() == 0 ? GONE : VISIBLE);

        iconBox.removeAllViews();
        if (appIcon != null) {
            iconBox.setVisibility(VISIBLE);
            ImageView iv = new ImageView(c);
            iv.setImageDrawable(appIcon);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int pad = TvTokens.dp(c, 6);
            iv.setPadding(pad, pad, pad, pad);
            iconBox.addView(iv, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        } else {
            iconBox.setVisibility(GONE);
        }

        kvContainer.removeAllViews();
        if (kvRows != null && !kvRows.isEmpty()) {
            kvContainer.setVisibility(VISIBLE);
            for (int i = 0; i < kvRows.size(); i += 2) {
                LinearLayout pair = new LinearLayout(c);
                pair.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                        LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                plp.bottomMargin = TvTokens.dp(c, 8);
                pair.addView(createSpecCell(c, kvRows.get(i)),
                        new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
                if (i + 1 < kvRows.size()) {
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
                    rlp.leftMargin = TvTokens.dp(c, 10);
                    pair.addView(createSpecCell(c, kvRows.get(i + 1)), rlp);
                }
                kvContainer.addView(pair, plp);
            }
        } else {
            kvContainer.setVisibility(GONE);
        }

        updateOptions(items, initialIndex);
        customContainer.removeAllViews();
        customContainer.setVisibility(GONE);
        scroller.setVisibility(VISIBLE);
        setClosePillFocused(false);
        card.requestLayout();
        scrollToFocused(false);

        if (!open) {
            open = true;
            setVisibility(VISIBLE);
            animate().cancel();
            card.animate().cancel();
            card.setTranslationX(0f);
            card.setTranslationY(TvTokens.dpf(c, 8));
            card.setScaleX(0.97f);
            card.setScaleY(0.97f);
            animate().alpha(1f).setDuration(TvTokens.DURATION_MODAL).setInterpolator(TvTokens.EASE_TV).start();
            card.animate().translationY(0f).scaleX(1f).scaleY(1f)
                    .setDuration(TvTokens.DURATION_MODAL).setInterpolator(TvTokens.EASE_TV).start();
        }
    }

    public void showCustom(Drawable appIcon, String title, String subtitle, View customView,
                           int widthDp, String closeLabel) {
        Context c = getContext();
        applyCardMode(false, widthDp);
        closePill.setText(closeLabel);

        titleView.setText(title);
        subtitleView.setText(subtitle == null ? "" : subtitle);
        subtitleView.setVisibility(subtitle == null || subtitle.length() == 0 ? GONE : VISIBLE);

        iconBox.removeAllViews();
        if (appIcon != null) {
            iconBox.setVisibility(VISIBLE);
            ImageView iv = new ImageView(c);
            iv.setImageDrawable(appIcon);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int pad = TvTokens.dp(c, 6);
            iv.setPadding(pad, pad, pad, pad);
            iconBox.addView(iv, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        } else {
            iconBox.setVisibility(GONE);
        }

        kvContainer.removeAllViews();
        kvContainer.setVisibility(GONE);
        options.clear();
        optionViews.clear();
        listContainer.removeAllViews();
        scroller.setVisibility(GONE);

        customContainer.removeAllViews();
        if (customView != null) {
            customContainer.addView(customView, new LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            customContainer.setVisibility(VISIBLE);
        } else {
            customContainer.setVisibility(GONE);
        }
        setClosePillFocused(true);
        card.requestLayout();

        if (!open) {
            open = true;
            setVisibility(VISIBLE);
            animate().cancel();
            card.animate().cancel();
            card.setTranslationX(0f);
            card.setTranslationY(TvTokens.dpf(c, 8));
            card.setScaleX(0.97f);
            card.setScaleY(0.97f);
            animate().alpha(1f).setDuration(TvTokens.DURATION_MODAL).setInterpolator(TvTokens.EASE_TV).start();
            card.animate().translationY(0f).scaleX(1f).scaleY(1f)
                    .setDuration(TvTokens.DURATION_MODAL).setInterpolator(TvTokens.EASE_TV).start();
        }
    }

    private void setClosePillFocused(boolean focused) {
        Context c = getContext();
        GradientDrawable cpBg = new GradientDrawable();
        cpBg.setColor(focused ? TvTokens.SURFACE_3 : TvTokens.SURFACE_2);
        cpBg.setCornerRadius(TvTokens.dpf(c, 8));
        cpBg.setStroke(TvTokens.dp(c, focused ? 1.8f : 1f),
                focused ? TvTokens.FOCUS_RING : TvTokens.BORDER_STRONG);
        closePill.setBackground(cpBg);
        closePill.setTextColor(focused ? TvTokens.TEXT_PRIMARY : TvTokens.TEXT_SECONDARY);
    }

    private LinearLayout createSpecCell(Context c, KvRow r) {
        LinearLayout cell = new LinearLayout(c);
        cell.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_2);
        bg.setCornerRadius(TvTokens.dpf(c, 10));
        bg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        cell.setBackground(bg);
        cell.setPadding(TvTokens.dp(c, 14), TvTokens.dp(c, 10), TvTokens.dp(c, 14), TvTokens.dp(c, 10));

        TextView lbl = new TextView(c);
        lbl.setText(r.label.toUpperCase());
        lbl.setTextColor(TvTokens.TEXT_TERTIARY);
        lbl.setTypeface(TvTokens.FONT_MONO);
        lbl.setTextSize(10f);
        lbl.setLetterSpacing(0.08f);
        cell.addView(lbl);

        TextView val = new TextView(c);
        val.setText(r.value);
        val.setTextColor(TvTokens.TEXT_PRIMARY);
        val.setTypeface(r.mono ? TvTokens.FONT_MONO : TvTokens.FONT_MEDIUM);
        val.setTextSize(r.mono ? 11.5f : 13.5f);
        val.setSingleLine(true);
        val.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        vlp.topMargin = TvTokens.dp(c, 3);
        cell.addView(val, vlp);
        return cell;
    }

    public void updateOptions(List<Option> items, int index) {
        Context c = getContext();
        options.clear();
        optionViews.clear();
        listContainer.removeAllViews();
        if (items != null) options.addAll(items);

        for (int i = 0; i < options.size(); i++) {
            final Option opt = options.get(i);
            final int idx = i;

            // Optional section group label (e.g. SISTEMA / DISPLAY E ASPETTO / ATTIVE)
            if (opt.sectionLabel != null && opt.sectionLabel.length() > 0) {
                TextView grp = new TextView(c);
                grp.setText(opt.sectionLabel);
                grp.setTextColor(TvTokens.TEXT_TERTIARY);
                grp.setTypeface(TvTokens.FONT_MONO_MED);
                grp.setTextSize(10.5f);
                grp.setLetterSpacing(0.12f);
                LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                        LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                glp.topMargin = i == 0 ? 0 : TvTokens.dp(c, 16);
                glp.bottomMargin = TvTokens.dp(c, 8);
                glp.leftMargin = TvTokens.dp(c, 2);
                listContainer.addView(grp, glp);
            }

            LinearLayout row = new LinearLayout(c);
            row.setFocusable(false);
            row.setFocusableInTouchMode(false);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(TvTokens.dp(c, 14), TvTokens.dp(c, 12), TvTokens.dp(c, 14), TvTokens.dp(c, 12));

            GradientDrawable rbg = new GradientDrawable();
            rbg.setColor(0x00000000);
            rbg.setCornerRadius(TvTokens.dpf(c, 10));
            rbg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
            row.setBackground(rbg);

            // 40dp Icon Box matching redesigned .sheet-row-icon
            if (opt.iconId != 0) {
                FrameLayout iconWrap = new FrameLayout(c);
                GradientDrawable iwb = new GradientDrawable();
                iwb.setColor(opt.isDanger ? TvTokens.STATUS_DANGER_BG : TvTokens.SURFACE_2);
                iwb.setCornerRadius(TvTokens.dpf(c, 6));
                iwb.setStroke(TvTokens.dp(c, 1), opt.isDanger ? TvTokens.STATUS_DANGER_BORDER : TvTokens.BORDER_HAIRLINE);
                iconWrap.setBackground(iwb);

                int iconColor = opt.isDanger ? TvTokens.STATUS_ERR : TvTokens.TEXT_SECONDARY;
                View iv = TvIcons.iconView(c, opt.iconId, iconColor, 18);
                FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(TvTokens.dp(c, 18), TvTokens.dp(c, 18));
                ilp.gravity = Gravity.CENTER;
                iconWrap.addView(iv, ilp);

                LinearLayout.LayoutParams iwlp = new LinearLayout.LayoutParams(TvTokens.dp(c, 38), TvTokens.dp(c, 38));
                iwlp.rightMargin = TvTokens.dp(c, 14);
                row.addView(iconWrap, iwlp);
            }

            LinearLayout textCol = new LinearLayout(c);
            textCol.setOrientation(LinearLayout.VERTICAL);
            TextView t = new TextView(c);
            t.setText(opt.title);
            t.setTextColor(opt.isDanger ? TvTokens.STATUS_ERR : TvTokens.TEXT_PRIMARY);
            t.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            t.setTextSize(15f);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            textCol.addView(t);

            if (opt.subtitle != null && opt.subtitle.length() > 0) {
                TextView sub = new TextView(c);
                sub.setText(opt.subtitle);
                sub.setTextColor(TvTokens.TEXT_TERTIARY);
                sub.setTypeface(TvTokens.FONT_REGULAR);
                sub.setTextSize(12f);
                sub.setSingleLine(true);
                sub.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                        LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                slp.topMargin = TvTokens.dp(c, 2);
                textCol.addView(sub, slp);
            }
            row.addView(textCol, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

            if (opt.isToggle) {
                // Silent Luxury Switch (ON/OFF mono label + 44x24 sliding track)
                LinearLayout swWrap = new LinearLayout(c);
                swWrap.setOrientation(LinearLayout.HORIZONTAL);
                swWrap.setGravity(Gravity.CENTER_VERTICAL);

                TextView st = new TextView(c);
                st.setText(opt.toggleOn ? "ON" : "OFF");
                st.setTextColor(opt.toggleOn ? TvTokens.TEXT_PRIMARY : TvTokens.TEXT_TERTIARY);
                st.setTypeface(TvTokens.FONT_MONO);
                st.setTextSize(10.5f);
                LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(
                        LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                stlp.rightMargin = TvTokens.dp(c, 8);
                swWrap.addView(st, stlp);

                int trackW = TvTokens.dp(c, 44);
                int trackH = TvTokens.dp(c, 24);
                int thumbSize = TvTokens.dp(c, 16);
                int pad = TvTokens.dp(c, 3);

                FrameLayout track = new FrameLayout(c);
                GradientDrawable tbg = new GradientDrawable();
                tbg.setColor(opt.toggleOn ? TvTokens.ACCENT : TvTokens.SURFACE_2);
                tbg.setCornerRadius(trackH / 2f);
                tbg.setStroke(TvTokens.dp(c, 1), opt.toggleOn ? TvTokens.ACCENT : TvTokens.BORDER_STRONG);
                track.setBackground(tbg);

                View thumb = new View(c);
                GradientDrawable thBg = new GradientDrawable();
                thBg.setShape(GradientDrawable.OVAL);
                thBg.setColor(opt.toggleOn ? TvTokens.TEXT_INVERSE : TvTokens.TEXT_TERTIARY);
                thumb.setBackground(thBg);
                FrameLayout.LayoutParams thLp = new FrameLayout.LayoutParams(thumbSize, thumbSize);
                thLp.gravity = Gravity.CENTER_VERTICAL | (opt.toggleOn ? Gravity.END : Gravity.START);
                thLp.setMargins(pad, 0, pad, 0);
                track.addView(thumb, thLp);

                swWrap.addView(track, new LinearLayout.LayoutParams(trackW, trackH));
                LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                        LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                swLp.leftMargin = TvTokens.dp(c, 10);
                row.addView(swWrap, swLp);
            } else {
                if (opt.dotColor != 0) {
                    View dot = new View(c);
                    GradientDrawable dbg = new GradientDrawable();
                    dbg.setShape(GradientDrawable.OVAL);
                    dbg.setColor(opt.dotColor);
                    dot.setBackground(dbg);
                    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(TvTokens.dp(c, 7), TvTokens.dp(c, 7));
                    dlp.leftMargin = TvTokens.dp(c, 12);
                    dlp.rightMargin = TvTokens.dp(c, 7);
                    row.addView(dot, dlp);
                }
                if (opt.value != null && opt.value.length() > 0) {
                    TextView val = new TextView(c);
                    val.setText(opt.value);
                    val.setTextColor(TvTokens.TEXT_SECONDARY);
                    val.setTypeface(TvTokens.FONT_MONO);
                    val.setTextSize(11.5f);
                    val.setSingleLine(true);
                    LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                            LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                    if (opt.dotColor == 0) vlp.leftMargin = TvTokens.dp(c, 12);
                    row.addView(val, vlp);
                }
            }

            row.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    setFocusedIndex(idx);
                    triggerSelected();
                }
            });

            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = TvTokens.dp(c, 8);
            listContainer.addView(row, rowLp);
            optionViews.add(row);
        }
        setFocusedIndex(index);
    }

    public void setFocusedIndex(int index) {
        if (optionViews.isEmpty()) return;
        focusedIndex = Math.max(0, Math.min(index, optionViews.size() - 1));
        Context c = getContext();
        counterPill.setText((focusedIndex + 1) + " / " + options.size());
        for (int i = 0; i < optionViews.size(); i++) {
            boolean f = i == focusedIndex;
            Option opt = options.get(i);
            LinearLayout row = optionViews.get(i);
            GradientDrawable rbg = (GradientDrawable) row.getBackground();
            if (f) {
                rbg.setColor(TvTokens.SURFACE_3);
                rbg.setStroke(TvTokens.dp(c, 1.8f), opt.isDanger ? TvTokens.STATUS_ERR : TvTokens.FOCUS_RING);
            } else {
                rbg.setColor(0x00000000);
                rbg.setStroke(TvTokens.dp(c, 1f), TvTokens.BORDER_HAIRLINE);
            }
        }
        scrollToFocused(true);
    }

    private void scrollToFocused(final boolean smooth) {
        if (optionViews.isEmpty() || focusedIndex < 0 || focusedIndex >= optionViews.size()) return;
        final LinearLayout target = optionViews.get(focusedIndex);
        target.post(new Runnable() {
            @Override public void run() {
                if (scroller == null) return;
                int vh = scroller.getHeight();
                if (vh <= 0) return;
                int pad = TvTokens.dp(getContext(), 20);
                int top = target.getTop() - pad;
                int bottom = target.getBottom() + pad;
                int sy = scroller.getScrollY();
                int dest = -1;
                if (top < sy) {
                    dest = Math.max(0, top);
                } else if (bottom > sy + vh) {
                    dest = bottom - vh;
                }
                if (dest >= 0) {
                    if (smooth) scroller.smoothScrollTo(0, dest);
                    else scroller.scrollTo(0, dest);
                } else if (focusedIndex == 0 && sy != 0) {
                    if (smooth) scroller.smoothScrollTo(0, 0);
                    else scroller.scrollTo(0, 0);
                }
            }
        });
    }

    public void move(int delta) {
        setFocusedIndex(focusedIndex + delta);
    }

    public void triggerSelected() {
        if (focusedIndex >= 0 && focusedIndex < options.size()) {
            Runnable act = options.get(focusedIndex).action;
            if (act != null) act.run();
        }
    }

    public void hide() {
        if (!open) return;
        open = false;
        animate().cancel();
        card.animate().cancel();
        if (sideSheetMode) {
            card.animate().translationX(TvTokens.dpf(getContext(), 32))
                    .setDuration(TvTokens.DURATION_EXIT).setInterpolator(TvTokens.EASE_EXIT).start();
        } else {
            card.animate().translationY(TvTokens.dpf(getContext(), 8)).scaleX(0.97f).scaleY(0.97f)
                    .setDuration(TvTokens.DURATION_EXIT).setInterpolator(TvTokens.EASE_EXIT).start();
        }
        animate().alpha(0f).setDuration(TvTokens.DURATION_EXIT).setInterpolator(TvTokens.EASE_EXIT)
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        if (!open) setVisibility(GONE);
                    }
                }).start();
    }
}
