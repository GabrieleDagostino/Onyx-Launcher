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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import it.minimal.tvlauncher.data.AppEntry;
import it.minimal.tvlauncher.data.I18n;
import it.minimal.tvlauncher.data.LauncherPrefs;

/**
 * Fullscreen All Apps Screen — Silent Luxury Titanium redesign:
 *  - Header with back button, title, mono summary, and filter tabs (App / Su Home / Tutte / Sistema)
 *  - 3-column uniform Titanium grid with 56dp icon box, HOME & APK badges
 *  - Empty state when a filter has no matching apps
 *  - Unified bottom keycap hint bar
 */
public final class AllAppsOverlay extends LinearLayout {
    public interface Listener {
        void onAppSelected(AppEntry app);
        void onAppOptions(AppEntry app);
        void onCloseRequested();
    }

    public enum FilterTab {
        APPS, HOME, ALL, SYSTEM
    }

    private static final int COLS = 3;

    private final TextView titleView;
    private final TextView subtitleView;
    private final LinearLayout tabsRow;
    private final ScrollView scrollView;
    private final LinearLayout gridContainer;
    private final LinearLayout emptyStateView;
    private final TextView emptyTitleView;
    private final TextView emptyDescView;
    private final LinearLayout footerHintsRow;

    private final List<LinearLayout> tabViews = new ArrayList<LinearLayout>();
    private final List<FrameLayout> cardViews = new ArrayList<FrameLayout>();
    private final List<AppEntry> allSourceApps = new ArrayList<AppEntry>();
    private final Set<String> pinnedSourceSet = new HashSet<String>();
    private final List<AppEntry> filteredItems = new ArrayList<AppEntry>();

    private FilterTab activeTab = FilterTab.APPS;
    private boolean tabsFocused = false;
    private int tabFocusIndex = 0;
    private int focusedIndex = 0;
    private boolean open = false;
    private final Listener listener;

    public AllAppsOverlay(Context c, final Listener listener) {
        super(c);
        this.listener = listener;
        setOrientation(VERTICAL);
        setBackgroundColor(TvTokens.BG_CANVAS);
        setVisibility(GONE);
        setAlpha(0f);
        setTranslationY(TvTokens.dpf(c, 8));
        setClickable(true);

        int safeX = Math.round(c.getResources().getDisplayMetrics().widthPixels * 0.05f);
        int safeY = Math.round(c.getResources().getDisplayMetrics().heightPixels * 0.04f);

        // 1. Header (Title Row + Filter Tabs)
        LinearLayout header = new LinearLayout(c);
        header.setOrientation(VERTICAL);
        header.setPadding(safeX, safeY, safeX, TvTokens.dp(c, 16));
        header.setBackgroundColor(TvTokens.BG_CANVAS);

        LinearLayout titleRow = new LinearLayout(c);
        titleRow.setOrientation(HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        // Back button
        FrameLayout backBtn = new FrameLayout(c);
        GradientDrawable bbg = new GradientDrawable();
        bbg.setColor(TvTokens.SURFACE_1);
        bbg.setCornerRadius(TvTokens.dpf(c, 10));
        bbg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        backBtn.setBackground(bbg);
        View backIcon = TvIcons.iconView(c, TvIcons.CHEVRON_LEFT, TvTokens.TEXT_SECONDARY, 20);
        FrameLayout.LayoutParams bilp = new FrameLayout.LayoutParams(TvTokens.dp(c, 20), TvTokens.dp(c, 20));
        bilp.gravity = Gravity.CENTER;
        backBtn.addView(backIcon, bilp);
        backBtn.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (listener != null) listener.onCloseRequested();
            }
        });
        LayoutParams backLp = new LayoutParams(TvTokens.dp(c, 42), TvTokens.dp(c, 42));
        backLp.rightMargin = TvTokens.dp(c, 14);
        titleRow.addView(backBtn, backLp);

        titleView = new TextView(c);
        titleView.setText(I18n.utilAllApps(c));
        titleView.setTextColor(TvTokens.TEXT_PRIMARY);
        titleView.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
        titleView.setTextSize(26f);
        titleView.setLetterSpacing(-0.02f);
        titleRow.addView(titleView, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        subtitleView = new TextView(c);
        subtitleView.setTextColor(TvTokens.TEXT_SECONDARY);
        subtitleView.setTypeface(TvTokens.FONT_MONO);
        subtitleView.setTextSize(12f);
        subtitleView.setFontFeatureSettings("tnum");
        titleRow.addView(subtitleView);

        header.addView(titleRow);

        tabsRow = new LinearLayout(c);
        tabsRow.setOrientation(HORIZONTAL);
        tabsRow.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams tlp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        tlp.topMargin = TvTokens.dp(c, 14);
        header.addView(tabsRow, tlp);

        addView(header);

        // Header bottom hairline
        View hdrDivider = new View(c);
        hdrDivider.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        addView(hdrDivider, new LayoutParams(LayoutParams.MATCH_PARENT, TvTokens.dp(c, 1)));

        // 2. Scrollable Grid Content
        scrollView = new ScrollView(c);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setClipToPadding(false);
        scrollView.setClipChildren(false);

        LinearLayout scrollContent = new LinearLayout(c);
        scrollContent.setOrientation(VERTICAL);
        scrollContent.setClipChildren(false);
        scrollContent.setClipToPadding(false);
        scrollContent.setPadding(safeX, TvTokens.dp(c, 22), safeX, TvTokens.dp(c, 32));

        gridContainer = new LinearLayout(c);
        gridContainer.setOrientation(VERTICAL);
        gridContainer.setClipChildren(false);
        gridContainer.setClipToPadding(false);
        scrollContent.addView(gridContainer);

        emptyStateView = new LinearLayout(c);
        emptyStateView.setOrientation(VERTICAL);
        emptyStateView.setVisibility(GONE);
        GradientDrawable ebg = new GradientDrawable();
        ebg.setColor(TvTokens.SURFACE_1);
        ebg.setCornerRadius(TvTokens.dpf(c, 14));
        ebg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        emptyStateView.setBackground(ebg);
        emptyStateView.setPadding(TvTokens.dp(c, 28), TvTokens.dp(c, 24), TvTokens.dp(c, 28), TvTokens.dp(c, 24));

        emptyTitleView = new TextView(c);
        emptyTitleView.setTextColor(TvTokens.TEXT_PRIMARY);
        emptyTitleView.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
        emptyTitleView.setTextSize(17f);
        emptyStateView.addView(emptyTitleView);

        emptyDescView = new TextView(c);
        emptyDescView.setTextColor(TvTokens.TEXT_TERTIARY);
        emptyDescView.setTypeface(TvTokens.FONT_REGULAR);
        emptyDescView.setTextSize(13f);
        LayoutParams edlp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        edlp.topMargin = TvTokens.dp(c, 4);
        emptyStateView.addView(emptyDescView, edlp);
        scrollContent.addView(emptyStateView);

        scrollView.addView(scrollContent);
        addView(scrollView, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        // 3. Unified Bottom Hint Bar
        View ftrDivider = new View(c);
        ftrDivider.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        addView(ftrDivider, new LayoutParams(LayoutParams.MATCH_PARENT, TvTokens.dp(c, 1)));

        LinearLayout footer = new LinearLayout(c);
        footer.setOrientation(HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setBackgroundColor(TvTokens.BG_CANVAS);
        footer.setPadding(safeX, TvTokens.dp(c, 14), safeX, safeY);

        footerHintsRow = new LinearLayout(c);
        footerHintsRow.setOrientation(HORIZONTAL);
        footerHintsRow.setGravity(Gravity.CENTER_VERTICAL);
        rebuildHints(c);
        footer.addView(footerHintsRow, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        TextView brand = new TextView(c);
        brand.setText("Onyx Launcher");
        brand.setTextColor(TvTokens.TEXT_TERTIARY);
        brand.setTypeface(TvTokens.FONT_MONO);
        brand.setTextSize(11.5f);
        brand.setLetterSpacing(0.04f);
        footer.addView(brand);

        addView(footer);
    }

    private void rebuildHints(Context c) {
        footerHintsRow.removeAllViews();
        addKeyHint(c, "OK", I18n.hintOpen(c));
        addKeyHint(c, I18n.hintHoldMenu(c), I18n.hintPinUnpin(c));
        addKeyHint(c, I18n.hintBackKey(c), I18n.hintReturn(c));
    }

    private void addKeyHint(Context c, String key, String label) {
        TextView b = new TextView(c);
        b.setText(key);
        b.setTextColor(TvTokens.TEXT_PRIMARY);
        b.setTypeface(TvTokens.FONT_MONO_MED);
        b.setTextSize(10.5f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_1);
        bg.setCornerRadius(TvTokens.dpf(c, 6));
        bg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_STRONG);
        b.setBackground(bg);
        b.setPadding(TvTokens.dp(c, 8), TvTokens.dp(c, 3), TvTokens.dp(c, 8), TvTokens.dp(c, 3));
        footerHintsRow.addView(b);

        TextView l = new TextView(c);
        l.setText(label);
        l.setTextColor(TvTokens.TEXT_SECONDARY);
        l.setTypeface(TvTokens.FONT_REGULAR);
        l.setTextSize(12f);
        LayoutParams llp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        llp.leftMargin = TvTokens.dp(c, 7);
        llp.rightMargin = TvTokens.dp(c, 20);
        footerHintsRow.addView(l, llp);
    }

    public boolean isOpen() { return open; }
    public boolean isTabsFocused() { return tabsFocused; }

    public AppEntry getFocusedApp() {
        if (tabsFocused) return null;
        return (focusedIndex >= 0 && focusedIndex < filteredItems.size()) ? filteredItems.get(focusedIndex) : null;
    }

    public void show(List<AppEntry> allApps, Set<String> pinnedSet) {
        activeTab = FilterTab.APPS;
        tabFocusIndex = 0;
        tabsFocused = false;
        focusedIndex = 0;
        rebuild(allApps, pinnedSet);
        if (!open) {
            open = true;
            setVisibility(VISIBLE);
            animate().cancel();
            animate().alpha(1f).translationY(0f)
                    .setDuration(220L).setInterpolator(TvTokens.EASE_TV).start();
        }
    }

    public void rebuild(List<AppEntry> allApps, Set<String> pinnedSet) {
        allSourceApps.clear();
        allSourceApps.addAll(allApps);
        pinnedSourceSet.clear();
        pinnedSourceSet.addAll(pinnedSet);

        Context c = getContext();
        titleView.setText(I18n.utilAllApps(c));
        subtitleView.setText(I18n.drawerSubtitle(c, allApps.size(), pinnedSet.size()));
        emptyTitleView.setText(I18n.allAppsEmptyTitle(c));
        emptyDescView.setText(I18n.allAppsEmptyDesc(c));
        rebuildHints(c);
        rebuildTabs(c);
        rebuildGrid(c);
    }

    private int countForTab(FilterTab tab) {
        int count = 0;
        for (AppEntry a : allSourceApps) {
            if (matchesTab(a, tab)) count++;
        }
        return count;
    }

    private boolean matchesTab(AppEntry a, FilterTab tab) {
        switch (tab) {
            case APPS: return !a.isSystem;
            case HOME: return pinnedSourceSet.contains(a.packageName);
            case SYSTEM: return a.isSystem;
            case ALL:
            default: return true;
        }
    }

    private void rebuildTabs(Context c) {
        tabsRow.removeAllViews();
        tabViews.clear();
        FilterTab[] tabs = FilterTab.values();
        String[] labels = {I18n.tabApps(c), I18n.tabHome(c), I18n.tabAll(c), I18n.tabSystem(c)};

        for (int i = 0; i < tabs.length; i++) {
            final FilterTab tab = tabs[i];
            final int idx = i;
            LinearLayout pill = new LinearLayout(c);
            pill.setOrientation(HORIZONTAL);
            pill.setGravity(Gravity.CENTER_VERTICAL);
            pill.setPadding(TvTokens.dp(c, 16), 0, TvTokens.dp(c, 16), 0);

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(TvTokens.dpf(c, 10));
            pill.setBackground(bg);

            TextView lbl = new TextView(c);
            lbl.setText(labels[i]);
            lbl.setTypeface(TvTokens.FONT_MEDIUM);
            lbl.setTextSize(14f);
            pill.addView(lbl);

            TextView cnt = new TextView(c);
            cnt.setText(String.valueOf(countForTab(tab)));
            cnt.setTypeface(TvTokens.FONT_MONO);
            cnt.setTextSize(11.5f);
            cnt.setFontFeatureSettings("tnum");
            LayoutParams clp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            clp.leftMargin = TvTokens.dp(c, 8);
            pill.addView(cnt, clp);

            pill.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    activeTab = tab;
                    tabFocusIndex = idx;
                    tabsFocused = false;
                    focusedIndex = 0;
                    rebuildTabs(getContext());
                    rebuildGrid(getContext());
                }
            });

            LayoutParams plp = new LayoutParams(LayoutParams.WRAP_CONTENT, TvTokens.dp(c, 42));
            if (i < tabs.length - 1) plp.rightMargin = TvTokens.dp(c, 8);
            tabsRow.addView(pill, plp);
            tabViews.add(pill);
        }
        updateTabVisuals();
    }

    private void updateTabVisuals() {
        Context c = getContext();
        FilterTab[] tabs = FilterTab.values();
        for (int i = 0; i < tabViews.size(); i++) {
            boolean selected = tabs[i] == activeTab;
            boolean focused = tabsFocused && i == tabFocusIndex;
            LinearLayout pill = tabViews.get(i);
            GradientDrawable bg = (GradientDrawable) pill.getBackground();
            if (focused) {
                bg.setColor(TvTokens.SURFACE_3);
                bg.setStroke(TvTokens.dp(c, 1.8f), TvTokens.FOCUS_RING);
            } else if (selected) {
                bg.setColor(TvTokens.SURFACE_2);
                bg.setStroke(TvTokens.dp(c, 1f), TvTokens.BORDER_STRONG);
            } else {
                bg.setColor(TvTokens.SURFACE_1);
                bg.setStroke(TvTokens.dp(c, 1f), TvTokens.BORDER_HAIRLINE);
            }
            TextView lbl = (TextView) pill.getChildAt(0);
            TextView cnt = (TextView) pill.getChildAt(1);
            lbl.setTextColor(focused || selected ? TvTokens.TEXT_PRIMARY : TvTokens.TEXT_SECONDARY);
            cnt.setTextColor(focused || selected ? TvTokens.TEXT_SECONDARY : TvTokens.TEXT_TERTIARY);
        }
    }

    private void rebuildGrid(Context c) {
        filteredItems.clear();
        cardViews.clear();
        gridContainer.removeAllViews();

        for (AppEntry a : allSourceApps) {
            if (matchesTab(a, activeTab)) {
                filteredItems.add(a);
            }
        }

        if (filteredItems.isEmpty()) {
            gridContainer.setVisibility(GONE);
            emptyStateView.setVisibility(VISIBLE);
            tabsFocused = true;
            updateTabVisuals();
            return;
        }

        gridContainer.setVisibility(VISIBLE);
        emptyStateView.setVisibility(GONE);

        boolean showApkBadges = LauncherPrefs.isShowApkBadges(c);
        int gap = TvTokens.dp(c, 16);
        int rows = (int) Math.ceil(filteredItems.size() / (double) COLS);

        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(HORIZONTAL);
            row.setClipChildren(false);
            row.setClipToPadding(false);
            for (int col = 0; col < COLS; col++) {
                int idx = r * COLS + col;
                if (idx < filteredItems.size()) {
                    AppEntry app = filteredItems.get(idx);
                    boolean pinned = pinnedSourceSet.contains(app.packageName);
                    FrameLayout card = createGridCard(c, app, idx, pinned, showApkBadges);
                    LayoutParams clp = new LayoutParams(0, TvTokens.dp(c, 90), 1f);
                    clp.rightMargin = col < COLS - 1 ? gap : 0;
                    row.addView(card, clp);
                    cardViews.add(card);
                } else {
                    View spacer = new View(c);
                    LayoutParams spLp = new LayoutParams(0, TvTokens.dp(c, 90), 1f);
                    spLp.rightMargin = col < COLS - 1 ? gap : 0;
                    row.addView(spacer, spLp);
                }
            }
            LayoutParams rlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = TvTokens.dp(c, 16);
            gridContainer.addView(row, rlp);
        }

        focusedIndex = Math.max(0, Math.min(focusedIndex, filteredItems.size() - 1));
        updateFocusVisuals();
    }

    private FrameLayout createGridCard(Context c, final AppEntry app, final int idx, boolean pinned, boolean showApkBadges) {
        FrameLayout card = new FrameLayout(c);
        card.setFocusable(false);
        card.setFocusableInTouchMode(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_1);
        bg.setCornerRadius(TvTokens.dpf(c, 10));
        bg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        card.setBackground(bg);
        card.setPadding(TvTokens.dp(c, 16), TvTokens.dp(c, 14), TvTokens.dp(c, 16), TvTokens.dp(c, 14));

        LinearLayout inner = new LinearLayout(c);
        inner.setOrientation(HORIZONTAL);
        inner.setGravity(Gravity.CENTER_VERTICAL);

        // 56dp Icon Box
        FrameLayout iconWrap = new FrameLayout(c);
        GradientDrawable ibg = new GradientDrawable();
        ibg.setColor(TvTokens.SURFACE_2);
        ibg.setCornerRadius(TvTokens.dpf(c, 10));
        ibg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_HAIRLINE);
        iconWrap.setBackground(ibg);
        iconWrap.setClipToOutline(true);

        ImageView iv = new ImageView(c);
        if (app.icon != null) iv.setImageDrawable(app.icon);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int ipad = TvTokens.dp(c, 6);
        iv.setPadding(ipad, ipad, ipad, ipad);
        iconWrap.addView(iv, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LayoutParams ibLp = new LayoutParams(TvTokens.dp(c, 54), TvTokens.dp(c, 54));
        ibLp.rightMargin = TvTokens.dp(c, 14);
        inner.addView(iconWrap, ibLp);

        LinearLayout info = new LinearLayout(c);
        info.setOrientation(VERTICAL);

        TextView name = new TextView(c);
        name.setText(app.title);
        name.setTextColor(TvTokens.TEXT_PRIMARY);
        name.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
        name.setTextSize(15.5f);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(name);

        LinearLayout metaRow = new LinearLayout(c);
        metaRow.setOrientation(HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams mrlp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        mrlp.topMargin = TvTokens.dp(c, 4);

        TextView cat = new TextView(c);
        cat.setText(app.category);
        cat.setTextColor(TvTokens.TEXT_TERTIARY);
        cat.setTypeface(TvTokens.FONT_REGULAR);
        cat.setTextSize(12f);
        cat.setSingleLine(true);
        metaRow.addView(cat);

        if (pinned) {
            TextView homeBadge = makeBadge(c, I18n.badgeHome(c), TvTokens.STATUS_OK, TvTokens.STATUS_OK_BG, TvTokens.STATUS_OK_BORDER);
            LayoutParams hblp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            hblp.leftMargin = TvTokens.dp(c, 8);
            metaRow.addView(homeBadge, hblp);
        }

        if (app.banner == null && showApkBadges) {
            TextView apkBadge = makeBadge(c, I18n.badgeApk(c), TvTokens.TEXT_SECONDARY, TvTokens.SURFACE_2, TvTokens.BORDER_STRONG);
            LayoutParams ablp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            ablp.leftMargin = TvTokens.dp(c, 6);
            metaRow.addView(apkBadge, ablp);
        }

        info.addView(metaRow, mrlp);
        inner.addView(info, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        card.addView(inner, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        card.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                tabsFocused = false;
                focusedIndex = idx;
                updateFocusVisuals();
                if (listener != null) listener.onAppSelected(app);
            }
        });
        card.setOnLongClickListener(new OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                tabsFocused = false;
                focusedIndex = idx;
                updateFocusVisuals();
                if (listener != null) listener.onAppOptions(app);
                return true;
            }
        });
        return card;
    }

    private TextView makeBadge(Context c, String text, int fg, int bgCol, int borderCol) {
        TextView b = new TextView(c);
        b.setText(text);
        b.setTextColor(fg);
        b.setTypeface(TvTokens.FONT_MONO_MED);
        b.setTextSize(9.5f);
        b.setLetterSpacing(0.05f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgCol);
        bg.setCornerRadius(TvTokens.dpf(c, 5));
        bg.setStroke(TvTokens.dp(c, 1), borderCol);
        b.setBackground(bg);
        b.setPadding(TvTokens.dp(c, 6), TvTokens.dp(c, 1), TvTokens.dp(c, 6), TvTokens.dp(c, 1));
        return b;
    }

    private void updateFocusVisuals() {
        updateTabVisuals();
        Context c = getContext();
        for (int i = 0; i < cardViews.size(); i++) {
            boolean f = !tabsFocused && i == focusedIndex;
            FrameLayout card = cardViews.get(i);
            GradientDrawable bg = (GradientDrawable) card.getBackground();
            bg.setColor(f ? TvTokens.SURFACE_3 : TvTokens.SURFACE_1);
            bg.setStroke(TvTokens.dp(c, f ? 1.8f : 1f), f ? TvTokens.FOCUS_RING : TvTokens.BORDER_HAIRLINE);
            card.animate().scaleX(f ? 1.015f : 1f).scaleY(f ? 1.015f : 1f)
                    .setDuration(TvTokens.DURATION_FOCUS).setInterpolator(TvTokens.EASE_TV).start();
        }
        if (!tabsFocused && focusedIndex >= 0 && focusedIndex < cardViews.size()) {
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
    }

    public void setFocusedIndex(int index) {
        if (cardViews.isEmpty()) return;
        tabsFocused = false;
        focusedIndex = Math.max(0, Math.min(index, cardViews.size() - 1));
        updateFocusVisuals();
    }

    public void moveLeft() {
        if (tabsFocused) {
            if (tabFocusIndex > 0) {
                tabFocusIndex--;
                activeTab = FilterTab.values()[tabFocusIndex];
                focusedIndex = 0;
                rebuildTabs(getContext());
                rebuildGrid(getContext());
            }
            return;
        }
        if (focusedIndex % COLS != 0) setFocusedIndex(focusedIndex - 1);
    }

    public void moveRight() {
        if (tabsFocused) {
            FilterTab[] tabs = FilterTab.values();
            if (tabFocusIndex < tabs.length - 1) {
                tabFocusIndex++;
                activeTab = tabs[tabFocusIndex];
                focusedIndex = 0;
                rebuildTabs(getContext());
                rebuildGrid(getContext());
            }
            return;
        }
        if ((focusedIndex + 1) % COLS != 0 && focusedIndex + 1 < filteredItems.size()) {
            setFocusedIndex(focusedIndex + 1);
        }
    }

    public void moveUp() {
        if (tabsFocused) return;
        if (focusedIndex >= COLS) {
            setFocusedIndex(focusedIndex - COLS);
        } else {
            tabsFocused = true;
            updateFocusVisuals();
        }
    }

    public void moveDown() {
        if (tabsFocused) {
            if (!filteredItems.isEmpty()) {
                tabsFocused = false;
                focusedIndex = Math.min(focusedIndex, filteredItems.size() - 1);
                updateFocusVisuals();
            }
            return;
        }
        if (focusedIndex + COLS < filteredItems.size()) {
            setFocusedIndex(focusedIndex + COLS);
        } else if (focusedIndex < filteredItems.size() - 1 && (focusedIndex / COLS) < ((filteredItems.size() - 1) / COLS)) {
            setFocusedIndex(filteredItems.size() - 1);
        }
    }

    public boolean activateTabIfFocused() {
        if (tabsFocused) {
            activeTab = FilterTab.values()[tabFocusIndex];
            if (!filteredItems.isEmpty()) {
                tabsFocused = false;
                focusedIndex = 0;
            }
            rebuildTabs(getContext());
            rebuildGrid(getContext());
            return true;
        }
        return false;
    }

    public void hide() {
        if (!open) return;
        open = false;
        animate().cancel();
        animate().alpha(0f).translationY(TvTokens.dpf(getContext(), 8))
                .setDuration(TvTokens.DURATION_EXIT).setInterpolator(TvTokens.EASE_EXIT)
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        if (!open) setVisibility(GONE);
                    }
                }).start();
    }
}
