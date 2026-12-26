package it.minimal.tvlauncher.ui;

import android.content.Context;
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
import java.util.Set;

import it.minimal.tvlauncher.data.AppEntry;

/** Fullscreen 4-column All Apps Drawer — opaque canvas, borderless tiles, calm focus lift. */
public final class AllAppsOverlay extends LinearLayout {
    public interface Listener {
        void onAppSelected(AppEntry app);
        void onAppOptions(AppEntry app);
    }

    private static final int COLS = 4;
    private final TextView titleView;
    private final TextView subtitleView;
    private final LinearLayout hintsRow;
    private final ScrollView scrollView;
    private final LinearLayout gridContainer;
    private final List<FrameLayout> cardViews = new ArrayList<FrameLayout>();
    private final List<AppEntry> items = new ArrayList<AppEntry>();
    private int focusedIndex;
    private boolean open;
    private Listener listener;

    public AllAppsOverlay(Context c, Listener listener) {
        super(c);
        this.listener = listener;
        setOrientation(VERTICAL);
        // Fully opaque Matte Obsidian ground so Home clock/hero never ghost through
        setBackgroundColor(TvTokens.BG_CANVAS);
        setVisibility(GONE);
        setAlpha(0f);
        setScaleX(1.012f);
        setScaleY(1.012f);
        setClickable(true);

        int safeX = Math.round(c.getResources().getDisplayMetrics().widthPixels * 0.05f);
        int safeY = Math.round(c.getResources().getDisplayMetrics().heightPixels * 0.04f);
        setPadding(safeX, safeY, safeX, safeY);

        // Header
        LinearLayout header = new LinearLayout(c);
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, TvTokens.dp(c, 16));

        LinearLayout left = new LinearLayout(c);
        left.setOrientation(HORIZONTAL);
        left.setGravity(Gravity.BOTTOM);
        titleView = new TextView(c);
        titleView.setText(it.minimal.tvlauncher.data.I18n.utilAllApps(c));
        titleView.setTextColor(TvTokens.TEXT_PRIMARY);
        titleView.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
        titleView.setTextSize(26);
        titleView.setLetterSpacing(-0.025f);
        left.addView(titleView);

        subtitleView = new TextView(c);
        subtitleView.setTextColor(TvTokens.TEXT_TERTIARY);
        subtitleView.setTypeface(TvTokens.FONT_REGULAR);
        subtitleView.setTextSize(13.5f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        slp.leftMargin = TvTokens.dp(c, 14);
        slp.bottomMargin = TvTokens.dp(c, 4);
        left.addView(subtitleView, slp);
        header.addView(left, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        hintsRow = new LinearLayout(c);
        hintsRow.setOrientation(HORIZONTAL);
        hintsRow.setGravity(Gravity.CENTER_VERTICAL);
        rebuildHints(c);
        header.addView(hintsRow);
        addView(header);

        View divider = new View(c);
        divider.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        LayoutParams dlp = new LayoutParams(LayoutParams.MATCH_PARENT, TvTokens.dp(c, 1));
        dlp.bottomMargin = TvTokens.dp(c, 18);
        addView(divider, dlp);

        scrollView = new ScrollView(c);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setClipToPadding(false);
        scrollView.setClipChildren(false);
        gridContainer = new LinearLayout(c);
        gridContainer.setOrientation(VERTICAL);
        gridContainer.setClipChildren(false);
        gridContainer.setClipToPadding(false);
        gridContainer.setPadding(TvTokens.dp(c, 6), TvTokens.dp(c, 6), TvTokens.dp(c, 6), TvTokens.dp(c, 28));
        scrollView.addView(gridContainer);
        addView(scrollView, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private void rebuildHints(Context c) {
        hintsRow.removeAllViews();
        addKeyHint(c, "Menu", it.minimal.tvlauncher.data.I18n.hintOptions(c), true);
        addKeyHint(c, it.minimal.tvlauncher.data.I18n.hintBackKey(c), it.minimal.tvlauncher.data.I18n.labelClose(c), false);
    }

    private void addKeyHint(Context c, String key, String label, boolean gapAfter) {
        TextView b = new TextView(c);
        b.setText(key);
        b.setTextColor(TvTokens.TEXT_SECONDARY);
        b.setTypeface(TvTokens.FONT_MONO_MED);
        b.setTextSize(10f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_2);
        bg.setCornerRadius(TvTokens.dpf(c, 5));
        bg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        b.setBackground(bg);
        b.setPadding(TvTokens.dp(c, 7), TvTokens.dp(c, 2), TvTokens.dp(c, 7), TvTokens.dp(c, 2));
        hintsRow.addView(b);

        TextView l = new TextView(c);
        l.setText(label);
        l.setTextColor(TvTokens.TEXT_TERTIARY);
        l.setTypeface(TvTokens.FONT_REGULAR);
        l.setTextSize(11.5f);
        LayoutParams llp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        llp.leftMargin = TvTokens.dp(c, 7);
        if (gapAfter) llp.rightMargin = TvTokens.dp(c, 18);
        hintsRow.addView(l, llp);
    }

    public boolean isOpen() { return open; }
    public AppEntry getFocusedApp() {
        return (focusedIndex >= 0 && focusedIndex < items.size()) ? items.get(focusedIndex) : null;
    }

    public void show(List<AppEntry> allApps, Set<String> pinnedSet) {
        rebuild(allApps, pinnedSet);
        if (!open) {
            open = true;
            setVisibility(VISIBLE);
            animate().cancel();
            animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(200L).setInterpolator(TvTokens.EASE_TV).start();
        }
    }

    public void rebuild(List<AppEntry> allApps, Set<String> pinnedSet) {
        Context c = getContext();
        items.clear();
        cardViews.clear();
        gridContainer.removeAllViews();
        items.addAll(allApps);

        titleView.setText(it.minimal.tvlauncher.data.I18n.utilAllApps(c));
        rebuildHints(c);
        subtitleView.setText(it.minimal.tvlauncher.data.I18n.drawerSubtitle(c, allApps.size(), pinnedSet.size()));

        int gap = TvTokens.dp(c, 14);
        int rows = (int) Math.ceil(allApps.size() / (double) COLS);
        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(HORIZONTAL);
            row.setClipChildren(false);
            row.setClipToPadding(false);
            for (int col = 0; col < COLS; col++) {
                int idx = r * COLS + col;
                if (idx < allApps.size()) {
                    AppEntry app = allApps.get(idx);
                    FrameLayout card = createGridCard(c, app, idx, pinnedSet.contains(app.packageName));
                    LayoutParams clp = new LayoutParams(0, TvTokens.dp(c, 82), 1f);
                    clp.rightMargin = col < COLS - 1 ? gap : 0;
                    row.addView(card, clp);
                    cardViews.add(card);
                } else {
                    View spacer = new View(c);
                    LayoutParams spLp = new LayoutParams(0, TvTokens.dp(c, 82), 1f);
                    spLp.rightMargin = col < COLS - 1 ? gap : 0;
                    row.addView(spacer, spLp);
                }
            }
            LayoutParams rlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = TvTokens.dp(c, 10);
            gridContainer.addView(row, rlp);
        }
        setFocusedIndex(Math.min(focusedIndex, Math.max(0, items.size() - 1)));
    }

    private FrameLayout createGridCard(Context c, final AppEntry app, final int idx, boolean pinned) {
        FrameLayout card = new FrameLayout(c);
        card.setFocusable(false);
        card.setFocusableInTouchMode(false);
        // Flat, borderless tile by default — only focused tile lifts into a crisp card
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x00000000);
        bg.setCornerRadius(TvTokens.dpf(c, 14));
        bg.setStroke(0, 0x00000000);
        card.setBackground(bg);
        card.setPadding(TvTokens.dp(c, 14), TvTokens.dp(c, 12), TvTokens.dp(c, 14), TvTokens.dp(c, 12));

        LinearLayout inner = new LinearLayout(c);
        inner.setOrientation(HORIZONTAL);
        inner.setGravity(Gravity.CENTER_VERTICAL);

        // Clean icon tile without nested border box
        ImageView iv = new ImageView(c);
        if (app.icon != null) iv.setImageDrawable(app.icon);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        GradientDrawable ibg = new GradientDrawable();
        ibg.setColor(TvTokens.SURFACE_1);
        ibg.setCornerRadius(TvTokens.dpf(c, 11));
        iv.setBackground(ibg);
        iv.setClipToOutline(true);
        int pad = TvTokens.dp(c, 4);
        iv.setPadding(pad, pad, pad, pad);
        LayoutParams ibLp = new LayoutParams(TvTokens.dp(c, 48), TvTokens.dp(c, 48));
        ibLp.rightMargin = TvTokens.dp(c, 14);
        inner.addView(iv, ibLp);

        LinearLayout info = new LinearLayout(c);
        info.setOrientation(VERTICAL);
        TextView name = new TextView(c);
        name.setText(app.title);
        name.setTextColor(TvTokens.TEXT_PRIMARY);
        name.setTypeface(TvTokens.FONT_MEDIUM);
        name.setTextSize(14.5f);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(name);

        LinearLayout metaRow = new LinearLayout(c);
        metaRow.setOrientation(HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams mrlp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        mrlp.topMargin = TvTokens.dp(c, 2);

        if (pinned) {
            View dot = new View(c);
            GradientDrawable dbg = new GradientDrawable();
            dbg.setShape(GradientDrawable.OVAL);
            dbg.setColor(TvTokens.STATUS_OK);
            dot.setBackground(dbg);
            LayoutParams dlp = new LayoutParams(TvTokens.dp(c, 6), TvTokens.dp(c, 6));
            dlp.rightMargin = TvTokens.dp(c, 6);
            metaRow.addView(dot, dlp);

            TextView pinLbl = new TextView(c);
            pinLbl.setText("Home");
            pinLbl.setTextColor(TvTokens.TEXT_SECONDARY);
            pinLbl.setTypeface(TvTokens.FONT_REGULAR);
            pinLbl.setTextSize(11.5f);
            pinLbl.setSingleLine(true);
            metaRow.addView(pinLbl);
        } else {
            TextView cat = new TextView(c);
            cat.setText(app.category);
            cat.setTextColor(TvTokens.TEXT_TERTIARY);
            cat.setTypeface(TvTokens.FONT_REGULAR);
            cat.setTextSize(11.5f);
            cat.setSingleLine(true);
            metaRow.addView(cat);
        }
        info.addView(metaRow, mrlp);
        inner.addView(info, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        card.addView(inner, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        card.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                setFocusedIndex(idx);
                if (listener != null) listener.onAppSelected(app);
            }
        });
        card.setOnLongClickListener(new OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                setFocusedIndex(idx);
                if (listener != null) listener.onAppOptions(app);
                return true;
            }
        });
        return card;
    }

    public void setFocusedIndex(int index) {
        if (cardViews.isEmpty()) return;
        focusedIndex = Math.max(0, Math.min(index, cardViews.size() - 1));
        Context c = getContext();
        for (int i = 0; i < cardViews.size(); i++) {
            boolean f = i == focusedIndex;
            FrameLayout card = cardViews.get(i);
            GradientDrawable bg = (GradientDrawable) card.getBackground();
            bg.setColor(f ? TvTokens.SURFACE_2 : 0x00000000);
            bg.setStroke(f ? TvTokens.dp(c, 1.5f) : 0, f ? TvTokens.FOCUS_RING : 0x00000000);
            card.animate().scaleX(f ? 1.035f : 1f).scaleY(f ? 1.035f : 1f)
                    .translationY(f ? -TvTokens.dpf(c, 2) : 0f)
                    .setDuration(TvTokens.DURATION_FOCUS).setInterpolator(TvTokens.EASE_TV).start();
            card.setElevation(f ? TvTokens.dpf(c, 10) : 0f);
        }
        final FrameLayout target = cardViews.get(focusedIndex);
        target.post(new Runnable() {
            @Override public void run() {
                View row = (View) target.getParent();
                if (row == null) return;
                int top = row.getTop() - TvTokens.dp(getContext(), 20);
                int bottom = row.getBottom() + TvTokens.dp(getContext(), 28);
                int sy = scrollView.getScrollY();
                int vh = scrollView.getHeight();
                if (top < sy) scrollView.smoothScrollTo(0, Math.max(0, top));
                else if (bottom > sy + vh) scrollView.smoothScrollTo(0, bottom - vh);
            }
        });
    }

    public void moveLeft() {
        if (focusedIndex % COLS != 0) setFocusedIndex(focusedIndex - 1);
    }

    public void moveRight() {
        if ((focusedIndex + 1) % COLS != 0 && focusedIndex + 1 < items.size()) {
            setFocusedIndex(focusedIndex + 1);
        }
    }

    public void moveUp() {
        if (focusedIndex >= COLS) setFocusedIndex(focusedIndex - COLS);
    }

    public void moveDown() {
        if (focusedIndex + COLS < items.size()) setFocusedIndex(focusedIndex + COLS);
    }

    public void hide() {
        if (!open) return;
        open = false;
        animate().cancel();
        animate().alpha(0f).scaleX(1.015f).scaleY(1.015f)
                .setDuration(TvTokens.DURATION_EXIT).setInterpolator(TvTokens.EASE_TV)
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        if (!open) setVisibility(GONE);
                    }
                }).start();
    }
}
