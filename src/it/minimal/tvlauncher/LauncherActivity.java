package it.minimal.tvlauncher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import it.minimal.tvlauncher.data.AppEntry;
import it.minimal.tvlauncher.data.AppRepository;
import it.minimal.tvlauncher.data.I18n;
import it.minimal.tvlauncher.data.LauncherPrefs;
import it.minimal.tvlauncher.data.PlatformDetector;
import it.minimal.tvlauncher.data.TvInputsHelper;
import it.minimal.tvlauncher.redirect.AndroidTvHomeSetup;
import it.minimal.tvlauncher.redirect.FastHome;
import it.minimal.tvlauncher.redirect.RedirectService;
import it.minimal.tvlauncher.redirect.Repair;
import it.minimal.tvlauncher.ui.AllAppsOverlay;
import it.minimal.tvlauncher.ui.AmbientBackdropView;
import it.minimal.tvlauncher.ui.AppCardView;
import it.minimal.tvlauncher.ui.SheetDialog;
import it.minimal.tvlauncher.ui.SplashOverlay;
import it.minimal.tvlauncher.ui.ToastPill;
import it.minimal.tvlauncher.ui.TvIcons;
import it.minimal.tvlauncher.ui.TvTokens;
import it.minimal.tvlauncher.ui.UtilityPillView;

/**
 * Onyx Launcher — Main 10-Foot Launcher Activity.
 * "Silent Luxury Titanium" (Apple tvOS meets Uber Base) design system:
 *  - Bundled Manrope / DM Sans / IBM Plex Mono typography
 *  - Dual-layer GPU ambient radial light beam (24%, 26%) + matte vignette
 *  - Top-left status pill: dot + Wi-Fi icon + divider + Greeting | Category
 *  - Top-right clock block (stacked time/date) + OX Profile/Settings pill
 *  - Hero readout with eyebrow pill, display title, meta, and tabular position counter (01 / 06)
 *  - 16:9 Titanium cards with double focus ring, footer below card, and long-press progress bar
 *  - Animated cold-start splash screen ("Onyx Launcher")
 */
public class LauncherActivity extends Activity {

    private enum Plane {
        HEADER, HERO_RAIL, UTILITY_ROW,
        ALL_APPS_MODAL, CONTEXT_MENU, APP_INFO, INPUTS_MODAL, QUICK_SETTINGS, ROOM_PICKER, COFFEE_QR
    }

    private static final String[] SLEEP_OPTIONS = {"Spento", "30 min", "60 min", "120 min"};
    private static boolean splashPlayedThisProcess;

    private final Handler handler = new Handler(Looper.getMainLooper());

    // Data
    private List<AppEntry> allApps = new ArrayList<AppEntry>();
    private final Map<String, AppEntry> appsByPkg = new HashMap<String, AppEntry>();
    private List<String> pinnedPackages = new ArrayList<String>();
    private List<TvInputsHelper.InputItem> hdmiInputs = new ArrayList<TvInputsHelper.InputItem>();

    // State
    private Plane currentPlane = Plane.HERO_RAIL;
    private Plane originPlane = Plane.HERO_RAIL;
    private int heroIndex;
    private int utilityIndex;
    private int coffeeReturnIdx = -1;
    private boolean isMoving;
    private List<String> moveOriginalOrder;
    private AppEntry activeApp;
    private Plane contextSource = Plane.HERO_RAIL;
    private boolean longPressFired;
    private boolean centerDownOnApp;
    private int cardWidthPx;
    private int cardHeightPx;
    private int railGapPx;

    // Views
    private AmbientBackdropView backdrop;
    private View overscanGuide;
    private View nightDimmer;
    private View wifiDot;
    private View wifiIconView;
    private TextView wifiTextView;
    private TextView contextLabelView;
    private TextView clockView;
    private TextView dateView;
    private LinearLayout brandHeaderGroup;
    private TextView profLabelView;
    private TextView readoutBadgeView;
    private TextView readoutCategoryView;
    private TextView focusedTitleView;
    private TextView focusedMetaView;
    private TextView positionView;
    private TextView movePillView;
    private FrameLayout railViewport;
    private LinearLayout railTrack;
    private final List<AppCardView> railCards = new ArrayList<AppCardView>();
    private final List<UtilityPillView> utilityPills = new ArrayList<UtilityPillView>();
    private UtilityPillView allAppsPill;
    private UtilityPillView inputsPill;
    private UtilityPillView settingsPill;
    private UtilityPillView quickInfoPill;
    private TextView utilOverlineView;
    private LinearLayout footerHintsRow;
    private AllAppsOverlay allAppsOverlay;
    private SheetDialog sheetDialog;
    private ToastPill toast;
    private SplashOverlay splashOverlay;

    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            // Make sure cold-start clock text updates right before rendering
        updateClockAndStatus();
        clockView.requestLayout();
            handler.postDelayed(this, 15000);
        }
    };

    private final Runnable longPressTask = new Runnable() {
        @Override public void run() {
            clearHoldingBars();
            if (!isMoving && (currentPlane == Plane.HERO_RAIL || currentPlane == Plane.ALL_APPS_MODAL)) {
                longPressFired = true;
                openContextMenu();
            }
        }
    };

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            reloadApps();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TvTokens.initFonts(this);
        buildUi();
        reloadApps();
        applyVisualPrefs();

        IntentFilter pf = new IntentFilter();
        pf.addAction(Intent.ACTION_PACKAGE_ADDED);
        pf.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pf.addAction(Intent.ACTION_PACKAGE_REPLACED);
        pf.addDataScheme("package");
        registerReceiver(packageReceiver, pf);

        // Cold-start animated splash screen (once per process start)
        if (!splashPlayedThisProcess) {
            splashPlayedThisProcess = true;
            splashOverlay.setVisibility(View.VISIBLE);
            splashOverlay.play(new Runnable() {
                @Override public void run() {
                    getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(TvTokens.BG_CANVAS));
                    if (!LauncherPrefs.isOnboardingDone(LauncherActivity.this)) {
                        startActivity(new Intent(LauncherActivity.this, SetupActivity.class));
                    }
                }
            });
        } else {
            getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(TvTokens.BG_CANVAS));
            if (!LauncherPrefs.isOnboardingDone(this)) {
                startActivity(new Intent(this, SetupActivity.class));
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Make sure cold-start clock text updates right before rendering
        updateClockAndStatus();
        clockView.requestLayout();
        applyVisualPrefs();
        hdmiInputs = TvInputsHelper.loadInputs(this);
        updateInputsPillMeta();
        handler.removeCallbacks(clockTick);
        handler.post(clockTick);

        if (!getPinnedEntries().isEmpty() && !isMoving && !sheetDialog.isOpen() && !allAppsOverlay.isOpen()) {
            updateFocus(Plane.HERO_RAIL, Math.min(heroIndex, getPinnedEntries().size() - 1));
        }

        if (PlatformDetector.isFireOs(this)) {
            if (Repair.allowed(this)) Repair.ensureServiceOn(this);
            FastHome.ensure(this, "launcher resumed");
        }
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(clockTick);
        handler.removeCallbacks(longPressTask);
        clearHoldingBars();
        centerDownOnApp = false;
        longPressFired = false;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        try { unregisterReceiver(packageReceiver); } catch (Exception ignored) {}
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (isMoving) cancelMoveMode();
        if (sheetDialog.isOpen()) sheetDialog.hide();
        if (allAppsOverlay.isOpen()) allAppsOverlay.hide();
        if (!getPinnedEntries().isEmpty()) {
            updateFocus(Plane.HERO_RAIL, heroIndex);
        }
    }

    // ----------------------------------------------------------
    // Build UI matching new Obsidian TV / Silent Luxury Titanium design
    // ----------------------------------------------------------
    private void buildUi() {
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int safeX = Math.round(screenW * 0.05f);
        int safeY = Math.round(screenH * 0.04f);

        cardWidthPx = Math.max(TvTokens.dp(this, 200), Math.round(screenW * 0.195f));
        cardHeightPx = Math.round(cardWidthPx * 9f / 16f);
        railGapPx = TvTokens.dp(this, 20);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(TvTokens.BG_CANVAS);

        // Dual-layer ambient radial light + vignette (glow enabled only when Colorful Theme is ON)
        backdrop = new AmbientBackdropView(this);
        backdrop.setGlowEnabled(LauncherPrefs.isColorfulTheme(this));
        root.addView(backdrop, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Optional TV Overscan Safe-Area Calibration Guide
        overscanGuide = new View(this);
        GradientDrawable ogBg = new GradientDrawable();
        ogBg.setColor(0x00000000);
        ogBg.setCornerRadius(TvTokens.dpf(this, 4));
        ogBg.setStroke(TvTokens.dp(this, 1), 0x57E4ECF5, TvTokens.dpf(this, 6), TvTokens.dpf(this, 5));
        overscanGuide.setBackground(ogBg);
        overscanGuide.setVisibility(View.GONE);
        overscanGuide.setClickable(false);
        overscanGuide.setFocusable(false);
        FrameLayout.LayoutParams ogLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        ogLp.setMargins(safeX, safeY, safeX, safeY);
        root.addView(overscanGuide, ogLp);

        // Main safe-area shell
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(safeX, safeY, safeX, safeY);
        shell.setClipChildren(false);
        shell.setClipToPadding(false);

        // 1. Top Bar (Left status/wifi/greeting pill, Right clock + OX settings pill)
        shell.addView(buildTopBar());

        View topSpacer = new View(this);
        shell.addView(topSpacer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // 2. Hero Readout + Primary Pinned Rail
        shell.addView(buildHeroStage());

        // 3. Secondary Row: Compact Utility Shelf with overline
        LinearLayout utilSection = buildUtilitySection();
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = TvTokens.dp(this, 24);
        shell.addView(utilSection, ulp);

        // 4. Subtle Footer D-Pad Legend
        LinearLayout footer = buildFooterHints();
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = TvTokens.dp(this, 20);
        shell.addView(footer, flp);

        root.addView(shell, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // All Apps Fullscreen Drawer
        allAppsOverlay = new AllAppsOverlay(this, new AllAppsOverlay.Listener() {
            @Override public void onAppSelected(AppEntry app) {
                allAppsOverlay.hide();
                launchAppEntry(app);
            }
            @Override public void onAppOptions(AppEntry app) {
                activeApp = app;
                contextSource = Plane.ALL_APPS_MODAL;
                originPlane = Plane.ALL_APPS_MODAL;
                openContextMenu();
            }
            @Override public void onCloseRequested() {
                closeAllAppsDrawer();
            }
        });
        root.addView(allAppsOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Modal Sheets (Launcher Settings, Context Menu, App Info, Inputs/HDMI)
        sheetDialog = new SheetDialog(this);
        sheetDialog.setOnDismissListener(new Runnable() {
            @Override public void run() { closeActiveSheet(); }
        });
        root.addView(sheetDialog, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Toast Pill
        toast = new ToastPill(this);
        root.addView(toast, toast.createLayoutParams(this));

        // Night Dimmer Overlay
        nightDimmer = new View(this);
        nightDimmer.setBackgroundColor(0xFF000000);
        nightDimmer.setAlpha(0f);
        nightDimmer.setClickable(false);
        nightDimmer.setFocusable(false);
        root.addView(nightDimmer, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Cold-start Animated Splash Overlay ("Onyx Launcher")
        splashOverlay = new SplashOverlay(this);
        splashOverlay.setVisibility(View.GONE);
        root.addView(splashOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        setContentView(root);
    }

    private LinearLayout buildTopBar() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setClipChildren(false);

        // TOP-LEFT: O x brand mark | Room · Section (clickable to open Settings)
        brandHeaderGroup = new LinearLayout(this);
        brandHeaderGroup.setOrientation(LinearLayout.HORIZONTAL);
        brandHeaderGroup.setGravity(Gravity.CENTER_VERTICAL);
        brandHeaderGroup.setPadding(TvTokens.dp(this, 8), TvTokens.dp(this, 6), TvTokens.dp(this, 14), TvTokens.dp(this, 6));
        GradientDrawable bhBg = new GradientDrawable();
        bhBg.setColor(0x00000000);
        bhBg.setCornerRadius(TvTokens.dpf(this, 10));
        bhBg.setStroke(TvTokens.dp(this, 1), 0x00000000);
        brandHeaderGroup.setBackground(bhBg);

        ImageView brandMark = new ImageView(this);
        brandMark.setImageResource(R.drawable.ic_launcher_foreground);
        brandMark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams bmLp = new LinearLayout.LayoutParams(TvTokens.dp(this, 42), TvTokens.dp(this, 26));
        bmLp.rightMargin = TvTokens.dp(this, 14);
        brandHeaderGroup.addView(brandMark, bmLp);

        View divider = new View(this);
        divider.setBackgroundColor(TvTokens.DIVIDER_MARK);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(TvTokens.dp(this, 1), TvTokens.dp(this, 20));
        divLp.rightMargin = TvTokens.dp(this, 14);
        brandHeaderGroup.addView(divider, divLp);

        profLabelView = new TextView(this);
        profLabelView.setText(I18n.currentRoomDisplay(this));
        profLabelView.setTextColor(TvTokens.TEXT_PRIMARY);
        profLabelView.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
        profLabelView.setTextSize(15.5f);
        profLabelView.setIncludeFontPadding(false);
        brandHeaderGroup.addView(profLabelView);

        TextView sep = new TextView(this);
        sep.setText("·");
        sep.setTextColor(TvTokens.TEXT_TERTIARY);
        sep.setTextSize(16f);
        sep.setPadding(TvTokens.dp(this, 10), 0, TvTokens.dp(this, 10), 0);
        brandHeaderGroup.addView(sep);

        contextLabelView = new TextView(this);
        contextLabelView.setText(I18n.ctxFavorites(this));
        contextLabelView.setTextColor(TvTokens.TEXT_SECONDARY);
        contextLabelView.setTypeface(TvTokens.FONT_REGULAR);
        contextLabelView.setTextSize(15.5f);
        contextLabelView.setIncludeFontPadding(false);
        brandHeaderGroup.addView(contextLabelView);

        brandHeaderGroup.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                updateFocus(Plane.HEADER, 0);
                openQuickSettingsSheet();
            }
        });
        header.addView(brandHeaderGroup, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // Spacer
        header.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        // TOP-RIGHT: Wi-Fi icon + dot + mono status | stacked mono Clock/Date
        LinearLayout rightGroup = new LinearLayout(this);
        rightGroup.setOrientation(LinearLayout.HORIZONTAL);
        rightGroup.setGravity(Gravity.CENTER_VERTICAL);
        rightGroup.setClipChildren(false);

        LinearLayout wifiBlock = new LinearLayout(this);
        wifiBlock.setOrientation(LinearLayout.HORIZONTAL);
        wifiBlock.setGravity(Gravity.CENTER_VERTICAL);

        wifiIconView = TvIcons.iconView(this, TvIcons.WIFI, TvTokens.TEXT_SECONDARY, 17);
        LinearLayout.LayoutParams wilp = (LinearLayout.LayoutParams) wifiIconView.getLayoutParams();
        wilp.rightMargin = TvTokens.dp(this, 8);
        wifiBlock.addView(wifiIconView, wilp);

        wifiDot = new View(this);
        GradientDrawable wdbg = new GradientDrawable();
        wdbg.setShape(GradientDrawable.OVAL);
        wdbg.setColor(TvTokens.STATUS_OK);
        wifiDot.setBackground(wdbg);
        LinearLayout.LayoutParams wdlp = new LinearLayout.LayoutParams(TvTokens.dp(this, 7), TvTokens.dp(this, 7));
        wdlp.rightMargin = TvTokens.dp(this, 7);
        wifiBlock.addView(wifiDot, wdlp);

        wifiTextView = new TextView(this);
        wifiTextView.setText(I18n.wifiOn(this));
        wifiTextView.setTextColor(TvTokens.TEXT_SECONDARY);
        wifiTextView.setTypeface(TvTokens.FONT_MONO);
        wifiTextView.setTextSize(12.5f);
        wifiTextView.setIncludeFontPadding(false);
        wifiBlock.addView(wifiTextView);

        rightGroup.addView(wifiBlock);

        View divider2 = new View(this);
        divider2.setBackgroundColor(TvTokens.DIVIDER_MARK);
        LinearLayout.LayoutParams div2Lp = new LinearLayout.LayoutParams(TvTokens.dp(this, 1), TvTokens.dp(this, 24));
        div2Lp.leftMargin = TvTokens.dp(this, 18);
        div2Lp.rightMargin = TvTokens.dp(this, 18);
        rightGroup.addView(divider2, div2Lp);

        LinearLayout clockBlock = new LinearLayout(this);
        clockBlock.setOrientation(LinearLayout.VERTICAL);
        clockBlock.setGravity(Gravity.END);

        clockView = new TextView(this);
        clockView.setTextColor(TvTokens.TEXT_PRIMARY);
        clockView.setTypeface(TvTokens.FONT_MONO_SEMI);
        clockView.setTextSize(24f);
        clockView.setSingleLine(true);
        clockView.setGravity(Gravity.END);
        clockView.setMinWidth(TvTokens.dp(this, 92));
        clockView.setLetterSpacing(0f);
        clockView.setFontFeatureSettings("tnum");
        clockView.setIncludeFontPadding(false);
        clockBlock.addView(clockView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        dateView = new TextView(this);
        dateView.setTextColor(TvTokens.TEXT_SECONDARY);
        dateView.setTypeface(TvTokens.FONT_MONO);
        dateView.setTextSize(11.5f);
        dateView.setFontFeatureSettings("tnum");
        dateView.setIncludeFontPadding(false);
        LinearLayout.LayoutParams dtlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dtlp.topMargin = TvTokens.dp(this, 3);
        clockBlock.addView(dateView, dtlp);

        rightGroup.addView(clockBlock);
        header.addView(rightGroup);
        return header;
    }

    private LinearLayout buildHeroStage() {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setClipChildren(false);
        section.setClipToPadding(false);

        // Focused App Readout Row (Identity left, Position counter right)
        LinearLayout readout = new LinearLayout(this);
        readout.setOrientation(LinearLayout.HORIZONTAL);
        readout.setGravity(Gravity.BOTTOM);

        LinearLayout identity = new LinearLayout(this);
        identity.setOrientation(LinearLayout.VERTICAL);

        // Hero Eyebrow Row (uppercase mono category + optional APK badge)
        LinearLayout eyebrowRow = new LinearLayout(this);
        eyebrowRow.setOrientation(LinearLayout.HORIZONTAL);
        eyebrowRow.setGravity(Gravity.CENTER_VERTICAL);

        readoutCategoryView = new TextView(this);
        readoutCategoryView.setTextColor(TvTokens.TEXT_TERTIARY);
        readoutCategoryView.setTypeface(TvTokens.FONT_MONO_MED);
        readoutCategoryView.setTextSize(11.5f);
        readoutCategoryView.setLetterSpacing(0.08f);
        readoutCategoryView.setAllCaps(true);
        eyebrowRow.addView(readoutCategoryView);

        readoutBadgeView = new TextView(this);
        readoutBadgeView.setText(I18n.badgeApk(this));
        readoutBadgeView.setTextColor(TvTokens.TEXT_SECONDARY);
        readoutBadgeView.setTypeface(TvTokens.FONT_MONO_MED);
        readoutBadgeView.setTextSize(10f);
        readoutBadgeView.setLetterSpacing(0.05f);
        GradientDrawable rbBg = new GradientDrawable();
        rbBg.setColor(TvTokens.SURFACE_2);
        rbBg.setCornerRadius(TvTokens.dpf(this, 5));
        rbBg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_STRONG);
        readoutBadgeView.setBackground(rbBg);
        readoutBadgeView.setPadding(TvTokens.dp(this, 7), TvTokens.dp(this, 1), TvTokens.dp(this, 7), TvTokens.dp(this, 1));
        readoutBadgeView.setVisibility(View.GONE);
        LinearLayout.LayoutParams rblp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rblp.leftMargin = TvTokens.dp(this, 10);
        eyebrowRow.addView(readoutBadgeView, rblp);
        identity.addView(eyebrowRow);

        // Hero Display Title (Manrope Bold) + Move Pill
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        trlp.topMargin = TvTokens.dp(this, 4);

        focusedTitleView = new TextView(this);
        focusedTitleView.setTextColor(TvTokens.TEXT_PRIMARY);
        focusedTitleView.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
        focusedTitleView.setTextSize(38);
        focusedTitleView.setLetterSpacing(-0.025f);
        focusedTitleView.setIncludeFontPadding(false);
        focusedTitleView.setSingleLine(true);
        titleRow.addView(focusedTitleView);

        movePillView = new TextView(this);
        movePillView.setText(I18n.moveBadge(this));
        movePillView.setTextSize(10f);
        movePillView.setTypeface(TvTokens.FONT_MONO_SEMI);
        movePillView.setLetterSpacing(0.06f);
        movePillView.setTextColor(TvTokens.TEXT_INVERSE);
        GradientDrawable mpbg = new GradientDrawable();
        mpbg.setColor(TvTokens.ACCENT);
        mpbg.setCornerRadius(TvTokens.dpf(this, 999));
        movePillView.setBackground(mpbg);
        movePillView.setPadding(TvTokens.dp(this, 10), TvTokens.dp(this, 3), TvTokens.dp(this, 10), TvTokens.dp(this, 3));
        movePillView.setVisibility(View.GONE);
        LinearLayout.LayoutParams mplp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mplp.leftMargin = TvTokens.dp(this, 14);
        titleRow.addView(movePillView, mplp);
        identity.addView(titleRow, trlp);

        // Meta line
        focusedMetaView = new TextView(this);
        focusedMetaView.setTextColor(TvTokens.TEXT_SECONDARY);
        focusedMetaView.setTypeface(TvTokens.FONT_REGULAR);
        focusedMetaView.setTextSize(13.5f);
        focusedMetaView.setSingleLine(true);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = TvTokens.dp(this, 6);
        identity.addView(focusedMetaView, mlp);

        readout.addView(identity, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        // Position counter removed per user request
        positionView = new TextView(this);
        positionView.setVisibility(View.GONE);

        section.addView(readout);

        // Horizontal Pinned Apps Rail
        railViewport = new FrameLayout(this);
        railViewport.setClipChildren(false);
        railViewport.setClipToPadding(false);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, cardHeightPx + TvTokens.dp(this, 56));
        vlp.topMargin = TvTokens.dp(this, 18);

        railTrack = new LinearLayout(this);
        railTrack.setOrientation(LinearLayout.HORIZONTAL);
        railTrack.setGravity(Gravity.CENTER_VERTICAL);
        railTrack.setClipChildren(false);
        railTrack.setClipToPadding(false);
        railViewport.addView(railTrack, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.MATCH_PARENT));

        section.addView(railViewport, vlp);
        return section;
    }

    private LinearLayout buildUtilitySection() {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setClipChildren(false);

        utilOverlineView = new TextView(this);
        utilOverlineView.setText(I18n.sectionSystemLibrary(this));
        utilOverlineView.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
        utilOverlineView.setTextSize(11f);
        utilOverlineView.setLetterSpacing(0.11f);
        utilOverlineView.setTextColor(TvTokens.TEXT_TERTIARY);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        olp.bottomMargin = TvTokens.dp(this, 12);
        section.addView(utilOverlineView, olp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);

        int gap = TvTokens.dp(this, 12);

        allAppsPill = new UtilityPillView(this, TvIcons.GRID, I18n.utilAllApps(this), "0");
        allAppsPill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                updateFocus(Plane.UTILITY_ROW, 0);
                openAllAppsDrawer();
            }
        });
        LinearLayout.LayoutParams p0 = (LinearLayout.LayoutParams) allAppsPill.getLayoutParams();
        p0.rightMargin = gap;
        row.addView(allAppsPill, p0);
        utilityPills.add(allAppsPill);

        inputsPill = new UtilityPillView(this, TvIcons.HDMI, I18n.utilInputs(this), null);
        inputsPill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                updateFocus(Plane.UTILITY_ROW, 1);
                openInputsSheet();
            }
        });
        LinearLayout.LayoutParams p1 = (LinearLayout.LayoutParams) inputsPill.getLayoutParams();
        p1.rightMargin = gap;
        row.addView(inputsPill, p1);
        utilityPills.add(inputsPill);

        settingsPill = new UtilityPillView(this, TvIcons.SLIDERS, I18n.utilSettings(this), I18n.currentRoomDisplay(this));
        settingsPill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                updateFocus(Plane.UTILITY_ROW, 2);
                openQuickSettingsSheet();
            }
        });
        LinearLayout.LayoutParams p2 = (LinearLayout.LayoutParams) settingsPill.getLayoutParams();
        p2.rightMargin = gap;
        row.addView(settingsPill, p2);
        utilityPills.add(settingsPill);

        quickInfoPill = new UtilityPillView(this, TvIcons.INFO, I18n.utilAppInfo(this), "");
        quickInfoPill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                updateFocus(Plane.UTILITY_ROW, 3);
                List<AppEntry> pinned = getPinnedEntries();
                if (heroIndex >= 0 && heroIndex < pinned.size()) {
                    originPlane = Plane.UTILITY_ROW;
                    openAppInfo(pinned.get(heroIndex));
                }
            }
        });
        row.addView(quickInfoPill);
        utilityPills.add(quickInfoPill);

        section.addView(row);
        return section;
    }

    private LinearLayout buildFooterHints() {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);

        View topLine = new View(this);
        topLine.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, TvTokens.dp(this, 1));
        llp.bottomMargin = TvTokens.dp(this, 10);
        outer.addView(topLine, llp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        footerHintsRow = new LinearLayout(this);
        footerHintsRow.setOrientation(LinearLayout.HORIZONTAL);
        footerHintsRow.setGravity(Gravity.CENTER_VERTICAL);
        rebuildFooterHints();
        row.addView(footerHintsRow, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView rightTag = new TextView(this);
        rightTag.setText("Onyx Launcher");
        rightTag.setTypeface(TvTokens.FONT_MEDIUM);
        rightTag.setTextSize(11.5f);
        rightTag.setLetterSpacing(0.01f);
        rightTag.setTextColor(TvTokens.TEXT_TERTIARY);
        row.addView(rightTag);

        outer.addView(row);
        return outer;
    }

    private void addKeyHint(LinearLayout parent, String badge, String label) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);

        TextView b = new TextView(this);
        b.setText(badge);
        b.setTextColor(TvTokens.TEXT_PRIMARY);
        b.setTypeface(TvTokens.FONT_MONO_MED);
        b.setTextSize(10f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_1);
        bg.setCornerRadius(TvTokens.dpf(this, 6));
        bg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_STRONG);
        b.setBackground(bg);
        b.setPadding(TvTokens.dp(this, 8), TvTokens.dp(this, 2), TvTokens.dp(this, 8), TvTokens.dp(this, 2));
        item.addView(b);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(TvTokens.TEXT_SECONDARY);
        l.setTypeface(TvTokens.FONT_REGULAR);
        l.setTextSize(12f);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        llp.leftMargin = TvTokens.dp(this, 7);
        item.addView(l, llp);

        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ilp.rightMargin = TvTokens.dp(this, 20);
        parent.addView(item, ilp);
    }

    // ----------------------------------------------------------
    // Data loading & rendering
    // ----------------------------------------------------------
    private void reloadApps() {
        allApps = AppRepository.loadAllApps(this);
        appsByPkg.clear();
        for (AppEntry a : allApps) appsByPkg.put(a.packageName, a);

        if (!LauncherPrefs.hasPinnedInitialized(this)) {
            pinnedPackages = AppRepository.getDefaultPinnedPackages(allApps);
            LauncherPrefs.setPinnedPackages(this, pinnedPackages);
        } else {
            List<String> stored = LauncherPrefs.getPinnedPackages(this);
            List<String> valid = new ArrayList<String>();
            for (String p : stored) {
                if (appsByPkg.containsKey(p)) valid.add(p);
            }
            pinnedPackages = valid;
        }
        allAppsPill.setMeta(String.valueOf(allApps.size()));
        renderHeroRail();
        if (allAppsOverlay.isOpen()) {
            allAppsOverlay.rebuild(allApps, new HashSet<String>(pinnedPackages));
        }
        if (currentPlane == Plane.HERO_RAIL || currentPlane == Plane.UTILITY_ROW || currentPlane == Plane.HEADER) {
            updateFocus(getPinnedEntries().isEmpty() ? Plane.UTILITY_ROW : currentPlane,
                    currentPlane == Plane.HERO_RAIL ? heroIndex : utilityIndex);
        }
    }

    private List<AppEntry> getPinnedEntries() {
        List<AppEntry> out = new ArrayList<AppEntry>();
        for (String pkg : pinnedPackages) {
            AppEntry e = appsByPkg.get(pkg);
            if (e != null) out.add(e);
        }
        return out;
    }

    private void renderHeroRail() {
        railTrack.removeAllViews();
        railCards.clear();
        List<AppEntry> pinned = getPinnedEntries();
        boolean showApkBadges = LauncherPrefs.isShowApkBadges(this);
        boolean colorfulTheme = LauncherPrefs.isColorfulTheme(this);
        if (backdrop != null) backdrop.setGlowEnabled(colorfulTheme);

        if (pinned.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(I18n.favoritesEmpty(this) + " — " + I18n.favoritesEmptyHint(this));
            empty.setTextColor(TvTokens.TEXT_SECONDARY);
            empty.setTextSize(15);
            empty.setGravity(Gravity.CENTER);
            GradientDrawable ebg = new GradientDrawable();
            ebg.setColor(TvTokens.SURFACE_1);
            ebg.setCornerRadius(TvTokens.dpf(this, 12));
            ebg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_HAIRLINE);
            empty.setBackground(ebg);
            empty.setPadding(TvTokens.dp(this, 24), TvTokens.dp(this, 24), TvTokens.dp(this, 24), TvTokens.dp(this, 24));
            railTrack.addView(empty, new LinearLayout.LayoutParams(TvTokens.dp(this, 560), cardHeightPx));
            railTrack.setTranslationX(0f);
            return;
        }

        for (int i = 0; i < pinned.size(); i++) {
            final AppEntry app = pinned.get(i);
            final int idx = i;
            AppCardView card = new AppCardView(this, app, cardWidthPx, cardHeightPx, showApkBadges, colorfulTheme);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    cardWidthPx, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i < pinned.size() - 1) lp.rightMargin = railGapPx;
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    updateFocus(Plane.HERO_RAIL, idx);
                    if (isMoving) confirmMoveMode();
                    else launchAppEntry(app);
                }
            });
            card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    updateFocus(Plane.HERO_RAIL, idx);
                    openContextMenu();
                    return true;
                }
            });
            railTrack.addView(card, lp);
            railCards.add(card);
        }
    }

    private void rebuildFooterHints() {
        if (footerHintsRow == null) return;
        footerHintsRow.removeAllViews();
        if (isMoving) {
            addKeyHint(footerHintsRow, "← →", I18n.hintMove(this));
            addKeyHint(footerHintsRow, "OK", I18n.hintSave(this));
            addKeyHint(footerHintsRow, I18n.hintBackKey(this), I18n.hintCancel(this));
        } else if (currentPlane == Plane.HERO_RAIL) {
            addKeyHint(footerHintsRow, I18n.hintArrows(this), I18n.hintNavigate(this));
            addKeyHint(footerHintsRow, "OK", I18n.hintOpen(this));
            addKeyHint(footerHintsRow, I18n.hintHoldMenu(this), I18n.hintOptions(this));
        } else {
            addKeyHint(footerHintsRow, I18n.hintArrows(this), I18n.hintNavigate(this));
            addKeyHint(footerHintsRow, "OK", I18n.hintOpen(this));
            if (!getPinnedEntries().isEmpty()) {
                addKeyHint(footerHintsRow, I18n.hintBackKey(this), I18n.hintFavorites(this));
            }
        }
    }

    private void applyLanguageLive() {
        utilOverlineView.setText(I18n.sectionSystemLibrary(this));
        allAppsPill.setLabel(I18n.utilAllApps(this));
        inputsPill.setLabel(I18n.utilInputs(this));
        settingsPill.setLabel(I18n.utilSettings(this));
        quickInfoPill.setLabel(I18n.utilAppInfo(this));
        movePillView.setText(I18n.moveBadge(this));
        String room = I18n.currentRoomDisplay(this);
        if (profLabelView != null) profLabelView.setText(room);
        if (settingsPill != null) settingsPill.setMeta(room);
        updateInputsPillMeta();
        rebuildFooterHints();
        updateClockAndStatus();
        reloadApps();
        List<AppEntry> pinned = getPinnedEntries();
        if (!pinned.isEmpty() && heroIndex >= 0 && heroIndex < pinned.size()) {
            focusedMetaView.setText(pinned.get(heroIndex).meta);
        }
        renderQuickSettingsSheet(1);
        toast.show(I18n.toastLangChanged(this));
    }

    private void updateClockAndStatus() {
        Calendar cal = Calendar.getInstance();
        Locale loc = I18n.locale(this);
        SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
        SimpleDateFormat dateFmt = new SimpleDateFormat("EEE, d MMM", loc);
        clockView.setText(timeFmt.format(cal.getTime()));
        String ds = dateFmt.format(cal.getTime());
        if (ds.length() > 0) ds = ds.substring(0, 1).toUpperCase(loc) + ds.substring(1);
        dateView.setText(ds);

        String net = PlatformDetector.getNetworkSummary(this);
        boolean online = net != null;
        GradientDrawable wdbg = (GradientDrawable) wifiDot.getBackground();
        wdbg.setColor(online ? TvTokens.STATUS_OK : TvTokens.STATUS_WARN);
        if (wifiTextView != null) {
            wifiTextView.setText(online ? I18n.wifiOn(this) : I18n.wifiOff(this));
            wifiTextView.setTextColor(online ? TvTokens.TEXT_SECONDARY : TvTokens.STATUS_WARN);
        }
    }

    private void updateInputsPillMeta() {
        int connected = 0;
        for (TvInputsHelper.InputItem in : hdmiInputs) {
            if (in.connected) connected++;
        }
        if (inputsPill != null) {
            inputsPill.setMeta(connected > 0 ? I18n.activeCount(this, connected) : null);
        }
    }

    private void applyVisualPrefs() {
        boolean dimmed = LauncherPrefs.isDimmed(this);
        nightDimmer.animate().alpha(dimmed ? 0.32f : 0f).setDuration(260L).start();
        overscanGuide.setVisibility(LauncherPrefs.isShowOverscanGuide(this) ? View.VISIBLE : View.GONE);
    }

    private void clearHoldingBars() {
        for (AppCardView c : railCards) c.setHolding(false);
    }

    // ----------------------------------------------------------
    // Focus engine & viewport-aware rail scroll
    // ----------------------------------------------------------
    private void updateFocus(Plane target, int index) {
        currentPlane = target;

        // Header brand/room focus state
        boolean headerFocused = target == Plane.HEADER;
        if (brandHeaderGroup != null) {
            GradientDrawable bhbg = (GradientDrawable) brandHeaderGroup.getBackground();
            bhbg.setColor(headerFocused ? TvTokens.SURFACE_2 : 0x00000000);
            bhbg.setStroke(TvTokens.dp(this, headerFocused ? 1.5f : 1f),
                    headerFocused ? TvTokens.FOCUS_RING : 0x00000000);
        }

        for (int i = 0; i < utilityPills.size(); i++) {
            utilityPills.get(i).setPillFocused(target == Plane.UTILITY_ROW && i == index);
        }

        if (target == Plane.HERO_RAIL) {
            List<AppEntry> pinned = getPinnedEntries();
            if (pinned.isEmpty()) {
                readoutBadgeView.setVisibility(View.GONE);
                readoutCategoryView.setText("HOME SHELF");
                focusedTitleView.setText(I18n.favoritesEmpty(this));
                focusedMetaView.setText(I18n.favoritesEmptyHint(this));
                positionView.setText("00 / 00");
                movePillView.setVisibility(View.GONE);
                backdrop.setAccentColor(0);
                updateFocus(Plane.UTILITY_ROW, utilityIndex);
                return;
            }
            heroIndex = Math.max(0, Math.min(index, pinned.size() - 1));
            for (int i = 0; i < railCards.size(); i++) {
                railCards.get(i).setCardState(i == heroIndex, isMoving && i == heroIndex);
            }
            AppEntry app = pinned.get(heroIndex);
            readoutCategoryView.setText(app.category != null ? app.category.toUpperCase() : "TV APP");
            boolean showApk = app.banner == null && LauncherPrefs.isShowApkBadges(this);
            readoutBadgeView.setVisibility(showApk ? View.VISIBLE : View.GONE);
            focusedTitleView.setText(app.title);
            focusedMetaView.setText(isMoving ? I18n.moveHint(this) : app.meta);
            movePillView.setVisibility(isMoving ? View.VISIBLE : View.GONE);
            contextLabelView.setText(isMoving ? I18n.ctxReordering(this) : I18n.ctxFavorites(this));
            quickInfoPill.setMeta(null);

            positionView.setText("");

            backdrop.setAccentColor(app.accentColor);
            scrollRailToFocused();
        } else {
            for (int i = 0; i < railCards.size(); i++) {
                railCards.get(i).setCardState(false, false);
            }
            if (target == Plane.UTILITY_ROW) {
                utilityIndex = Math.max(0, Math.min(index, utilityPills.size() - 1));
                contextLabelView.setText(I18n.ctxQuickActions(this));
                backdrop.setAccentColor(0);
            } else if (target == Plane.HEADER) {
                contextLabelView.setText(I18n.ctxSystem(this));
                backdrop.setAccentColor(0);
            }
        }
        rebuildFooterHints();
    }

    private void scrollRailToFocused() {
        railViewport.post(new Runnable() {
            @Override public void run() {
                int count = railCards.size();
                if (count == 0) return;
                int visibleW = railViewport.getWidth();
                if (visibleW <= 0) return;
                float step = cardWidthPx + railGapPx;
                float totalW = count * cardWidthPx + (count - 1) * railGapPx;
                if (totalW <= visibleW) {
                    railTrack.animate().translationX(0f).setDuration(240L)
                            .setInterpolator(TvTokens.EASE_TV).start();
                    return;
                }
                float maxScroll = totalW - visibleW;
                float desired = heroIndex * step + cardWidthPx / 2f - visibleW * 0.4f;
                float offset = Math.max(0f, Math.min(desired, maxScroll));
                railTrack.animate().translationX(-offset).setDuration(240L)
                        .setInterpolator(TvTokens.EASE_TV).start();
            }
        });
    }

    // ----------------------------------------------------------
    // Overlays & actions
    // ----------------------------------------------------------
    private void openAllAppsDrawer() {
        originPlane = currentPlane;
        currentPlane = Plane.ALL_APPS_MODAL;
        allAppsOverlay.show(allApps, new HashSet<String>(pinnedPackages));
    }

    private void closeAllAppsDrawer() {
        allAppsOverlay.hide();
        if (originPlane == Plane.UTILITY_ROW || getPinnedEntries().isEmpty()) {
            updateFocus(Plane.UTILITY_ROW, utilityIndex);
        } else {
            updateFocus(Plane.HERO_RAIL, heroIndex);
        }
    }

    private void openContextMenu() {
        if (isMoving) return;
        if (currentPlane == Plane.HERO_RAIL) {
            List<AppEntry> pinned = getPinnedEntries();
            if (heroIndex < 0 || heroIndex >= pinned.size()) return;
            activeApp = pinned.get(heroIndex);
            contextSource = Plane.HERO_RAIL;
            originPlane = Plane.HERO_RAIL;
        } else if (currentPlane == Plane.ALL_APPS_MODAL) {
            activeApp = allAppsOverlay.getFocusedApp();
            contextSource = Plane.ALL_APPS_MODAL;
            originPlane = Plane.ALL_APPS_MODAL;
        }
        if (activeApp == null) return;

        final AppEntry targetApp = activeApp;
        final boolean isPinned = pinnedPackages.contains(targetApp.packageName);
        List<SheetDialog.Option> opts = new ArrayList<SheetDialog.Option>();

        if (contextSource == Plane.HERO_RAIL) {
            opts.add(new SheetDialog.Option("move", TvIcons.MOVE, I18n.ctxMoveTitle(this), I18n.ctxMoveDesc(this), null, 0, new Runnable() {
                @Override public void run() {
                    sheetDialog.hide();
                    enterMoveMode();
                }
            }));
            opts.add(new SheetDialog.Option("hide", TvIcons.EYE_OFF, I18n.ctxRemoveTitle(this), I18n.ctxRemoveDesc(this), null, 0, new Runnable() {
                @Override public void run() {
                    hideApp(targetApp);
                    sheetDialog.hide();
                    restoreOriginFocus();
                }
            }));
        } else {
            if (isPinned) {
                opts.add(new SheetDialog.Option("hide", TvIcons.EYE_OFF, I18n.ctxRemoveTitle(this), I18n.ctxRemoveDesc(this), null, 0, new Runnable() {
                    @Override public void run() {
                        hideApp(targetApp);
                        sheetDialog.hide();
                        restoreOriginFocus();
                    }
                }));
            } else {
                opts.add(new SheetDialog.Option("pin", TvIcons.PIN, I18n.ctxPinTitle(this), I18n.ctxPinDesc(this), null, 0, new Runnable() {
                    @Override public void run() {
                        pinApp(targetApp);
                        sheetDialog.hide();
                        restoreOriginFocus();
                    }
                }));
            }
        }
        opts.add(new SheetDialog.Option("info", TvIcons.INFO, I18n.ctxInfoTitle(this), I18n.ctxInfoDesc(this), null, 0, new Runnable() {
            @Override public void run() {
                openAppInfo(targetApp);
            }
        }));
        if (!targetApp.isSystem && !getPackageName().equals(targetApp.packageName)) {
            opts.add(new SheetDialog.Option("uninstall", TvIcons.TRASH, I18n.ctxUninstallTitle(this), I18n.ctxUninstallDesc(this),
                    null, 0, false, false, true, new Runnable() {
                @Override public void run() {
                    sheetDialog.hide();
                    restoreOriginFocus();
                    uninstallApp(targetApp);
                }
            }));
        }

        currentPlane = Plane.CONTEXT_MENU;
        sheetDialog.show(targetApp.icon, targetApp.title, I18n.ctxSubtitle(this, targetApp.category),
                null, opts, 0, 480, I18n.btnBack(this));
    }

    private void openAppInfo(final AppEntry app) {
        final boolean isPinned = pinnedPackages.contains(app.packageName);
        List<SheetDialog.KvRow> kv = new ArrayList<SheetDialog.KvRow>();
        kv.add(new SheetDialog.KvRow(I18n.infoLabelPkg(this), app.packageName, true));
        kv.add(new SheetDialog.KvRow(I18n.infoLabelType(this), app.banner != null ? "Leanback TV" : "APK", false));
        kv.add(new SheetDialog.KvRow(I18n.infoLabelSize(this), app.sizeLabel, false));
        kv.add(new SheetDialog.KvRow(I18n.infoLabelVersion(this), "v" + app.version, true));

        List<SheetDialog.Option> opts = new ArrayList<SheetDialog.Option>();
        opts.add(new SheetDialog.Option("open", TvIcons.PLAY, I18n.infoLaunch(this, app.title), null, I18n.hintOpen(this), 0, new Runnable() {
            @Override public void run() {
                sheetDialog.hide();
                if (allAppsOverlay.isOpen()) allAppsOverlay.hide();
                restoreOriginFocus();
                launchAppEntry(app);
            }
        }));
        opts.add(new SheetDialog.Option("pinToggle", isPinned ? TvIcons.EYE_OFF : TvIcons.PIN,
                isPinned ? I18n.ctxRemoveTitle(this) : I18n.ctxPinTitle(this), null,
                isPinned ? "Home" : I18n.badgeDrawer(this), 0, new Runnable() {
            @Override public void run() {
                if (isPinned) hideApp(app);
                else pinApp(app);
                sheetDialog.hide();
                restoreOriginFocus();
            }
        }));
        opts.add(new SheetDialog.Option("sys", TvIcons.SETTINGS, I18n.infoSys(this), I18n.infoSysDesc(this), null, 0, new Runnable() {
            @Override public void run() {
                sheetDialog.hide();
                restoreOriginFocus();
                try {
                    Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + app.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Exception e) {
                    toast.show(I18n.toastCantOpen(LauncherActivity.this, app.title));
                }
            }
        }));

        currentPlane = Plane.APP_INFO;
        sheetDialog.show(app.icon, app.title, app.meta, kv, opts, 0, 500, I18n.btnBack(this));
    }

    private void openInputsSheet() {
        originPlane = currentPlane;
        hdmiInputs = TvInputsHelper.loadInputs(this);
        String activeId = LauncherPrefs.getActiveInputId(this);

        // Sort into Active / Connected first, then Idle / No Signal
        List<TvInputsHelper.InputItem> activeList = new ArrayList<TvInputsHelper.InputItem>();
        List<TvInputsHelper.InputItem> idleList = new ArrayList<TvInputsHelper.InputItem>();
        for (TvInputsHelper.InputItem in : hdmiInputs) {
            if (in.connected || in.id.equals(activeId)) activeList.add(in);
            else idleList.add(in);
        }

        int activeIdx = 0;
        List<SheetDialog.Option> opts = new ArrayList<SheetDialog.Option>();
        for (int i = 0; i < activeList.size(); i++) {
            final TvInputsHelper.InputItem in = activeList.get(i);
            boolean active = in.id.equals(activeId);
            if (active) activeIdx = opts.size();
            String section = i == 0 ? I18n.inputsActiveGroup(this) : null;
            opts.add(new SheetDialog.Option(in.id, section, TvIcons.HDMI, in.label, in.detail,
                    active ? I18n.inputActive(this) : I18n.inputReady(this),
                    TvTokens.STATUS_OK, false, false, false,
                    new Runnable() {
                        @Override public void run() {
                            LauncherPrefs.setActiveInputId(LauncherActivity.this, in.id);
                            updateInputsPillMeta();
                            sheetDialog.hide();
                            restoreOriginFocus();
                            if (TvInputsHelper.switchToInput(LauncherActivity.this, in)) {
                                toast.show(in.label);
                            } else {
                                toast.show(I18n.toastCantOpen(LauncherActivity.this, in.label));
                            }
                        }
                    }));
        }
        for (int i = 0; i < idleList.size(); i++) {
            final TvInputsHelper.InputItem in = idleList.get(i);
            String section = i == 0 ? I18n.inputsIdleGroup(this) : null;
            opts.add(new SheetDialog.Option(in.id, section, TvIcons.HDMI, in.label, in.detail,
                    I18n.inputIdle(this),
                    TvTokens.TEXT_TERTIARY, false, false, false,
                    new Runnable() {
                        @Override public void run() {
                            LauncherPrefs.setActiveInputId(LauncherActivity.this, in.id);
                            updateInputsPillMeta();
                            sheetDialog.hide();
                            restoreOriginFocus();
                            if (TvInputsHelper.switchToInput(LauncherActivity.this, in)) {
                                toast.show(in.label);
                            } else {
                                toast.show(I18n.toastCantOpen(LauncherActivity.this, in.label));
                            }
                        }
                    }));
        }

        currentPlane = Plane.INPUTS_MODAL;
        sheetDialog.showSideSheet(I18n.utilInputs(this), I18n.inputsSubtitle(this),
                opts, activeIdx, 540, I18n.hintSelect(this));
    }

    private void openQuickSettingsSheet() {
        originPlane = currentPlane;
        currentPlane = Plane.QUICK_SETTINGS;
        renderQuickSettingsSheet(0);
    }

    private void renderQuickSettingsSheet(final int focusIdx) {
        String net = PlatformDetector.getNetworkSummary(this);
        boolean colorfulTheme = LauncherPrefs.isColorfulTheme(this);
        boolean dimmed = LauncherPrefs.isDimmed(this);
        boolean overscan = LauncherPrefs.isShowOverscanGuide(this);
        boolean apkBadges = LauncherPrefs.isShowApkBadges(this);
        boolean fireOs = PlatformDetector.isFireOs(this);
        boolean healthy = fireOs ? (FastHome.running() || RedirectService.isRunning()) : PlatformDetector.isDefaultHomeApp(this);
        String hookBadge = fireOs ? (FastHome.running() ? "Instant" : (RedirectService.isRunning() ? I18n.badgeAccessibility(this) : I18n.statusOff(this)))
                : (healthy ? I18n.statusOn(this) : I18n.fastNeedsSetup(this));

        final String lang = I18n.getLang(this);
        List<SheetDialog.Option> opts = new ArrayList<SheetDialog.Option>();

        // Group 1: SISTEMA
        opts.add(new SheetDialog.Option("setup", I18n.settingsGroupSystem(this), TvIcons.SHIELD,
                I18n.setHomeTitle(this),
                fireOs ? I18n.setHomeDescFire(this) : I18n.setHomeDescAtv(this),
                hookBadge, healthy ? TvTokens.STATUS_OK : TvTokens.STATUS_WARN, false, false, false,
                new Runnable() {
                    @Override public void run() {
                        sheetDialog.hide();
                        restoreOriginFocus();
                        startActivity(new Intent(LauncherActivity.this, SetupActivity.class));
                    }
                }));
        opts.add(new SheetDialog.Option("language", null, TvIcons.INFO,
                I18n.setLangTitle(this),
                I18n.setLangDesc(this),
                I18n.langDisplayName(lang), 0, false, false, false,
                new Runnable() {
                    @Override public void run() {
                        String next = I18n.nextLang(I18n.getLang(LauncherActivity.this));
                        LauncherPrefs.setLanguage(LauncherActivity.this, next);
                        applyLanguageLive();
                    }
                }));
        opts.add(new SheetDialog.Option("room", null, TvIcons.HOME,
                I18n.setRoomTitle(this),
                I18n.setRoomDesc(this),
                I18n.currentRoomDisplay(this), 0,
                false, false, false,
                new Runnable() {
                    @Override public void run() {
                        openRoomPickerSheet();
                    }
                }));

        // Group 2: DISPLAY E ASPETTO
        final int colorfulIdx = opts.size();
        opts.add(new SheetDialog.Option("colorfulTheme", I18n.settingsGroupDisplay(this), TvIcons.SUN,
                I18n.setColorfulThemeTitle(this),
                I18n.setColorfulThemeDesc(this),
                null, 0, true, colorfulTheme, false,
                new Runnable() {
                    @Override public void run() {
                        boolean next = !LauncherPrefs.isColorfulTheme(LauncherActivity.this);
                        LauncherPrefs.setColorfulTheme(LauncherActivity.this, next);
                        backdrop.setGlowEnabled(next);
                        renderHeroRail();
                        if (!getPinnedEntries().isEmpty()) {
                            backdrop.setAccentColor(getPinnedEntries().get(
                                    Math.max(0, Math.min(heroIndex, getPinnedEntries().size() - 1))).accentColor);
                        }
                        renderQuickSettingsSheet(colorfulIdx);
                    }
                }));
        final int overscanIdx = opts.size();
        opts.add(new SheetDialog.Option("overscan", null, TvIcons.SLIDERS,
                I18n.setOverscanTitle(this),
                I18n.setOverscanDesc(this),
                null, 0, true, overscan, false,
                new Runnable() {
                    @Override public void run() {
                        boolean next = !LauncherPrefs.isShowOverscanGuide(LauncherActivity.this);
                        LauncherPrefs.setShowOverscanGuide(LauncherActivity.this, next);
                        applyVisualPrefs();
                        renderQuickSettingsSheet(overscanIdx);
                    }
                }));
        final int apkIdx = opts.size();
        opts.add(new SheetDialog.Option("apkBadges", null, TvIcons.GRID,
                I18n.setApkTitle(this),
                I18n.setApkDesc(this),
                null, 0, true, apkBadges, false,
                new Runnable() {
                    @Override public void run() {
                        boolean next = !LauncherPrefs.isShowApkBadges(LauncherActivity.this);
                        LauncherPrefs.setShowApkBadges(LauncherActivity.this, next);
                        renderHeroRail();
                        renderQuickSettingsSheet(apkIdx);
                    }
                }));
        final int dimmerIdx = opts.size();
        opts.add(new SheetDialog.Option("dimmer", null, TvIcons.MOON,
                I18n.setDimmerTitle(this),
                I18n.setDimmerDesc(this),
                null, 0, true, dimmed, false,
                new Runnable() {
                    @Override public void run() {
                        boolean next = !LauncherPrefs.isDimmed(LauncherActivity.this);
                        LauncherPrefs.setDimmed(LauncherActivity.this, next);
                        applyVisualPrefs();
                        renderQuickSettingsSheet(dimmerIdx);
                    }
                }));

        // Group 3: RETE E RIPRISTINO
        opts.add(new SheetDialog.Option("wifi", I18n.settingsGroupNetwork(this), TvIcons.WIFI,
                I18n.setWifiTitle(this),
                I18n.setWifiDesc(this),
                net != null ? net : I18n.wifiOff(this), net != null ? TvTokens.STATUS_OK : TvTokens.STATUS_WARN,
                false, false, false,
                new Runnable() {
                    @Override public void run() {
                        sheetDialog.hide();
                        restoreOriginFocus();
                        try { startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
                        catch (Exception e) { toast.show("Wi-Fi"); }
                    }
                }));
        if (fireOs) {
            opts.add(new SheetDialog.Option("amazon", null, TvIcons.HOME,
                    I18n.setAmazonTitle(this),
                    I18n.setAmazonDesc(this),
                    null, 0, false, false, false,
                    new Runnable() {
                        @Override public void run() {
                            sheetDialog.hide();
                            restoreOriginFocus();
                            if (!RedirectService.allowTemporaryAmazonHome(LauncherActivity.this)) {
                                toast.show("Amazon Home");
                            }
                        }
                    }));
        } else if (AndroidTvHomeSetup.isStockLauncherDisabled(this)) {
            opts.add(new SheetDialog.Option("restoreAtv", null, TvIcons.HOME,
                    I18n.setRestoreAtvTitle(this),
                    I18n.setRestoreAtvDesc(this),
                    null, 0, false, false, true,
                    new Runnable() {
                        @Override public void run() {
                            sheetDialog.hide();
                            restoreOriginFocus();
                            AndroidTvHomeSetup.startRestore(LauncherActivity.this, null);
                        }
                    }));
        }
        opts.add(new SheetDialog.Option("settings", null, TvIcons.SETTINGS,
                I18n.setSysTitle(this),
                I18n.setSysDesc(this),
                null, 0, false, false, false,
                new Runnable() {
                    @Override public void run() {
                        sheetDialog.hide();
                        restoreOriginFocus();
                        try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                        catch (Exception e) { toast.show("Settings"); }
                    }
                }));
        final int coffeeIdx = opts.size();
        opts.add(new SheetDialog.Option("coffee", null, TvIcons.COFFEE,
                I18n.setCoffeeTitle(this),
                I18n.setCoffeeDesc(this),
                null, 0, false, false, false,
                new Runnable() {
                    @Override public void run() {
                        openCoffeeQrSheet(coffeeIdx);
                    }
                }));

        sheetDialog.showSideSheet(I18n.settingsTitle(this), I18n.settingsSub(this),
                opts, focusIdx, 540, I18n.hintEdit(this));
    }

    private void openCoffeeQrSheet(int returnIdx) {
        coffeeReturnIdx = returnIdx;
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(TvTokens.dp(this, 28), TvTokens.dp(this, 24),
                TvTokens.dp(this, 28), TvTokens.dp(this, 26));

        // High-contrast crisp QR container with generous quiet zone
        FrameLayout qrCard = new FrameLayout(this);
        GradientDrawable qrBg = new GradientDrawable();
        qrBg.setColor(0xFFFFFFFF);
        qrBg.setCornerRadius(TvTokens.dpf(this, 14));
        qrCard.setBackground(qrBg);
        qrCard.setElevation(TvTokens.dpf(this, 8));
        int qrPad = TvTokens.dp(this, 10);
        qrCard.setPadding(qrPad, qrPad, qrPad, qrPad);

        ImageView qrImg = new ImageView(this);
        qrImg.setImageResource(R.drawable.qr_buymeacoffee);
        qrImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qrImg.setContentDescription("QR code: https://buymeacoffee.com/gabrieledagostino");
        int qrSize = TvTokens.dp(this, 212);
        qrCard.addView(qrImg, new FrameLayout.LayoutParams(qrSize, qrSize));
        content.addView(qrCard, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView urlView = new TextView(this);
        urlView.setText("buymeacoffee.com/gabrieledagostino");
        urlView.setTextColor(TvTokens.TEXT_PRIMARY);
        urlView.setTypeface(TvTokens.FONT_MONO_MED);
        urlView.setTextSize(13f);
        urlView.setLetterSpacing(0.01f);
        urlView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams urlLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        urlLp.topMargin = TvTokens.dp(this, 18);
        content.addView(urlView, urlLp);

        TextView thanksView = new TextView(this);
        thanksView.setText(I18n.coffeeThanks(this));
        thanksView.setTextColor(TvTokens.TEXT_SECONDARY);
        thanksView.setTypeface(TvTokens.FONT_REGULAR);
        thanksView.setTextSize(12.5f);
        thanksView.setGravity(Gravity.CENTER);
        thanksView.setLineSpacing(TvTokens.dpf(this, 2), 1f);
        LinearLayout.LayoutParams thLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        thLp.topMargin = TvTokens.dp(this, 8);
        content.addView(thanksView, thLp);

        currentPlane = Plane.COFFEE_QR;
        sheetDialog.showCustom(null, I18n.setCoffeeTitle(this), I18n.coffeeModalSubtitle(this),
                content, 440, I18n.btnBack(this));
    }

    private void openRoomPickerSheet() {
        String currentKey = LauncherPrefs.getRoomKey(this);
        int selectedIdx = 0;
        List<SheetDialog.Option> opts = new ArrayList<SheetDialog.Option>();
        for (int i = 0; i < I18n.ROOM_KEYS.length; i++) {
            final String key = I18n.ROOM_KEYS[i];
            final boolean isSelected = key.equals(currentKey);
            if (isSelected) selectedIdx = i;
            opts.add(new SheetDialog.Option(key, TvIcons.HOME,
                    I18n.roomLabel(this, key), null,
                    isSelected ? I18n.inputActive(this) : null,
                    isSelected ? TvTokens.STATUS_OK : 0,
                    new Runnable() {
                        @Override public void run() {
                            LauncherPrefs.setRoomKey(LauncherActivity.this, key);
                            String display = I18n.currentRoomDisplay(LauncherActivity.this);
                            if (profLabelView != null) profLabelView.setText(display);
                            if (settingsPill != null) settingsPill.setMeta(display);
                            toast.show(I18n.toastRoomSaved(LauncherActivity.this, display));
                            currentPlane = Plane.QUICK_SETTINGS;
                            renderQuickSettingsSheet(2);
                        }
                    }));
        }
        boolean isCustom = "custom".equals(currentKey);
        if (isCustom) selectedIdx = I18n.ROOM_KEYS.length;
        String customVal = isCustom ? LauncherPrefs.getCustomRoom(this) : null;
        opts.add(new SheetDialog.Option("custom", TvIcons.SLIDERS,
                I18n.roomCustomOption(this),
                I18n.roomCustomOptionDesc(this),
                customVal != null && customVal.length() > 0 ? customVal : null,
                isCustom ? TvTokens.STATUS_OK : 0,
                new Runnable() {
                    @Override public void run() {
                        openCustomRoomDialog();
                    }
                }));

        currentPlane = Plane.ROOM_PICKER;
        sheetDialog.show(null, I18n.setRoomTitle(this), I18n.roomPickerSubtitle(this),
                null, opts, selectedIdx, 540, I18n.btnBack(this));
    }

    private void openCustomRoomDialog() {
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setSingleLine(true);
        input.setHint(I18n.roomCustomHint(this));
        input.setText(LauncherPrefs.getCustomRoom(this));
        int pad = TvTokens.dp(this, 18);
        android.widget.FrameLayout wrap = new android.widget.FrameLayout(this);
        wrap.setPadding(pad, TvTokens.dp(this, 8), pad, TvTokens.dp(this, 8));
        wrap.addView(input);

        new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(I18n.roomCustomDialogTitle(this))
                .setView(wrap)
                .setPositiveButton(I18n.btnSave(this), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        String val = input.getText().toString().trim();
                        if (val.length() > 0) {
                            if (val.length() > 24) val = val.substring(0, 24);
                            LauncherPrefs.setCustomRoom(LauncherActivity.this, val);
                            if (profLabelView != null) profLabelView.setText(val);
                            if (settingsPill != null) settingsPill.setMeta(val);
                            toast.show(I18n.toastRoomSaved(LauncherActivity.this, val));
                            currentPlane = Plane.QUICK_SETTINGS;
                            renderQuickSettingsSheet(2);
                        }
                    }
                })
                .setNegativeButton(I18n.btnCancel(this), null)
                .show();
    }

    private void closeActiveSheet() {
        sheetDialog.hide();
        restoreOriginFocus();
    }

    private void restoreOriginFocus() {
        if (originPlane == Plane.ALL_APPS_MODAL && allAppsOverlay.isOpen()) {
            currentPlane = Plane.ALL_APPS_MODAL;
        } else if (originPlane == Plane.UTILITY_ROW) {
            updateFocus(Plane.UTILITY_ROW, utilityIndex);
        } else if (originPlane == Plane.HEADER) {
            updateFocus(Plane.HEADER, 0);
        } else {
            updateFocus(getPinnedEntries().isEmpty() ? Plane.UTILITY_ROW : Plane.HERO_RAIL, heroIndex);
        }
    }

    private void enterMoveMode() {
        if (pinnedPackages.size() < 2) {
            toast.show(I18n.toastNeedTwo(this));
            return;
        }
        isMoving = true;
        moveOriginalOrder = new ArrayList<String>(pinnedPackages);
        currentPlane = Plane.HERO_RAIL;
        updateFocus(Plane.HERO_RAIL, heroIndex);
        toast.show(I18n.toastMoveMode(this));
    }

    private void swapPinned(int dir) {
        int target = heroIndex + dir;
        if (target < 0 || target >= pinnedPackages.size()) return;
        String moved = pinnedPackages.remove(heroIndex);
        pinnedPackages.add(target, moved);
        heroIndex = target;
        renderHeroRail();
        updateFocus(Plane.HERO_RAIL, heroIndex);
    }

    private void confirmMoveMode() {
        isMoving = false;
        moveOriginalOrder = null;
        LauncherPrefs.setPinnedPackages(this, pinnedPackages);
        updateFocus(Plane.HERO_RAIL, heroIndex);
        toast.show(I18n.toastOrderSaved(this));
    }

    private void cancelMoveMode() {
        isMoving = false;
        if (moveOriginalOrder != null) {
            String movedPkg = heroIndex < pinnedPackages.size() ? pinnedPackages.get(heroIndex) : null;
            pinnedPackages = new ArrayList<String>(moveOriginalOrder);
            moveOriginalOrder = null;
            if (movedPkg != null) {
                int idx = pinnedPackages.indexOf(movedPkg);
                if (idx >= 0) heroIndex = idx;
            }
        }
        renderHeroRail();
        updateFocus(Plane.HERO_RAIL, heroIndex);
        toast.show(I18n.toastOrderCancelled(this));
    }

    private void hideApp(AppEntry app) {
        if (pinnedPackages.remove(app.packageName)) {
            LauncherPrefs.setPinnedPackages(this, pinnedPackages);
            if (heroIndex >= pinnedPackages.size()) heroIndex = Math.max(0, pinnedPackages.size() - 1);
            renderHeroRail();
            if (allAppsOverlay.isOpen()) {
                allAppsOverlay.rebuild(allApps, new HashSet<String>(pinnedPackages));
            }
            toast.show(I18n.toastRemoved(this, app.title));
        }
    }

    private void pinApp(AppEntry app) {
        if (!pinnedPackages.contains(app.packageName)) {
            pinnedPackages.add(app.packageName);
            LauncherPrefs.setPinnedPackages(this, pinnedPackages);
            renderHeroRail();
            if (allAppsOverlay.isOpen()) {
                allAppsOverlay.rebuild(allApps, new HashSet<String>(pinnedPackages));
            }
            toast.show(I18n.toastPinned(this, app.title));
        }
    }

    private void launchAppEntry(AppEntry app) {
        if (!AppRepository.launchApp(this, app.packageName)) {
            toast.show(I18n.toastCantOpen(this, app.title));
        }
    }

    private void uninstallApp(AppEntry app) {
        try {
            Intent i = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + app.packageName));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + app.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception ignored) {
                toast.show(I18n.toastCantOpen(this, app.title));
            }
        }
    }

    // ----------------------------------------------------------
    // D-Pad & Remote Key Handling (zero leak, zero double-fire)
    // ----------------------------------------------------------
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (splashOverlay.getVisibility() == View.VISIBLE) {
            return true;
        }
        int code = event.getKeyCode();
        if (code == KeyEvent.KEYCODE_DPAD_LEFT
                || code == KeyEvent.KEYCODE_DPAD_RIGHT
                || code == KeyEvent.KEYCODE_DPAD_UP
                || code == KeyEvent.KEYCODE_DPAD_DOWN
                || code == KeyEvent.KEYCODE_DPAD_CENTER
                || code == KeyEvent.KEYCODE_ENTER
                || code == KeyEvent.KEYCODE_MENU
                || code == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                return onKeyDown(code, event);
            } else if (event.getAction() == KeyEvent.ACTION_UP) {
                return onKeyUp(code, event);
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU && event.getRepeatCount() == 0) {
            if (currentPlane == Plane.HERO_RAIL || currentPlane == Plane.ALL_APPS_MODAL) {
                openContextMenu();
                return true;
            }
        }

        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            if (event.getRepeatCount() == 0) {
                boolean onAppCard = !isMoving && (currentPlane == Plane.HERO_RAIL
                        || (currentPlane == Plane.ALL_APPS_MODAL && !allAppsOverlay.isTabsFocused()));
                if (onAppCard) {
                    centerDownOnApp = true;
                    longPressFired = false;
                    handler.removeCallbacks(longPressTask);
                    if (currentPlane == Plane.HERO_RAIL && heroIndex >= 0 && heroIndex < railCards.size()) {
                        railCards.get(heroIndex).setHolding(true);
                    }
                    handler.postDelayed(longPressTask, TvTokens.LONG_PRESS_MS);
                } else {
                    centerDownOnApp = false;
                    triggerCenter();
                }
            }
            return true;
        }

        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT: handleLeft(); return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT: handleRight(); return true;
            case KeyEvent.KEYCODE_DPAD_UP: handleUp(); return true;
            case KeyEvent.KEYCODE_DPAD_DOWN: handleDown(); return true;
            case KeyEvent.KEYCODE_BACK: handleBack(); return true;
            default: return super.onKeyDown(keyCode, event);
        }
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            boolean wasAppDown = centerDownOnApp;
            centerDownOnApp = false;
            handler.removeCallbacks(longPressTask);
            clearHoldingBars();
            if (wasAppDown && !longPressFired && !isMoving
                    && (currentPlane == Plane.HERO_RAIL || currentPlane == Plane.ALL_APPS_MODAL)) {
                triggerCenter();
            }
            longPressFired = false;
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    private void triggerCenter() {
        switch (currentPlane) {
            case HERO_RAIL:
                if (isMoving) {
                    confirmMoveMode();
                } else {
                    List<AppEntry> pinned = getPinnedEntries();
                    if (heroIndex >= 0 && heroIndex < pinned.size()) {
                        launchAppEntry(pinned.get(heroIndex));
                    }
                }
                break;
            case UTILITY_ROW:
                if (utilityIndex == 0) openAllAppsDrawer();
                else if (utilityIndex == 1) openInputsSheet();
                else if (utilityIndex == 2) openQuickSettingsSheet();
                else {
                    List<AppEntry> pinned = getPinnedEntries();
                    if (heroIndex >= 0 && heroIndex < pinned.size()) {
                        originPlane = Plane.UTILITY_ROW;
                        openAppInfo(pinned.get(heroIndex));
                    }
                }
                break;
            case HEADER:
                openQuickSettingsSheet();
                break;
            case ALL_APPS_MODAL:
                if (allAppsOverlay.activateTabIfFocused()) {
                    break;
                }
                AppEntry app = allAppsOverlay.getFocusedApp();
                if (app != null) {
                    allAppsOverlay.hide();
                    launchAppEntry(app);
                }
                break;
            case CONTEXT_MENU:
            case APP_INFO:
            case INPUTS_MODAL:
            case QUICK_SETTINGS:
            case ROOM_PICKER:
                sheetDialog.triggerSelected();
                break;
            case COFFEE_QR:
                currentPlane = Plane.QUICK_SETTINGS;
                renderQuickSettingsSheet(coffeeReturnIdx >= 0 ? coffeeReturnIdx : 0);
                break;
        }
    }

    private void handleLeft() {
        if (currentPlane == Plane.HERO_RAIL) {
            if (isMoving) swapPinned(-1);
            else updateFocus(Plane.HERO_RAIL, heroIndex - 1);
        } else if (currentPlane == Plane.UTILITY_ROW) {
            updateFocus(Plane.UTILITY_ROW, utilityIndex - 1);
        } else if (currentPlane == Plane.ALL_APPS_MODAL) {
            allAppsOverlay.moveLeft();
        }
    }

    private void handleRight() {
        if (currentPlane == Plane.HERO_RAIL) {
            if (isMoving) swapPinned(1);
            else updateFocus(Plane.HERO_RAIL, heroIndex + 1);
        } else if (currentPlane == Plane.UTILITY_ROW) {
            updateFocus(Plane.UTILITY_ROW, utilityIndex + 1);
        } else if (currentPlane == Plane.ALL_APPS_MODAL) {
            allAppsOverlay.moveRight();
        }
    }

    private void handleUp() {
        if (isMoving) return;
        switch (currentPlane) {
            case HERO_RAIL: updateFocus(Plane.HEADER, 0); break;
            case UTILITY_ROW:
                if (!getPinnedEntries().isEmpty()) updateFocus(Plane.HERO_RAIL, heroIndex);
                else updateFocus(Plane.HEADER, 0);
                break;
            case ALL_APPS_MODAL: allAppsOverlay.moveUp(); break;
            case CONTEXT_MENU:
            case APP_INFO:
            case INPUTS_MODAL:
            case QUICK_SETTINGS:
            case ROOM_PICKER:
                sheetDialog.move(-1);
                break;
            default: break;
        }
    }

    private void handleDown() {
        if (isMoving) return;
        switch (currentPlane) {
            case HEADER:
                if (!getPinnedEntries().isEmpty()) updateFocus(Plane.HERO_RAIL, heroIndex);
                else updateFocus(Plane.UTILITY_ROW, utilityIndex);
                break;
            case HERO_RAIL: updateFocus(Plane.UTILITY_ROW, utilityIndex); break;
            case ALL_APPS_MODAL: allAppsOverlay.moveDown(); break;
            case CONTEXT_MENU:
            case APP_INFO:
            case INPUTS_MODAL:
            case QUICK_SETTINGS:
            case ROOM_PICKER:
                sheetDialog.move(1);
                break;
            default: break;
        }
    }

    private void handleBack() {
        if (isMoving) {
            cancelMoveMode();
            return;
        }
        switch (currentPlane) {
            case ROOM_PICKER:
                currentPlane = Plane.QUICK_SETTINGS;
                renderQuickSettingsSheet(2);
                break;
            case COFFEE_QR:
                currentPlane = Plane.QUICK_SETTINGS;
                renderQuickSettingsSheet(coffeeReturnIdx >= 0 ? coffeeReturnIdx : 0);
                break;
            case CONTEXT_MENU:
            case APP_INFO:
            case INPUTS_MODAL:
            case QUICK_SETTINGS:
                closeActiveSheet();
                break;
            case ALL_APPS_MODAL:
                closeAllAppsDrawer();
                break;
            case HEADER:
            case UTILITY_ROW:
                if (!getPinnedEntries().isEmpty()) updateFocus(Plane.HERO_RAIL, heroIndex);
                break;
            default:
                break;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == AndroidTvHomeSetup.VPN_ENABLE_REQUEST
                || requestCode == AndroidTvHomeSetup.VPN_RESTORE_REQUEST) {
            AndroidTvHomeSetup.vpnAnswered(this, requestCode, resultCode == RESULT_OK, null);
        }
    }

    @Override
    public void onBackPressed() {
        handleBack();
    }
}
