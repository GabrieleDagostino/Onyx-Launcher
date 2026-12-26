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
    private final List<Runnable> actionRunners = new ArrayList<Runnable>();
    private int focusedIndex;

    private TvSetup tvSetup;
    private LinearLayout statusList;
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
        AmbientBackdropView bg = new AmbientBackdropView(this);
        bg.setAccentColor(TvTokens.withAlpha(TvTokens.STATUS_OK, 0.14f));
        root.addView(bg, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(safeX, safeY, safeX, safeY);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText(I18n.setupPageTitle(this));
        title.setTextColor(TvTokens.TEXT_PRIMARY);
        title.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
        title.setTextSize(28);
        title.setLetterSpacing(-0.025f);
        titleCol.addView(title);

        subtitleView = new TextView(this);
        subtitleView.setTextColor(TvTokens.TEXT_SECONDARY);
        subtitleView.setTextSize(13.5f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = TvTokens.dp(this, 4);
        titleCol.addView(subtitleView, slp);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        platformBadge = new TextView(this);
        platformBadge.setTextSize(11.5f);
        platformBadge.setTypeface(TvTokens.FONT_MEDIUM);
        platformBadge.setTextColor(TvTokens.TEXT_PRIMARY);
        GradientDrawable pbg = new GradientDrawable();
        pbg.setColor(TvTokens.SURFACE_CARD);
        pbg.setCornerRadius(TvTokens.dpf(this, 999));
        pbg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_HOVER);
        platformBadge.setBackground(pbg);
        platformBadge.setPadding(TvTokens.dp(this, 14), TvTokens.dp(this, 6), TvTokens.dp(this, 14), TvTokens.dp(this, 6));
        header.addView(platformBadge);
        shell.addView(header);

        // Two-column body: Left = Live Status Checklist, Right = Action Cards
        LinearLayout columns = new LinearLayout(this);
        columns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        clp.topMargin = TvTokens.dp(this, 22);

        // Left Card (Status Checklist)
        LinearLayout leftCard = createPanelCard();
        LinearLayout leftHeader = new LinearLayout(this);
        leftHeader.setOrientation(LinearLayout.HORIZONTAL);
        leftHeader.setGravity(Gravity.CENTER_VERTICAL);

        TextView leftHeading = new TextView(this);
        leftHeading.setText(I18n.setupStatusHeading(this));
        leftHeading.setTextColor(TvTokens.TEXT_MUTED);
        leftHeading.setTextSize(12);
        leftHeading.setTypeface(TvTokens.FONT_BOLD);
        leftHeading.setAllCaps(true);
        leftHeading.setLetterSpacing(0.06f);
        leftHeader.addView(leftHeading, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        readinessBadge = new TextView(this);
        readinessBadge.setTextSize(10.5f);
        readinessBadge.setTypeface(TvTokens.FONT_MONO_SEMI);
        readinessBadge.setLetterSpacing(0.04f);
        readinessBadge.setPadding(TvTokens.dp(this, 10), TvTokens.dp(this, 3), TvTokens.dp(this, 10), TvTokens.dp(this, 3));
        leftHeader.addView(readinessBadge);
        leftCard.addView(leftHeader);

        statusList = new LinearLayout(this);
        statusList.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams sllp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sllp.topMargin = TvTokens.dp(this, 14);
        leftCard.addView(statusList, sllp);

        View spacer = new View(this);
        leftCard.addView(spacer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        pcCmdBox = new TextView(this);
        pcCmdBox.setTextColor(TvTokens.TEXT_SECONDARY);
        pcCmdBox.setTypeface(TvTokens.FONT_MONO);
        pcCmdBox.setTextSize(8.9f);
        pcCmdBox.setLetterSpacing(-0.02f);
        pcCmdBox.setLineSpacing(TvTokens.dpf(this, 2), 1f);
        GradientDrawable cbg = new GradientDrawable();
        cbg.setColor(TvTokens.BG_CANVAS);
        cbg.setCornerRadius(TvTokens.dpf(this, 10));
        cbg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_HAIRLINE);
        pcCmdBox.setBackground(cbg);
        pcCmdBox.setPadding(TvTokens.dp(this, 12), TvTokens.dp(this, 10), TvTokens.dp(this, 12), TvTokens.dp(this, 10));
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        boxLp.topMargin = TvTokens.dp(this, 14);
        leftCard.addView(pcCmdBox, boxLp);

        LinearLayout.LayoutParams lcp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.46f);
        lcp.rightMargin = TvTokens.dp(this, 18);
        columns.addView(leftCard, lcp);

        // Right Card (Interactive Setup Actions)
        ScrollView rightScroll = new ScrollView(this);
        rightScroll.setVerticalScrollBarEnabled(false);
        rightScroll.setClipToPadding(false);
        rightScroll.setClipChildren(false);
        rightScroll.setPadding(TvTokens.dp(this, 6), 0, TvTokens.dp(this, 6), TvTokens.dp(this, 16));
        actionsContainer = new LinearLayout(this);
        actionsContainer.setOrientation(LinearLayout.VERTICAL);
        actionsContainer.setClipChildren(false);
        rightScroll.addView(actionsContainer);
        columns.addView(rightScroll, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.54f));

        shell.addView(columns, clp);

        // Footer safety note
        TextView foot = new TextView(this);
        foot.setText(PlatformDetector.isFireOs(this) ? I18n.setupFooterSafety(this) : I18n.setupFooterSafetyAtv(this));
        foot.setTextColor(TvTokens.TEXT_MUTED);
        foot.setTextSize(11.5f);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = TvTokens.dp(this, 14);
        shell.addView(foot, flp);

        root.addView(shell, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    private LinearLayout createPanelCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_1);
        bg.setCornerRadius(TvTokens.dpf(this, 16));
        bg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_HAIRLINE);
        card.setBackground(bg);
        card.setPadding(TvTokens.dp(this, 20), TvTokens.dp(this, 18), TvTokens.dp(this, 20), TvTokens.dp(this, 18));
        return card;
    }

    private void refreshScreen() {
        boolean fireOs = PlatformDetector.isFireOs(this);
        platformBadge.setText(PlatformDetector.deviceLabel() + " · " + (fireOs ? "Fire OS" : "Android TV"));

        statusList.removeAllViews();
        actionsContainer.removeAllViews();
        actionRows.clear();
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
                addActionRow(TvIcons.CHECK,
                        I18n.setupOpenLauncher(this),
                        I18n.setupOpenLauncherDesc(this),
                        TvTokens.STATUS_OK,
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
                addActionRow(TvIcons.CHECK,
                        I18n.setupOpenLauncher(this),
                        I18n.setupOpenLauncherDesc(this),
                        TvTokens.STATUS_OK,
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
        LinearLayout row = new LinearLayout(this);
        row.setFocusable(false);
        row.setFocusableInTouchMode(false);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, TvTokens.dp(this, 7), 0, TvTokens.dp(this, 7));

        View dot = new View(this);
        GradientDrawable dbg = new GradientDrawable();
        dbg.setShape(GradientDrawable.OVAL);
        dbg.setColor(color);
        dot.setBackground(dbg);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(TvTokens.dp(this, 8), TvTokens.dp(this, 8));
        dlp.rightMargin = TvTokens.dp(this, 10);
        row.addView(dot, dlp);

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(TvTokens.TEXT_SECONDARY);
        lbl.setTextSize(13);
        lbl.setSingleLine(true);
        lbl.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        llp.rightMargin = TvTokens.dp(this, 12);
        row.addView(lbl, llp);

        TextView val = new TextView(this);
        val.setText(value);
        val.setTextColor(color);
        val.setTypeface(TvTokens.FONT_MEDIUM);
        val.setTextSize(12);
        val.setSingleLine(true);
        val.setEllipsize(android.text.TextUtils.TruncateAt.END);
        val.setGravity(Gravity.END);
        val.setMaxWidth(TvTokens.dp(this, 190));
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

    private void addActionRow(int iconId, String title, String desc, final Runnable action) {
        addActionRow(iconId, title, desc, TvTokens.TEXT_PRIMARY, action);
    }

    private void addActionRow(int iconId, String title, String desc, int iconColor, final Runnable action) {
        final int idx = actionRows.size();
        LinearLayout row = new LinearLayout(this);
        row.setFocusable(false);
        row.setFocusableInTouchMode(false);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_1);
        bg.setCornerRadius(TvTokens.dpf(this, 12));
        bg.setStroke(TvTokens.dp(this, 1), TvTokens.BORDER_HAIRLINE);
        row.setBackground(bg);
        row.setPadding(TvTokens.dp(this, 18), TvTokens.dp(this, 14), TvTokens.dp(this, 18), TvTokens.dp(this, 14));

        View icon = TvIcons.iconView(this, iconId, iconColor, 20);
        LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) icon.getLayoutParams();
        ilp.rightMargin = TvTokens.dp(this, 14);
        row.addView(icon, ilp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(TvTokens.TEXT_PRIMARY);
        t.setTypeface(TvTokens.FONT_MEDIUM);
        t.setTextSize(15);
        textCol.addView(t);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextColor(TvTokens.TEXT_SECONDARY);
        d.setTextSize(12);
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
        actionRunners.add(action);
    }

    private void updateReadinessBadge(boolean ready) {
        if (readinessBadge == null) return;
        readinessBadge.setText(ready ? I18n.setupReadyBadge(this) : I18n.setupPendingBadge(this));
        int fg = ready ? TvTokens.STATUS_OK : TvTokens.STATUS_WARN;
        readinessBadge.setTextColor(fg);
        GradientDrawable rbg = new GradientDrawable();
        rbg.setColor(TvTokens.withAlpha(fg, 0.14f));
        rbg.setCornerRadius(TvTokens.dpf(this, 999));
        rbg.setStroke(TvTokens.dp(this, 1), TvTokens.withAlpha(fg, 0.38f));
        readinessBadge.setBackground(rbg);
    }

    private void setFocusedIndex(int idx) {
        if (actionRows.isEmpty()) return;
        focusedIndex = Math.max(0, Math.min(idx, actionRows.size() - 1));
        for (int i = 0; i < actionRows.size(); i++) {
            boolean f = i == focusedIndex;
            LinearLayout r = actionRows.get(i);
            GradientDrawable bg = (GradientDrawable) r.getBackground();
            bg.setColor(f ? TvTokens.SURFACE_2 : TvTokens.SURFACE_1);
            bg.setStroke(TvTokens.dp(this, f ? 2f : 1f), f ? TvTokens.FOCUS_RING : TvTokens.BORDER_HAIRLINE);
            r.animate().scaleX(f ? 1.015f : 1f).scaleY(f ? 1.015f : 1f)
                    .setDuration(TvTokens.DURATION_FOCUS).setInterpolator(TvTokens.EASE_TV).start();
            r.setElevation(f ? TvTokens.dpf(this, 10) : 0f);
        }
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
        TvSetup.dialog(this, I18n.dlgPcSetupFireTitle(this),
                I18n.dlgPcSetupFireMsg(this, ip, SetupScript.COMMAND, FastHome.COMMAND),
                null, null);
    }

    private void showComputerUndoDialog() {
        String ip = PlatformDetector.getLocalIpAddress();
        TvSetup.dialog(this, I18n.dlgPcUndoFireTitle(this),
                I18n.dlgPcRunCmd(this, ip, UndoSetup.COMMAND),
                null, null);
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
