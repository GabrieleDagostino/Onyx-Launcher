package it.minimal.tvlauncher;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import it.minimal.tvlauncher.data.I18n;
import it.minimal.tvlauncher.data.LauncherPrefs;
import it.minimal.tvlauncher.data.PlatformDetector;
import it.minimal.tvlauncher.redirect.AndroidTvHomeSetup;
import it.minimal.tvlauncher.redirect.FastHome;
import it.minimal.tvlauncher.redirect.RedirectService;
import it.minimal.tvlauncher.redirect.Repair;
import it.minimal.tvlauncher.redirect.SetupScript;
import it.minimal.tvlauncher.redirect.TvSetup;
import it.minimal.tvlauncher.redirect.UndoSetup;
import it.minimal.tvlauncher.ui.AmbientBackdropView;
import it.minimal.tvlauncher.ui.TvIcons;
import it.minimal.tvlauncher.ui.TvTokens;

/**
 * Full Onboarding, Accessibility & Instant Home Setup Wizard.
 * Automatically adapts to:
 *  - Fire OS 7 / 8 (Xiaomi TV F2 L55M7-FVEU): ADB loopback setup, Accessibility auto-repair,
 *    READ_LOGS, SYSTEM_ALERT_WINDOW, and Instant Home (homekeyd) — without disabling Amazon's launcher.
 *  - Pure Android TV / Google TV: native default Home app selection (zero ADB required).
 */
public class SetupActivity extends Activity {

    private final List<LinearLayout> actionRows = new ArrayList<LinearLayout>();
    private final List<Boolean> actionIsPrimary = new ArrayList<Boolean>();
    private final List<Boolean> actionIsWarn = new ArrayList<Boolean>();
    private final List<Runnable> actionRunners = new ArrayList<Runnable>();
    private int focusedIndex;

    private TvSetup tvSetup;
    private LinearLayout statusList;
    private ScrollView rightScroll;
    private LinearLayout actionsContainer;
    private TextView platformBadge;
    private TextView readinessBadge;
    private TextView subtitleView;
    private TextView pcCmdBox;

    private final Runnable fastHomeListener = new Runnable() {
        @Override public void run() {
            if (!isFinishing() && !isDestroyed()) refreshScreen();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TvTokens.initFonts(this);
        tvSetup = new TvSetup(this, new Runnable() {
            @Override public void run() { showComputerSetupDialog(); }
        });
        buildUi();
        FastHome.setListener(fastHomeListener);
    }

    @Override
    protected void onResume() {
        super.onResume();
        TvSetup.reconnectVpn(this);
        if (PlatformDetector.isFireOs(this)) {
            if (Repair.allowed(this)) Repair.ensureServiceOn(this);
            FastHome.ensure(this, "setup opened");
        }
        refreshScreen();
    }

    @Override
    protected void onDestroy() {
        FastHome.setListener(null);
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        boolean ok = resultCode == RESULT_OK;
        if (requestCode == TvSetup.VPN_REQUEST) {
            tvSetup.vpnAnswered(ok);
        } else if (requestCode == FastHome.VPN_REQUEST) {
            FastHome.vpnAnswered(this, ok);
        } else if (requestCode == UndoSetup.VPN_REQUEST) {
            UndoSetup.vpnAnswered(this, ok, new Runnable() {
                @Override public void run() { showComputerUndoDialog(); }
            });
        } else if (requestCode == AndroidTvHomeSetup.VPN_ENABLE_REQUEST
                || requestCode == AndroidTvHomeSetup.VPN_RESTORE_REQUEST) {
            AndroidTvHomeSetup.vpnAnswered(this, requestCode, ok, new Runnable() {
                @Override public void run() { refreshScreen(); }
            });
        }
        refreshScreen();
    }

    private void buildUi() {
        int safeX = Math.round(getResources().getDisplayMetrics().widthPixels * 0.05f);
        int safeY = Math.round(getResources().getDisplayMetrics().heightPixels * 0.04f);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(TvTokens.BG_CANVAS);

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(safeX, safeY, safeX, TvTokens.dp(this, 18));

        android.widget.ImageView brandMark = new android.widget.ImageView(this);
        brandMark.setImageResource(R.drawable.ic_launcher_foreground);
        brandMark.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams bmLp = new LinearLayout.LayoutParams(TvTokens.dp(this, 52), TvTokens.dp(this, 32));
        bmLp.rightMargin = TvTokens.dp(this, 18);
        header.addView(brandMark, bmLp);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText(I18n.setupPageTitle(this));
        title.setTextColor(TvTokens.TEXT_PRIMARY);
        title.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
        title.setTextSize(26);
        title.setLetterSpacing(-0.02f);
        titleCol.addView(title);

        subtitleView = new TextView(this);
        subtitleView.setTextColor(TvTokens.TEXT_SECONDARY);
        subtitleView.setTextSize(13.5f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = TvTokens.dp(this, 4);
        titleCol.addView(subtitleView, slp);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout devicePill = new LinearLayout(this);
        devicePill.setOrientation(LinearLayout.HORIZONTAL);
        devicePill.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable pbg = new GradientDrawable();
        pbg.setColor(TvTokens.SURFACE_1);
        pbg.setCornerRadius(TvTokens.dpf(this, 999));
        pbg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_STRONG);
        devicePill.setBackground(pbg);
        devicePill.setPadding(TvTokens.dp(this, 14), TvTokens.dp(this, 7), TvTokens.dp(this, 14), TvTokens.dp(this, 7));

        View devDot = new View(this);
        GradientDrawable devDbg = new GradientDrawable();
        devDbg.setShape(GradientDrawable.OVAL);
        devDbg.setColor(TvTokens.STATUS_OK);
        devDot.setBackground(devDbg);
        LinearLayout.LayoutParams ddLp = new LinearLayout.LayoutParams(TvTokens.dp(this, 7), TvTokens.dp(this, 7));
        ddLp.rightMargin = TvTokens.dp(this, 8);
        devicePill.addView(devDot, ddLp);

        platformBadge = new TextView(this);
        platformBadge.setTextSize(11.5f);
        platformBadge.setTypeface(TvTokens.FONT_MONO);
        platformBadge.setTextColor(TvTokens.TEXT_SECONDARY);
        devicePill.addView(platformBadge);
        header.addView(devicePill);
        outer.addView(header);

        // Header bottom hairline
        View hdrDivider = new View(this);
        hdrDivider.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        outer.addView(hdrDivider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, TvTokens.dp(this, 1)));

        // Two-column body: Left = Live Status Card + note, Right = Action Cards
        LinearLayout columns = new LinearLayout(this);
        columns.setOrientation(LinearLayout.HORIZONTAL);
        columns.setPadding(safeX, TvTokens.dp(this, 24), safeX, TvTokens.dp(this, 18));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);

        // Left Column (Status Card + Safety Note)
        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);

        LinearLayout leftCard = createPanelCard();
        LinearLayout leftHeader = new LinearLayout(this);
        leftHeader.setOrientation(LinearLayout.HORIZONTAL);
        leftHeader.setGravity(Gravity.CENTER_VERTICAL);

        TextView leftHeading = new TextView(this);
        leftHeading.setText(I18n.setupStatusHeading(this));
        leftHeading.setTextColor(TvTokens.TEXT_TERTIARY);
        leftHeading.setTextSize(11);
        leftHeading.setTypeface(TvTokens.FONT_MONO_MED);
        leftHeading.setAllCaps(true);
        leftHeading.setLetterSpacing(0.12f);
        leftHeader.addView(leftHeading, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        readinessBadge = new TextView(this);
        readinessBadge.setTextSize(10f);
        readinessBadge.setTypeface(TvTokens.FONT_MONO_SEMI);
        readinessBadge.setLetterSpacing(0.06f);
        readinessBadge.setPadding(TvTokens.dp(this, 10), TvTokens.dp(this, 3), TvTokens.dp(this, 10), TvTokens.dp(this, 3));
        leftHeader.addView(readinessBadge);
        leftCard.addView(leftHeader);

        View lhDiv = new View(this);
        lhDiv.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        LinearLayout.LayoutParams lhDlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, TvTokens.dp(this, 1));
        lhDlp.topMargin = TvTokens.dp(this, 12);
        leftCard.addView(lhDiv, lhDlp);

        ScrollView statusScroll = new ScrollView(this);
        statusScroll.setVerticalScrollBarEnabled(false);
        statusScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        statusList = new LinearLayout(this);
        statusList.setOrientation(LinearLayout.VERTICAL);
        statusScroll.addView(statusList);
        LinearLayout.LayoutParams sllp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        sllp.topMargin = TvTokens.dp(this, 6);
        leftCard.addView(statusScroll, sllp);

        pcCmdBox = new TextView(this);
        pcCmdBox.setTextColor(TvTokens.TEXT_SECONDARY);
        pcCmdBox.setTypeface(TvTokens.FONT_MONO);
        pcCmdBox.setTextSize(8.2f);
        pcCmdBox.setLetterSpacing(-0.02f);
        pcCmdBox.setLineSpacing(TvTokens.dpf(this, 1.5f), 1f);
        GradientDrawable cbg = new GradientDrawable();
        cbg.setColor(TvTokens.BG_CANVAS);
        cbg.setCornerRadius(TvTokens.dpf(this, 10));
        cbg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_HAIRLINE);
        pcCmdBox.setBackground(cbg);
        pcCmdBox.setPadding(TvTokens.dp(this, 12), TvTokens.dp(this, 8), TvTokens.dp(this, 12), TvTokens.dp(this, 8));
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        boxLp.topMargin = TvTokens.dp(this, 10);
        leftCard.addView(pcCmdBox, boxLp);

        leftCol.addView(leftCard, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView foot = new TextView(this);
        foot.setText(PlatformDetector.isFireOs(this) ? I18n.setupFooterSafety(this) : I18n.setupFooterSafetyAtv(this));
        foot.setTextColor(TvTokens.TEXT_TERTIARY);
        foot.setTextSize(11.5f);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = TvTokens.dp(this, 12);
        leftCol.addView(foot, flp);

        LinearLayout.LayoutParams lcp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.46f);
        lcp.rightMargin = TvTokens.dp(this, 26);
        columns.addView(leftCol, lcp);

        // Right Column (Interactive Setup Actions)
        rightScroll = new ScrollView(this);
        rightScroll.setVerticalScrollBarEnabled(true);
        rightScroll.setScrollBarStyle(View.SCROLLBARS_OUTSIDE_OVERLAY);
        rightScroll.setClipToPadding(true);
        rightScroll.setClipChildren(true);
        rightScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        actionsContainer = new LinearLayout(this);
        actionsContainer.setOrientation(LinearLayout.VERTICAL);
        actionsContainer.setClipChildren(false);
        actionsContainer.setClipToPadding(false);
        actionsContainer.setPadding(TvTokens.dp(this, 6), TvTokens.dp(this, 4), TvTokens.dp(this, 10), TvTokens.dp(this, 20));
        rightScroll.addView(actionsContainer);
        columns.addView(rightScroll, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.54f));

        outer.addView(columns, clp);

        // Unified Bottom Hint Bar
        View ftrDivider = new View(this);
        ftrDivider.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        outer.addView(ftrDivider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, TvTokens.dp(this, 1)));

        LinearLayout footerBar = new LinearLayout(this);
        footerBar.setOrientation(LinearLayout.HORIZONTAL);
        footerBar.setGravity(Gravity.CENTER_VERTICAL);
        footerBar.setPadding(safeX, TvTokens.dp(this, 14), safeX, safeY);

        LinearLayout hintsRow = new LinearLayout(this);
        hintsRow.setOrientation(LinearLayout.HORIZONTAL);
        hintsRow.setGravity(Gravity.CENTER_VERTICAL);
        addFooterHint(hintsRow, I18n.hintArrows(this), I18n.hintNavigate(this));
        addFooterHint(hintsRow, "OK", I18n.hintSelect(this));
        addFooterHint(hintsRow, I18n.hintBackKey(this), I18n.hintReturn(this));
        footerBar.addView(hintsRow, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView brand = new TextView(this);
        brand.setText("Onyx Launcher");
        brand.setTextColor(TvTokens.TEXT_TERTIARY);
        brand.setTypeface(TvTokens.FONT_MONO);
        brand.setTextSize(11.5f);
        brand.setLetterSpacing(0.04f);
        footerBar.addView(brand);

        outer.addView(footerBar);

        root.addView(outer, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    private void addFooterHint(LinearLayout parent, String key, String label) {
        TextView b = new TextView(this);
        b.setText(key);
        b.setTextColor(TvTokens.TEXT_PRIMARY);
        b.setTypeface(TvTokens.FONT_MONO_MED);
        b.setTextSize(10f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_1);
        bg.setCornerRadius(TvTokens.dpf(this, 6));
        bg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_STRONG);
        b.setBackground(bg);
        b.setPadding(TvTokens.dp(this, 8), TvTokens.dp(this, 3), TvTokens.dp(this, 8), TvTokens.dp(this, 3));
        parent.addView(b);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(TvTokens.TEXT_SECONDARY);
        l.setTypeface(TvTokens.FONT_REGULAR);
        l.setTextSize(12f);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        llp.leftMargin = TvTokens.dp(this, 7);
        llp.rightMargin = TvTokens.dp(this, 20);
        parent.addView(l, llp);
    }

    private LinearLayout createPanelCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_1);
        bg.setCornerRadius(TvTokens.dpf(this, 16));
        bg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_HAIRLINE);
        card.setBackground(bg);
        card.setPadding(TvTokens.dp(this, 18), TvTokens.dp(this, 14), TvTokens.dp(this, 18), TvTokens.dp(this, 14));
        return card;
    }

    private void refreshScreen() {
        boolean fireOs = PlatformDetector.isFireOs(this);
        platformBadge.setText(PlatformDetector.deviceLabel() + " · " + (fireOs ? "Fire OS" : "Android TV"));

        statusList.removeAllViews();
        actionsContainer.removeAllViews();
        actionRows.clear();
        actionIsPrimary.clear();
        actionIsWarn.clear();
        actionRunners.clear();

        if (fireOs) {
            subtitleView.setText(it.minimal.tvlauncher.data.I18n.setupSubtitleFire(this));
            boolean adb = TvSetup.adbOn(this);
            boolean writeSecure = Repair.allowed(this);
            boolean readLogs = PlatformDetector.hasReadLogs(this);
            boolean overlay = PlatformDetector.hasSystemAlertWindow(this);
            boolean accRunning = RedirectService.isRunning();
            boolean fastRunning = FastHome.running();
            boolean ready = fastRunning || (writeSecure && accRunning);
            updateReadinessBadge(ready);

            addStatusRow(I18n.statusAdb(this), adb ? I18n.statusOn(this) : I18n.statusOff(this), adb ? TvTokens.STATUS_OK : TvTokens.STATUS_ERR);
            addStatusRow(I18n.statusWriteSecure(this), writeSecure ? I18n.statusGranted(this) : I18n.statusMissing(this),
                    writeSecure ? TvTokens.STATUS_OK : TvTokens.STATUS_WARN);
            addStatusRow(I18n.statusReadLogs(this), readLogs ? I18n.statusGranted(this) : I18n.statusMissing(this),
                    readLogs ? TvTokens.STATUS_OK : TvTokens.STATUS_WARN);
            addStatusRow(I18n.statusOverlay(this), overlay ? I18n.statusGranted(this) : I18n.statusMissing(this),
                    overlay ? TvTokens.STATUS_OK : TvTokens.STATUS_WARN);
            addStatusRow(I18n.statusAccessibility(this), accRunning ? I18n.statusRunning(this) : (Repair.serviceOn(this) ? I18n.statusEnabled(this) : I18n.statusStopped(this)),
                    accRunning ? TvTokens.STATUS_OK : TvTokens.STATUS_WARN);
            addStatusRow(I18n.statusInstantHome(this), FastHome.describe(this),
                    fastRunning ? TvTokens.STATUS_OK : (FastHome.starting() ? TvTokens.STATUS_WARN : TvTokens.STATUS_ERR));

            String ip = PlatformDetector.getLocalIpAddress();
            pcCmdBox.setVisibility(View.VISIBLE);
            pcCmdBox.setText(I18n.setupPcCmdLabel(this) + "\n"
                    + "adb connect " + ip + ":5555\n"
                    + SetupScript.COMMAND);

            if (ready) {
                addSectionHeading(I18n.setupSectionReady(this), false);
                addPrimaryActionRow(TvIcons.CHECK,
                        I18n.setupOpenLauncher(this),
                        I18n.setupOpenLauncherDesc(this),
                        new Runnable() { @Override public void run() { finishOnboardingAndOpenLauncher(); } });

                addSectionHeading(I18n.setupSectionBackup(this), true);
                addActionRow(TvIcons.PLAY,
                        fastRunning ? I18n.actInstantRestart(this) : I18n.actInstantStart(this),
                        I18n.actInstantDesc(this),
                        new Runnable() { @Override public void run() {
                            FastHome.startWithVpnPrompt(SetupActivity.this, new Runnable() {
                                @Override public void run() { refreshScreen(); }
                            });
                        } });
                addActionRow(TvIcons.SHIELD,
                        I18n.actFireAutoRerun(this),
                        I18n.actFireAutoDesc(this),
                        new Runnable() { @Override public void run() { tvSetup.start(); } });
            } else {
                addSectionHeading(I18n.setupSectionSetup(this), false);
                addActionRow(TvIcons.SHIELD,
                        writeSecure ? I18n.actFireAutoRerun(this) : I18n.actFireAutoStart(this),
                        I18n.actFireAutoDesc(this),
                        new Runnable() { @Override public void run() { tvSetup.start(); } });
                addActionRow(TvIcons.PLAY,
                        fastRunning ? I18n.actInstantRestart(this) : I18n.actInstantStart(this),
                        I18n.actInstantDesc(this),
                        new Runnable() { @Override public void run() {
                            FastHome.startWithVpnPrompt(SetupActivity.this, new Runnable() {
                                @Override public void run() { refreshScreen(); }
                            });
                        } });
                addActionRow(TvIcons.CHECK,
                        I18n.setupOpenLauncher(this),
                        I18n.setupOpenLauncherDesc(this),
                        TvTokens.STATUS_OK,
                        new Runnable() { @Override public void run() { finishOnboardingAndOpenLauncher(); } });

                addSectionHeading(I18n.setupSectionBackup(this), true);
            }

            addActionRow(TvIcons.SETTINGS,
                    I18n.actDevOptsTitle(this),
                    I18n.actDevOptsDescFire(this),
                    new Runnable() { @Override public void run() { TvSetup.openDeveloperOptions(SetupActivity.this); } });

            addActionRow(TvIcons.INFO,
                    I18n.actPcCmdsTitle(this),
                    I18n.actPcCmdsDesc(this),
                    new Runnable() { @Override public void run() { showComputerSetupDialog(); } });

            if (Repair.setUp(this)) {
                addActionRow(TvIcons.HOME,
                        I18n.actUndoFireTitle(this),
                        I18n.actUndoFireDesc(this),
                        TvTokens.STATUS_WARN,
                        new Runnable() { @Override public void run() {
                            UndoSetup.selected(SetupActivity.this, new Runnable() {
                                @Override public void run() { showComputerUndoDialog(); }
                            });
                        } });
            }
        } else {
            // Pure Android TV / Google TV path — automatic local loopback ADB setup & rollback
            subtitleView.setText(I18n.setupSubtitleAtv(this));
            boolean adb = TvSetup.adbOn(this);
            boolean isDefault = PlatformDetector.isDefaultHomeApp(this);
            boolean stockDisabled = AndroidTvHomeSetup.isStockLauncherDisabled(this);
            boolean ready = isDefault && stockDisabled;
            updateReadinessBadge(isDefault);
            addStatusRow(I18n.statusPlatform(this), PlatformDetector.osLabel(this), TvTokens.STATUS_OK);
            addStatusRow(I18n.statusAdb(this), adb ? I18n.statusOn(this) : I18n.statusOff(this), adb ? TvTokens.STATUS_OK : TvTokens.STATUS_WARN);
            addStatusRow(I18n.statusStockLauncher(this), stockDisabled ? I18n.statusStockDisabled(this) : I18n.statusOn(this),
                    stockDisabled ? TvTokens.STATUS_OK : TvTokens.TEXT_SECONDARY);
            addStatusRow(I18n.statusDefaultLauncher(this), isDefault ? "Onyx Launcher" : I18n.statusOtherLauncher(this),
                    isDefault ? TvTokens.STATUS_OK : TvTokens.STATUS_WARN);

            String ip = PlatformDetector.getLocalIpAddress();
            pcCmdBox.setVisibility(View.VISIBLE);
            pcCmdBox.setText(I18n.setupPcCmdLabel(this) + "\n"
                    + "adb connect " + ip + ":5555\n"
                    + AndroidTvHomeSetup.SETUP_COMMAND);

            if (ready) {
                addSectionHeading(I18n.setupSectionReady(this), false);
                addPrimaryActionRow(TvIcons.CHECK,
                        I18n.setupOpenLauncher(this),
                        I18n.setupOpenLauncherDesc(this),
                        new Runnable() { @Override public void run() { finishOnboardingAndOpenLauncher(); } });

                addSectionHeading(I18n.setupSectionBackup(this), true);
                addActionRow(TvIcons.HOME,
                        I18n.actAtvAutoRerun(this),
                        I18n.actAtvAutoDesc(this),
                        new Runnable() {
                            @Override public void run() {
                                AndroidTvHomeSetup.startEnable(SetupActivity.this, new Runnable() {
                                    @Override public void run() { refreshScreen(); }
                                });
                            }
                        });
            } else {
                addSectionHeading(I18n.setupSectionSetup(this), false);
                if (!adb) {
                    addActionRow(TvIcons.SETTINGS,
                            I18n.actDevOptsTitle(this),
                            I18n.actDevOptsDescAtv(this),
                            new Runnable() { @Override public void run() { TvSetup.openDeveloperOptions(SetupActivity.this); } });
                }
                addActionRow(TvIcons.HOME,
                        I18n.actAtvAutoStart(this),
                        I18n.actAtvAutoDesc(this),
                        new Runnable() {
                            @Override public void run() {
                                AndroidTvHomeSetup.startEnable(SetupActivity.this, new Runnable() {
                                    @Override public void run() { refreshScreen(); }
                                });
                            }
                        });
                addActionRow(TvIcons.CHECK,
                        I18n.setupOpenLauncher(this),
                        I18n.setupOpenLauncherDesc(this),
                        TvTokens.STATUS_OK,
                        new Runnable() { @Override public void run() { finishOnboardingAndOpenLauncher(); } });

                addSectionHeading(I18n.setupSectionBackup(this), true);
            }

            addActionRow(TvIcons.INFO,
                    I18n.actPcCmdsTitle(this),
                    I18n.actPcCmdsDesc(this),
                    new Runnable() { @Override public void run() { AndroidTvHomeSetup.showComputerSetupDialog(SetupActivity.this); } });

            if (stockDisabled) {
                addActionRow(TvIcons.HOME,
                        I18n.actAtvRestoreTitle(this),
                        I18n.actAtvRestoreDesc(this),
                        TvTokens.STATUS_WARN,
                        new Runnable() {
                            @Override public void run() {
                                AndroidTvHomeSetup.startRestore(SetupActivity.this, new Runnable() {
                                    @Override public void run() { refreshScreen(); }
                                });
                            }
                        });
            }
        }

        setFocusedIndex(Math.min(focusedIndex, Math.max(0, actionRows.size() - 1)));
    }

    private void addStatusRow(String label, String value, int color) {
        boolean compact = PlatformDetector.isFireOs(this);
        LinearLayout row = new LinearLayout(this);
        row.setFocusable(false);
        row.setFocusableInTouchMode(false);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int vPad = TvTokens.dp(this, compact ? 4 : 7);
        row.setPadding(0, vPad, 0, vPad);

        View dot = new View(this);
        GradientDrawable dbg = new GradientDrawable();
        dbg.setShape(GradientDrawable.OVAL);
        dbg.setColor(color);
        dot.setBackground(dbg);
        int dotSize = TvTokens.dp(this, compact ? 6.5f : 8f);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dotSize, dotSize);
        dlp.rightMargin = TvTokens.dp(this, 9);
        row.addView(dot, dlp);

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(TvTokens.TEXT_SECONDARY);
        lbl.setTextSize(compact ? 11.5f : 13f);
        lbl.setSingleLine(true);
        lbl.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        llp.rightMargin = TvTokens.dp(this, 10);
        row.addView(lbl, llp);

        TextView val = new TextView(this);
        val.setText(value);
        val.setTextColor(color);
        val.setTypeface(TvTokens.FONT_MEDIUM);
        val.setTextSize(compact ? 11f : 12f);
        val.setSingleLine(true);
        val.setEllipsize(android.text.TextUtils.TruncateAt.END);
        val.setGravity(Gravity.END);
        val.setMaxWidth(TvTokens.dp(this, 185));
        row.addView(val);

        statusList.addView(row);
    }

    private void addSectionHeading(String text, boolean hasTopGap) {
        TextView heading = new TextView(this);
        heading.setText(text);
        heading.setTextColor(TvTokens.TEXT_TERTIARY);
        heading.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
        heading.setTextSize(10.5f);
        heading.setAllCaps(true);
        heading.setLetterSpacing(0.10f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = hasTopGap ? TvTokens.dp(this, 10) : 0;
        hlp.bottomMargin = TvTokens.dp(this, 8);
        hlp.leftMargin = TvTokens.dp(this, 2);
        actionsContainer.addView(heading, hlp);
    }

    private void addPrimaryActionRow(int iconId, String title, String desc, final Runnable action) {
        final int idx = actionRows.size();
        LinearLayout row = new LinearLayout(this);
        row.setFocusable(false);
        row.setFocusableInTouchMode(false);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.ACCENT);
        bg.setCornerRadius(TvTokens.dpf(this, 14));
        bg.setStroke(TvTokens.dp(this, 2), TvTokens.ACCENT);
        row.setBackground(bg);
        row.setPadding(TvTokens.dp(this, 18), TvTokens.dp(this, 14), TvTokens.dp(this, 18), TvTokens.dp(this, 14));

        View icon = TvIcons.iconView(this, iconId, TvTokens.TEXT_INVERSE, 24);
        LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) icon.getLayoutParams();
        ilp.rightMargin = TvTokens.dp(this, 16);
        row.addView(icon, ilp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(TvTokens.TEXT_INVERSE);
        t.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
        t.setTextSize(17.5f);
        textCol.addView(t);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextColor(TvTokens.TEXT_INVERSE_MUTED);
        d.setTypeface(TvTokens.FONT_REGULAR);
        d.setTextSize(13f);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = TvTokens.dp(this, 2);
        textCol.addView(d, dlp);
        row.addView(textCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setFocusedIndex(idx);
                action.run();
            }
        });

        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = TvTokens.dp(this, 14);
        actionsContainer.addView(row, rlp);
        actionRows.add(row);
        actionIsPrimary.add(Boolean.TRUE);
        actionIsWarn.add(Boolean.FALSE);
        actionRunners.add(action);
    }

    private void addActionRow(int iconId, String title, String desc, final Runnable action) {
        addActionRow(iconId, title, desc, TvTokens.TEXT_SECONDARY, action);
    }

    private void addActionRow(int iconId, String title, String desc, int iconColor, final Runnable action) {
        final int idx = actionRows.size();
        boolean isWarn = iconColor == TvTokens.STATUS_WARN;
        LinearLayout row = new LinearLayout(this);
        row.setFocusable(false);
        row.setFocusableInTouchMode(false);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_1);
        bg.setCornerRadius(TvTokens.dpf(this, 10));
        bg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_HAIRLINE);
        row.setBackground(bg);
        row.setPadding(TvTokens.dp(this, 14), TvTokens.dp(this, 11), TvTokens.dp(this, 14), TvTokens.dp(this, 11));

        FrameLayout iconWrap = new FrameLayout(this);
        GradientDrawable iwb = new GradientDrawable();
        iwb.setColor(isWarn ? TvTokens.STATUS_WARN_BG : TvTokens.SURFACE_2);
        iwb.setCornerRadius(TvTokens.dpf(this, 6));
        iwb.setStroke(TvTokens.dp(this, 1), isWarn ? TvTokens.STATUS_WARN_BORDER : TvTokens.BORDER_HAIRLINE);
        iconWrap.setBackground(iwb);

        View icon = TvIcons.iconView(this, iconId, isWarn ? TvTokens.STATUS_WARN : iconColor, 20);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(TvTokens.dp(this, 20), TvTokens.dp(this, 20));
        ilp.gravity = Gravity.CENTER;
        iconWrap.addView(icon, ilp);

        LinearLayout.LayoutParams iwlp = new LinearLayout.LayoutParams(TvTokens.dp(this, 42), TvTokens.dp(this, 42));
        iwlp.rightMargin = TvTokens.dp(this, 14);
        row.addView(iconWrap, iwlp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(TvTokens.TEXT_PRIMARY);
        t.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
        t.setTextSize(15f);
        textCol.addView(t);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextColor(TvTokens.TEXT_TERTIARY);
        d.setTextSize(12.5f);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = TvTokens.dp(this, 2);
        textCol.addView(d, dlp);
        row.addView(textCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setFocusedIndex(idx);
                action.run();
            }
        });

        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = TvTokens.dp(this, 10);
        actionsContainer.addView(row, rlp);
        actionRows.add(row);
        actionIsPrimary.add(Boolean.FALSE);
        actionIsWarn.add(Boolean.valueOf(isWarn));
        actionRunners.add(action);
    }

    private void updateReadinessBadge(boolean ready) {
        if (readinessBadge == null) return;
        readinessBadge.setText(ready ? I18n.setupReadyBadge(this) : I18n.setupPendingBadge(this));
        int fg = ready ? TvTokens.STATUS_OK : TvTokens.STATUS_WARN;
        readinessBadge.setTextColor(fg);
        GradientDrawable rbg = new GradientDrawable();
        rbg.setColor(ready ? TvTokens.STATUS_OK_BG : TvTokens.STATUS_WARN_BG);
        rbg.setCornerRadius(TvTokens.dpf(this, 6));
        rbg.setStroke(TvTokens.dp(this, 1), ready ? TvTokens.STATUS_OK_BORDER : TvTokens.STATUS_WARN_BORDER);
        readinessBadge.setBackground(rbg);
    }

    private void setFocusedIndex(int idx) {
        if (actionRows.isEmpty()) return;
        focusedIndex = Math.max(0, Math.min(idx, actionRows.size() - 1));
        for (int i = 0; i < actionRows.size(); i++) {
            boolean f = i == focusedIndex;
            boolean primary = i < actionIsPrimary.size() && Boolean.TRUE.equals(actionIsPrimary.get(i));
            boolean warn = i < actionIsWarn.size() && Boolean.TRUE.equals(actionIsWarn.get(i));
            LinearLayout r = actionRows.get(i);
            GradientDrawable bg = (GradientDrawable) r.getBackground();
            if (primary) {
                bg.setColor(f ? TvTokens.ACCENT_HOVER : TvTokens.ACCENT);
                bg.setStroke(TvTokens.dp(this, f ? 2.5f : 2f), f ? TvTokens.FOCUS_RING : TvTokens.ACCENT);
            } else if (f) {
                bg.setColor(TvTokens.SURFACE_3);
                bg.setStroke(TvTokens.dp(this, 1.8f), warn ? TvTokens.STATUS_WARN : TvTokens.FOCUS_RING);
            } else {
                bg.setColor(TvTokens.SURFACE_1);
                bg.setStroke(TvTokens.dp(this, 1f), TvTokens.BORDER_HAIRLINE);
            }
            r.animate().scaleX(f ? 1.012f : 1f).scaleY(f ? 1.012f : 1f)
                    .setDuration(TvTokens.DURATION_FOCUS).setInterpolator(TvTokens.EASE_TV).start();
        }
        scrollToFocused();
    }

    private void scrollToFocused() {
        if (rightScroll == null || actionRows.isEmpty() || focusedIndex < 0 || focusedIndex >= actionRows.size()) return;
        final LinearLayout target = actionRows.get(focusedIndex);
        target.post(new Runnable() {
            @Override public void run() {
                if (rightScroll == null) return;
                int vh = rightScroll.getHeight();
                if (vh <= 0) return;
                int pad = TvTokens.dp(SetupActivity.this, 16);
                int top = target.getTop() - pad;
                int bottom = target.getBottom() + pad;
                int sy = rightScroll.getScrollY();
                if (focusedIndex == 0) {
                    rightScroll.smoothScrollTo(0, 0);
                } else if (top < sy) {
                    rightScroll.smoothScrollTo(0, Math.max(0, top));
                } else if (bottom > sy + vh) {
                    rightScroll.smoothScrollTo(0, bottom - vh);
                }
            }
        });
    }

    private void finishOnboardingAndOpenLauncher() {
        LauncherPrefs.setOnboardingDone(this, true);
        startActivity(new Intent(this, LauncherActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
        finish();
    }

    private void openDefaultHomeSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            Toast.makeText(this, "Apri Impostazioni > App predefinite > Home", Toast.LENGTH_LONG).show();
        }
    }

    private void showComputerSetupDialog() {
        String ip = PlatformDetector.getLocalIpAddress();
        TvSetup.showAdbCommandsDialog(this,
                I18n.dlgPcSetupFireTitle(this),
                I18n.actPcCmdsDesc(this),
                new String[]{
                        "# 1. Connect to TV",
                        "# 2. Grant permissions & setup",
                        "# 3. Start Instant Home (optional)"
                },
                new String[]{
                        "adb connect " + ip + ":5555",
                        SetupScript.COMMAND,
                        FastHome.COMMAND
                });
    }

    private void showComputerUndoDialog() {
        String ip = PlatformDetector.getLocalIpAddress();
        TvSetup.showAdbCommandsDialog(this,
                I18n.dlgPcUndoFireTitle(this),
                I18n.actUndoFireDesc(this),
                new String[]{
                        "# 1. Connect to TV",
                        "# 2. Restore original Amazon Home"
                },
                new String[]{
                        "adb connect " + ip + ":5555",
                        UndoSetup.COMMAND
                });
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        if (code == KeyEvent.KEYCODE_DPAD_UP
                || code == KeyEvent.KEYCODE_DPAD_DOWN
                || code == KeyEvent.KEYCODE_DPAD_CENTER
                || code == KeyEvent.KEYCODE_ENTER
                || code == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                return onKeyDown(code, event);
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
                setFocusedIndex(focusedIndex - 1);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                setFocusedIndex(focusedIndex + 1);
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                if (focusedIndex >= 0 && focusedIndex < actionRunners.size()) {
                    actionRunners.get(focusedIndex).run();
                }
                return true;
            case KeyEvent.KEYCODE_BACK:
                finishOnboardingAndOpenLauncher();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
