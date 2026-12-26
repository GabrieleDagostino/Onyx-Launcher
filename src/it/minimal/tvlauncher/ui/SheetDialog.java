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

/**
 * Obsidian TV / Silent Luxury Titanium Modal Dialog.
 * Used for Launcher Settings, Context Menu, App Info & Inputs/HDMI.
 * Features header bar with Close/Done pill, #1C212B action cards,
 * Ice Titanium ON/OFF toggle pills, and crisp double focus ring.
 */
public final class SheetDialog extends FrameLayout {

    public static final class Option {
        public final String id;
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
            this(id, iconId, title, subtitle, value, dotColor, false, false, false, action);
        }

        public Option(String id, int iconId, String title, String subtitle, String value, int dotColor,
                      boolean isToggle, boolean toggleOn, boolean isDanger, Runnable action) {
            this.id = id;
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
    private final LinearLayout kvContainer;
    private final FrameLayout customContainer;
    private final ScrollView scroller;
    private final LinearLayout listContainer;
    private final List<Option> options = new ArrayList<Option>();
    private final List<LinearLayout> optionViews = new ArrayList<LinearLayout>();
    private final List<View> rowDividers = new ArrayList<View>();
    private int focusedIndex;
    private boolean open;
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
        card.setClipToOutline(true);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(TvTokens.SURFACE_1);
        cardBg.setCornerRadius(TvTokens.dpf(c, 16));
        cardBg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_SUBTLE);
        card.setBackground(cardBg);
        card.setElevation(TvTokens.dpf(c, 28));
        card.setPadding(TvTokens.dp(c, 1), TvTokens.dp(c, 1), TvTokens.dp(c, 1), TvTokens.dp(c, 1));
        card.setClickable(true);
        card.setTranslationY(TvTokens.dpf(c, 8));
        card.setScaleX(0.97f);
        card.setScaleY(0.97f);

        // Header bar matching dialog.tv-dialog .dialog-header (opaque + elevated so scrolled rows never overlap)
        headerView = new LinearLayout(c);
        LinearLayout header = headerView;
        GradientDrawable hdrBg = new GradientDrawable();
        hdrBg.setColor(TvTokens.SURFACE_1);
        float hr = TvTokens.dpf(c, 16);
        hdrBg.setCornerRadii(new float[]{hr, hr, hr, hr, 0f, 0f, 0f, 0f});
        header.setBackground(hdrBg);
        header.setElevation(TvTokens.dpf(c, 12));
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(TvTokens.dp(c, 26), TvTokens.dp(c, 18), TvTokens.dp(c, 24), TvTokens.dp(c, 16));

        iconBox = new FrameLayout(c);
        GradientDrawable ibBg = new GradientDrawable();
        ibBg.setColor(TvTokens.SURFACE_2);
        ibBg.setCornerRadius(TvTokens.dpf(c, 10));
        ibBg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        iconBox.setBackground(ibBg);
        LinearLayout.LayoutParams ibLp = new LinearLayout.LayoutParams(TvTokens.dp(c, 42), TvTokens.dp(c, 42));
        ibLp.rightMargin = TvTokens.dp(c, 14);
        header.addView(iconBox, ibLp);

        LinearLayout headerText = new LinearLayout(c);
        headerText.setOrientation(LinearLayout.VERTICAL);
        titleView = new TextView(c);
        titleView.setTextColor(TvTokens.TEXT_PRIMARY);
        titleView.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
        titleView.setTextSize(21);
        titleView.setLetterSpacing(-0.02f);
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        headerText.addView(titleView);

        subtitleView = new TextView(c);
        subtitleView.setTextColor(TvTokens.TEXT_SECONDARY);
        subtitleView.setTypeface(TvTokens.FONT_REGULAR);
        subtitleView.setTextSize(12.5f);
        subtitleView.setSingleLine(true);
        subtitleView.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        subLp.topMargin = TvTokens.dp(c, 2);
        headerText.addView(subtitleView, subLp);
        header.addView(headerText, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        // Right-aligned Close / Done pill
        closePill = new TextView(c);
        closePill.setText("Fine");
        closePill.setTextColor(TvTokens.TEXT_SECONDARY);
        closePill.setTypeface(TvTokens.FONT_MEDIUM);
        closePill.setTextSize(12.5f);
        GradientDrawable cpBg = new GradientDrawable();
        cpBg.setColor(TvTokens.SURFACE_2);
        cpBg.setCornerRadius(TvTokens.dpf(c, 8));
        cpBg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        closePill.setBackground(cpBg);
        closePill.setPadding(TvTokens.dp(c, 14), TvTokens.dp(c, 7), TvTokens.dp(c, 14), TvTokens.dp(c, 7));
        closePill.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (onDismissListener != null) onDismissListener.run();
            }
        });
        header.addView(closePill);
        card.addView(header);

        // Header bottom hairline
        dividerView = new View(c);
        dividerView.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        dividerView.setElevation(TvTokens.dpf(c, 12));
        card.addView(dividerView, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, TvTokens.dp(c, 1)));

        // Optional Key-Value Spec Grid (for App Info)
        kvContainer = new LinearLayout(c);
        kvContainer.setOrientation(LinearLayout.VERTICAL);
        kvContainer.setVisibility(GONE);
        kvContainer.setBackgroundColor(TvTokens.SURFACE_1);
        kvContainer.setElevation(TvTokens.dpf(c, 12));
        kvContainer.setPadding(TvTokens.dp(c, 22), TvTokens.dp(c, 16), TvTokens.dp(c, 22), TvTokens.dp(c, 6));
        card.addView(kvContainer);

        // Optional custom content slot (used for Buy Me a Coffee QR view)
        customContainer = new FrameLayout(c);
        customContainer.setVisibility(GONE);
        customContainer.setBackgroundColor(TvTokens.SURFACE_1);
        card.addView(customContainer, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        // Action Rows list inside a textbook MaxHeight ScrollView (uses super.onMeasure so LinearLayout layout is exact)
        scroller = new ScrollView(c) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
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
        listContainer.setPadding(TvTokens.dp(c, 14), TvTokens.dp(c, 10), TvTokens.dp(c, 14), TvTokens.dp(c, 14));
        scroller.addView(listContainer);
        card.addView(scroller, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        LayoutParams clp = new LayoutParams(TvTokens.dp(c, 520), LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.CENTER;
        addView(card, clp);
    }

    public boolean isOpen() { return open; }
    public int getFocusedIndex() { return focusedIndex; }
    public void setOnDismissListener(Runnable r) { onDismissListener = r; }

    public void show(Drawable appIcon, String title, String subtitle, List<KvRow> kvRows, List<Option> items, int initialIndex) {
        show(appIcon, title, subtitle, kvRows, items, initialIndex, 520, "Fine");
    }

    public void show(Drawable appIcon, String title, String subtitle, List<KvRow> kvRows, List<Option> items,
                     int initialIndex, int widthDp, String closeLabel) {
        Context c = getContext();
        LayoutParams clp = (LayoutParams) card.getLayoutParams();
        clp.width = TvTokens.dp(c, widthDp);
        card.setLayoutParams(clp);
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
            animate().alpha(1f).setDuration(TvTokens.DURATION_MODAL).setInterpolator(TvTokens.EASE_TV).start();
            card.animate().translationY(0f).scaleX(1f).scaleY(1f)
                    .setDuration(TvTokens.DURATION_MODAL).setInterpolator(TvTokens.EASE_TV).start();
        }
    }

    public void showCustom(Drawable appIcon, String title, String subtitle, View customView,
                           int widthDp, String closeLabel) {
        Context c = getContext();
        LayoutParams clp = (LayoutParams) card.getLayoutParams();
        clp.width = TvTokens.dp(c, widthDp);
        card.setLayoutParams(clp);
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
        rowDividers.clear();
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
            animate().alpha(1f).setDuration(TvTokens.DURATION_MODAL).setInterpolator(TvTokens.EASE_TV).start();
            card.animate().translationY(0f).scaleX(1f).scaleY(1f)
                    .setDuration(TvTokens.DURATION_MODAL).setInterpolator(TvTokens.EASE_TV).start();
        }
    }

    private void setClosePillFocused(boolean focused) {
        Context c = getContext();
        GradientDrawable cpBg = new GradientDrawable();
        cpBg.setColor(TvTokens.SURFACE_2);
        cpBg.setCornerRadius(TvTokens.dpf(c, 8));
        cpBg.setStroke(TvTokens.dp(c, focused ? 1.5f : 1f),
                focused ? TvTokens.FOCUS_RING : TvTokens.BORDER_HAIRLINE);
        closePill.setBackground(cpBg);
        closePill.setTextColor(focused ? TvTokens.TEXT_PRIMARY : TvTokens.TEXT_SECONDARY);
    }

    private LinearLayout createSpecCell(Context c, KvRow r) {
        LinearLayout cell = new LinearLayout(c);
        cell.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_2);
        bg.setCornerRadius(TvTokens.dpf(c, 8));
        bg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        cell.setBackground(bg);
        cell.setPadding(TvTokens.dp(c, 12), TvTokens.dp(c, 10), TvTokens.dp(c, 12), TvTokens.dp(c, 10));

        TextView lbl = new TextView(c);
        lbl.setText(r.label.toUpperCase());
        lbl.setTextColor(TvTokens.TEXT_TERTIARY);
        lbl.setTypeface(TvTokens.FONT_MEDIUM);
        lbl.setTextSize(10f);
        lbl.setLetterSpacing(0.08f);
        cell.addView(lbl);

        TextView val = new TextView(c);
        val.setText(r.value);
        val.setTextColor(TvTokens.TEXT_PRIMARY);
        val.setTypeface(r.mono ? TvTokens.FONT_MONO : TvTokens.FONT_MEDIUM);
        val.setTextSize(r.mono ? 11f : 13f);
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
        rowDividers.clear();
        listContainer.removeAllViews();
        if (items != null) options.addAll(items);

        for (int i = 0; i < options.size(); i++) {
            final Option opt = options.get(i);
            final int idx = i;
            LinearLayout row = new LinearLayout(c);
            row.setFocusable(false);
            row.setFocusableInTouchMode(false);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(TvTokens.dp(c, 14), TvTokens.dp(c, 11), TvTokens.dp(c, 14), TvTokens.dp(c, 11));

            // Flat, borderless row by default — only the focused row lifts into a pill
            GradientDrawable rbg = new GradientDrawable();
            rbg.setColor(0x00000000);
            rbg.setCornerRadius(TvTokens.dpf(c, 10));
            rbg.setStroke(0, 0x00000000);
            row.setBackground(rbg);

            if (opt.iconId != 0) {
                int iconColor = opt.isDanger ? TvTokens.STATUS_ERR : TvTokens.TEXT_SECONDARY;
                View iv = TvIcons.iconView(c, opt.iconId, iconColor, 18);
                LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) iv.getLayoutParams();
                ilp.rightMargin = TvTokens.dp(c, 14);
                row.addView(iv, ilp);
            }

            LinearLayout textCol = new LinearLayout(c);
            textCol.setOrientation(LinearLayout.VERTICAL);
            TextView t = new TextView(c);
            t.setText(opt.title);
            t.setTextColor(opt.isDanger ? TvTokens.STATUS_ERR : TvTokens.TEXT_PRIMARY);
            t.setTypeface(TvTokens.FONT_MEDIUM);
            t.setTextSize(14.5f);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            textCol.addView(t);

            if (opt.subtitle != null && opt.subtitle.length() > 0) {
                TextView sub = new TextView(c);
                sub.setText(opt.subtitle);
                sub.setTextColor(TvTokens.TEXT_TERTIARY);
                sub.setTypeface(TvTokens.FONT_REGULAR);
                sub.setTextSize(11.5f);
                sub.setSingleLine(true);
                sub.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                        LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                slp.topMargin = TvTokens.dp(c, 1.5f);
                textCol.addView(sub, slp);
            }
            row.addView(textCol, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

            if (opt.isToggle) {
                // Sleek native TV sliding switch instead of loud solid-white capsule pills
                int trackW = TvTokens.dp(c, 38);
                int trackH = TvTokens.dp(c, 22);
                int thumbSize = TvTokens.dp(c, 16);
                int pad = TvTokens.dp(c, 3);

                FrameLayout track = new FrameLayout(c);
                GradientDrawable tbg = new GradientDrawable();
                tbg.setColor(opt.toggleOn ? TvTokens.ACCENT : TvTokens.SURFACE_3);
                tbg.setCornerRadius(trackH / 2f);
                tbg.setStroke(opt.toggleOn ? 0 : TvTokens.dp(c, 1), TvTokens.BORDER_SUBTLE);
                track.setBackground(tbg);

                View thumb = new View(c);
                GradientDrawable thBg = new GradientDrawable();
                thBg.setShape(GradientDrawable.OVAL);
                thBg.setColor(opt.toggleOn ? TvTokens.BG_CANVAS : TvTokens.TEXT_SECONDARY);
                thumb.setBackground(thBg);
                FrameLayout.LayoutParams thLp = new FrameLayout.LayoutParams(thumbSize, thumbSize);
                thLp.gravity = Gravity.CENTER_VERTICAL | (opt.toggleOn ? Gravity.END : Gravity.START);
                thLp.setMargins(pad, 0, pad, 0);
                track.addView(thumb, thLp);

                LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(trackW, trackH);
                trLp.leftMargin = TvTokens.dp(c, 12);
                row.addView(track, trLp);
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
                    val.setTypeface(TvTokens.FONT_REGULAR);
                    val.setTextSize(13f);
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

            listContainer.addView(row, new LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            optionViews.add(row);

            if (i < options.size() - 1) {
                View sep = new View(c);
                sep.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
                LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(
                        LayoutParams.MATCH_PARENT, TvTokens.dp(c, 1));
                sepLp.leftMargin = TvTokens.dp(c, opt.iconId != 0 ? 46 : 14);
                sepLp.rightMargin = TvTokens.dp(c, 14);
                listContainer.addView(sep, sepLp);
                rowDividers.add(sep);
            }
        }
        setFocusedIndex(index);
    }

    public void setFocusedIndex(int index) {
        if (optionViews.isEmpty()) return;
        focusedIndex = Math.max(0, Math.min(index, optionViews.size() - 1));
        Context c = getContext();
        for (int i = 0; i < optionViews.size(); i++) {
            boolean f = i == focusedIndex;
            LinearLayout row = optionViews.get(i);
            GradientDrawable rbg = (GradientDrawable) row.getBackground();
            rbg.setColor(f ? TvTokens.SURFACE_2 : 0x00000000);
            rbg.setStroke(f ? TvTokens.dp(c, 1.5f) : 0,
                    f ? TvTokens.FOCUS_RING : 0x00000000);
            row.animate().scaleX(f ? 1.012f : 1f).scaleY(f ? 1.012f : 1f)
                    .setDuration(150L).setInterpolator(TvTokens.EASE_TV).start();
            row.setElevation(f ? TvTokens.dpf(c, 6) : 0f);
        }
        // Hide dividers touching the focused row so the focus highlight floats cleanly
        for (int i = 0; i < rowDividers.size(); i++) {
            boolean hide = i == focusedIndex || i == focusedIndex - 1;
            rowDividers.get(i).setAlpha(hide ? 0f : 1f);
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
                int pad = TvTokens.dp(getContext(), 16);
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
        card.animate().translationY(TvTokens.dpf(getContext(), 8)).scaleX(0.97f).scaleY(0.97f)
                .setDuration(TvTokens.DURATION_EXIT).setInterpolator(TvTokens.EASE_EXIT).start();
        animate().alpha(0f).setDuration(TvTokens.DURATION_EXIT).setInterpolator(TvTokens.EASE_EXIT)
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        if (!open) setVisibility(GONE);
                    }
                }).start();
    }
}
