package it.minimal.tvlauncher.redirect;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.VpnService;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import it.minimal.tvlauncher.data.I18n;
import it.minimal.tvlauncher.data.PlatformDetector;
import it.minimal.tvlauncher.redirect.adb.AdbClient;
import it.minimal.tvlauncher.redirect.adb.AdbVpnService;

/**
 * Automatic default-home setup & rollback for pure Android TV / Google TV devices.
 *
 * On Android TV 10+, stock launchers (e.g. com.google.android.tvlauncher) declare
 * priority=2, so `cmd package set-home-activity` alone does not override the Home
 * button. This helper reuses the app's local loopback ADB tunnel (no PC required,
 * no internet traffic) to safely run:
 *   - Enable:  pm disable-user --user 0 <stock> && cmd package set-home-activity <self>
 *   - Restore: pm enable <stock>
 *
 * Every disabled package is remembered in Prefs so rollback restores the exact prior state.
 */
public final class AndroidTvHomeSetup {
    public static final int VPN_ENABLE_REQUEST = 46;
    public static final int VPN_RESTORE_REQUEST = 47;

    public static final String SETUP_COMMAND = "adb shell \"content read --uri content://"
            + SetupScript.AUTHORITY + "/atv-setup | sh\"";
    public static final String UNDO_COMMAND = "adb shell \"content read --uri content://"
            + SetupScript.AUTHORITY + "/atv-undo | sh\"";

    private static final String TAG = RedirectService.TAG;
    private static final String KEY_DISABLED = "atv_disabled_launchers";
    private static final String DONE_ENABLE = "MINIMAL_TV_ATV_ENABLE_DONE";
    private static final String DONE_RESTORE = "MINIMAL_TV_ATV_RESTORE_DONE";

    private static final List<String> KNOWN_STOCK_LAUNCHERS = Arrays.asList(
            "com.google.android.tvlauncher",
            "com.google.android.apps.tv.launcherx",
            "com.google.android.leanbacklauncher"
    );

    private AndroidTvHomeSetup() {}

    /** Detects installed stock Android TV / Google TV launchers to disable on setup. */
    public static List<String> findInstalledStockLaunchers(Context c) {
        Set<String> found = new LinkedHashSet<String>();
        PackageManager pm = c.getPackageManager();
        for (String pkg : KNOWN_STOCK_LAUNCHERS) {
            if (isPackageInstalled(pm, pkg)) found.add(pkg);
        }
        try {
            Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            List<ResolveInfo> list = pm.queryIntentActivities(home, PackageManager.MATCH_DISABLED_COMPONENTS);
            for (ResolveInfo ri : list) {
                if (ri.activityInfo == null) continue;
                String pkg = ri.activityInfo.packageName;
                if (pkg == null || pkg.equals(c.getPackageName())) continue;
                String lower = pkg.toLowerCase();
                if (lower.contains("setting") || lower.contains("factorytest") || lower.contains("fallback")) continue;
                if (ri.priority > 0 && Launchers.isBuiltIn(c, pkg)) {
                    found.add(pkg);
                }
            }
        } catch (Exception ignored) {}
        return new ArrayList<String>(found);
    }

    /** Returns stock launcher packages currently disabled (saved in Prefs or detected via PackageManager). */
    public static List<String> findDisabledStockLaunchers(Context c) {
        Set<String> out = new LinkedHashSet<String>();
        String saved = Prefs.get(c).getString(KEY_DISABLED, "");
        if (saved != null && saved.length() > 0) {
            for (String s : saved.split(",")) {
                String p = s.trim();
                if (p.length() > 0) out.add(p);
            }
        }
        PackageManager pm = c.getPackageManager();
        for (String pkg : KNOWN_STOCK_LAUNCHERS) {
            if (isPackageDisabled(pm, pkg)) out.add(pkg);
        }
        return new ArrayList<String>(out);
    }

    public static boolean isStockLauncherDisabled(Context c) {
        return !findDisabledStockLaunchers(c).isEmpty();
    }

    private static boolean isPackageInstalled(PackageManager pm, String pkg) {
        try {
            pm.getPackageInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean isPackageDisabled(PackageManager pm, String pkg) {
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS);
            return ai != null && !ai.enabled;
        } catch (Exception e) {
            return false;
        }
    }

    /** Generates the shell script that sets this app as default Home and disables competing stock launchers. */
    public static String enableScript(Context c, boolean echoDone) {
        String myPkg = c.getPackageName();
        List<String> stocks = findInstalledStockLaunchers(c);
        StringBuilder sh = new StringBuilder();
        for (String pkg : stocks) {
            sh.append("pm disable-user --user 0 ").append(pkg).append(" >/dev/null 2>&1 || echo fail_disable:").append(pkg).append("; ");
        }
        sh.append("cmd package set-home-activity ").append(myPkg).append("/.LauncherActivity >/dev/null 2>&1 || echo fail_home; ");
        if (echoDone) {
            sh.append("echo ").append(DONE_ENABLE);
        } else {
            sh.append("echo 'Done. Onyx Launcher is now the default Home.'");
        }
        return sh.toString();
    }

    /** Generates the shell script that re-enables stock Android TV / Google TV launcher(s). */
    public static String restoreScript(Context c, boolean echoDone) {
        List<String> toEnable = findDisabledStockLaunchers(c);
        if (toEnable.isEmpty()) {
            toEnable = findInstalledStockLaunchers(c);
        }
        StringBuilder sh = new StringBuilder();
        for (String pkg : toEnable) {
            sh.append("(pm enable --user 0 ").append(pkg)
                    .append(" >/dev/null 2>&1 || pm enable ").append(pkg)
                    .append(" >/dev/null 2>&1 || echo fail_enable:").append(pkg).append("); ");
        }
        if (echoDone) {
            sh.append("echo ").append(DONE_RESTORE);
        } else {
            sh.append("echo 'Done. Original Android TV launcher restored.'");
        }
        return sh.toString();
    }

    public static void startEnable(final Activity a, final Runnable onStateChanged) {
        if (!TvSetup.adbOn(a)) {
            TvSetup.dialog(a,
                    I18n.dlgAdbRequiredTitle(a),
                    I18n.dlgAdbRequiredAtvMsg(a),
                    I18n.dlgOpenSettings(a), new Runnable() {
                        @Override public void run() { TvSetup.openDeveloperOptions(a); }
                    });
            return;
        }
        if (TvSetup.alwaysOnVpn(a) != null) {
            TvSetup.dialog(a,
                    I18n.dlgVpnBlockedTitle(a),
                    I18n.dlgVpnBlockedMsg(a),
                    I18n.dlgPcCommands(a), new Runnable() {
                        @Override public void run() { showComputerSetupDialog(a); }
                    });
            return;
        }
        List<String> stocks = findInstalledStockLaunchers(a);
        String targetList = stocks.isEmpty() ? I18n.statusStockLauncher(a) : TextUtils.join(", ", stocks);
        TvSetup.dialog2(a,
                I18n.dlgAtvEnableTitle(a),
                I18n.dlgAtvEnableMsg(a, targetList),
                I18n.dlgUsePc(a), new Runnable() {
                    @Override public void run() { showComputerSetupDialog(a); }
                },
                I18n.dlgConfigureNow(a), new Runnable() {
                    @Override public void run() { askForVpn(a, true, onStateChanged); }
                });
    }

    public static void startRestore(final Activity a, final Runnable onStateChanged) {
        if (!TvSetup.adbOn(a)) {
            TvSetup.dialog(a,
                    I18n.dlgAdbRequiredTitle(a),
                    I18n.dlgAdbRequiredAtvRestoreMsg(a),
                    I18n.dlgOpenSettings(a), new Runnable() {
                        @Override public void run() { TvSetup.openDeveloperOptions(a); }
                    });
            return;
        }
        if (TvSetup.alwaysOnVpn(a) != null) {
            TvSetup.dialog(a,
                    I18n.dlgVpnBlockedTitle(a),
                    I18n.dlgVpnBlockedRestoreMsg(a),
                    I18n.dlgPcCommands(a), new Runnable() {
                        @Override public void run() { showComputerUndoDialog(a); }
                    });
            return;
        }
        List<String> disabled = findDisabledStockLaunchers(a);
        String targetList = disabled.isEmpty() ? "com.google.android.tvlauncher" : TextUtils.join(", ", disabled);
        TvSetup.dialog2(a,
                I18n.dlgAtvRestoreTitle(a),
                I18n.dlgAtvRestoreMsg(a, targetList),
                I18n.dlgUsePc(a), new Runnable() {
                    @Override public void run() { showComputerUndoDialog(a); }
                },
                I18n.dlgRestoreNow(a), new Runnable() {
                    @Override public void run() { askForVpn(a, false, onStateChanged); }
                });
    }

    private static void askForVpn(Activity a, boolean enable, Runnable onStateChanged) {
        Intent ask;
        try {
            ask = VpnService.prepare(a);
        } catch (Exception e) {
            if (enable) showComputerSetupDialog(a);
            else showComputerUndoDialog(a);
            return;
        }
        if (ask == null) {
            if (enable) runEnable(a, onStateChanged);
            else runRestore(a, onStateChanged);
            return;
        }
        try {
            a.startActivityForResult(ask, enable ? VPN_ENABLE_REQUEST : VPN_RESTORE_REQUEST);
        } catch (Exception e) {
            if (enable) showComputerSetupDialog(a);
            else showComputerUndoDialog(a);
        }
    }

    public static void vpnAnswered(Activity a, int requestCode, boolean ok, Runnable onStateChanged) {
        boolean enable = requestCode == VPN_ENABLE_REQUEST;
        if (!ok) {
            Toast.makeText(a, I18n.toastConnCancelled(a), Toast.LENGTH_LONG).show();
            return;
        }
        if (enable) runEnable(a, onStateChanged);
        else runRestore(a, onStateChanged);
    }

    private static void runEnable(final Activity a, final Runnable onStateChanged) {
        final List<String> stocks = findInstalledStockLaunchers(a);
        List<String> commands = new ArrayList<String>();
        commands.add(enableScript(a, true));

        final boolean[] settled = new boolean[1];
        final Handler watchdog = new Handler(Looper.getMainLooper());
        final AlertDialog[] working = new AlertDialog[1];

        final Runnable cancelAction = new Runnable() {
            @Override public void run() {
                if (settled[0]) return;
                settled[0] = true;
                watchdog.removeCallbacksAndMessages(null);
                AdbVpnService.cancelCurrent();
                try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
                Toast.makeText(a, I18n.toastSetupCancelled(a), Toast.LENGTH_SHORT).show();
            }
        };

        if (!a.isFinishing() && !a.isDestroyed()) {
            working[0] = new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(I18n.dlgWorkingTitle(a))
                    .setMessage(I18n.dlgWorkingMsg(a))
                    .setCancelable(true)
                    .setNegativeButton(I18n.btnCancel(a), new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) {
                            cancelAction.run();
                        }
                    })
                    .setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
                        @Override public void onCancel(android.content.DialogInterface d) {
                            cancelAction.run();
                        }
                    })
                    .show();
            TvSetup.leftAlign(working[0]);
        }

        watchdog.postDelayed(new Runnable() {
            @Override public void run() {
                if (settled[0]) return;
                settled[0] = true;
                AdbVpnService.cancelCurrent();
                try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
                TvSetup.dialog(a, I18n.dlgTimeoutTitle(a),
                        I18n.dlgTimeoutMsg(a),
                        I18n.dlgPcCommands(a), new Runnable() {
                            @Override public void run() { showComputerSetupDialog(a); }
                        });
            }
        }, 30000L);

        boolean started = AdbVpnService.run(a, commands, "Android TV Home Setup", new AdbVpnService.Callback() {
            @Override public void done(List<String> outputs, String error) {
                if (settled[0]) return;
                settled[0] = true;
                watchdog.removeCallbacksAndMessages(null);
                try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
                if (AdbVpnService.CANCELLED.equals(error)) return;
                String out = outputs.isEmpty() ? "" : outputs.get(0);
                Log.i(TAG, "atv enable done: error=" + error + " out=" + out);
                if (error == null && out.contains(DONE_ENABLE)) {
                    Prefs.get(a).edit().putString(KEY_DISABLED, TextUtils.join(",", stocks)).apply();
                    Toast.makeText(a, I18n.toastAtvSetDone(a), Toast.LENGTH_LONG).show();
                    if (onStateChanged != null) onStateChanged.run();
                    return;
                }
                String msg = AdbClient.NO_ANSWER.equals(error)
                        ? I18n.dlgNoAnswerShort(a)
                        : I18n.toastNotComplete(a, error);
                TvSetup.dialog(a, I18n.dlgSetupFailedTitle(a), msg,
                        I18n.dlgPcCommands(a), new Runnable() {
                            @Override public void run() { showComputerSetupDialog(a); }
                        });
            }
        });
        if (!started) {
            settled[0] = true;
            watchdog.removeCallbacksAndMessages(null);
            try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
            TvSetup.dialog(a, I18n.dlgBusyTitle(a), I18n.dlgBusyMsg(a), null, null);
        }
    }

    private static void runRestore(final Activity a, final Runnable onStateChanged) {
        List<String> commands = new ArrayList<String>();
        commands.add(restoreScript(a, true));

        final boolean[] settled = new boolean[1];
        final Handler watchdog = new Handler(Looper.getMainLooper());
        final AlertDialog[] working = new AlertDialog[1];

        final Runnable cancelAction = new Runnable() {
            @Override public void run() {
                if (settled[0]) return;
                settled[0] = true;
                watchdog.removeCallbacksAndMessages(null);
                AdbVpnService.cancelCurrent();
                try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
                Toast.makeText(a, I18n.toastRestoreCancelled(a), Toast.LENGTH_SHORT).show();
            }
        };

        if (!a.isFinishing() && !a.isDestroyed()) {
            working[0] = new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(I18n.dlgRestoringTitle(a))
                    .setMessage(I18n.dlgWorkingMsg(a))
                    .setCancelable(true)
                    .setNegativeButton(I18n.btnCancel(a), new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) {
                            cancelAction.run();
                        }
                    })
                    .setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
                        @Override public void onCancel(android.content.DialogInterface d) {
                            cancelAction.run();
                        }
                    })
                    .show();
            TvSetup.leftAlign(working[0]);
        }

        watchdog.postDelayed(new Runnable() {
            @Override public void run() {
                if (settled[0]) return;
                settled[0] = true;
                AdbVpnService.cancelCurrent();
                try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
                TvSetup.dialog(a, I18n.dlgTimeoutTitle(a),
                        I18n.dlgTimeoutRestoreMsg(a),
                        I18n.dlgPcCommands(a), new Runnable() {
                            @Override public void run() { showComputerUndoDialog(a); }
                        });
            }
        }, 30000L);

        boolean started = AdbVpnService.run(a, commands, "Android TV Home Restore", new AdbVpnService.Callback() {
            @Override public void done(List<String> outputs, String error) {
                if (settled[0]) return;
                settled[0] = true;
                watchdog.removeCallbacksAndMessages(null);
                try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
                if (AdbVpnService.CANCELLED.equals(error)) return;
                String out = outputs.isEmpty() ? "" : outputs.get(0);
                Log.i(TAG, "atv restore done: error=" + error + " out=" + out);
                if (error == null && out.contains(DONE_RESTORE)) {
                    Prefs.get(a).edit().remove(KEY_DISABLED).apply();
                    Toast.makeText(a, I18n.toastAtvRestoreDone(a), Toast.LENGTH_LONG).show();
                    if (onStateChanged != null) {
                        new Handler(Looper.getMainLooper()).post(onStateChanged);
                    }
                    return;
                }
                String msg = AdbClient.NO_ANSWER.equals(error)
                        ? I18n.dlgNoAnswerShort(a)
                        : I18n.toastRestoreNotComplete(a, error);
                TvSetup.dialog(a, I18n.dlgRestoreFailedTitle(a), msg,
                        I18n.dlgPcCommands(a), new Runnable() {
                            @Override public void run() { showComputerUndoDialog(a); }
                        });
            }
        });
        if (!started) {
            settled[0] = true;
            watchdog.removeCallbacksAndMessages(null);
            try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
            TvSetup.dialog(a, I18n.dlgBusyTitle(a), I18n.dlgBusyMsg(a), null, null);
        }
    }

    public static void showComputerSetupDialog(Activity a) {
        String ip = PlatformDetector.getLocalIpAddress();
        TvSetup.showAdbCommandsDialog(a,
                I18n.dlgPcSetupAtvTitle(a),
                I18n.actPcCmdsDesc(a),
                new String[]{
                        "# 1. Connect to TV",
                        "# 2. Apply Onyx Launcher as default Home"
                },
                new String[]{
                        "adb connect " + ip + ":5555",
                        SETUP_COMMAND
                });
    }

    public static void showComputerUndoDialog(Activity a) {
        String ip = PlatformDetector.getLocalIpAddress();
        TvSetup.showAdbCommandsDialog(a,
                I18n.dlgPcUndoAtvTitle(a),
                I18n.actAtvRestoreDesc(a),
                new String[]{
                        "# 1. Connect to TV",
                        "# 2. Restore original Android TV launcher"
                },
                new String[]{
                        "adb connect " + ip + ":5555",
                        UNDO_COMMAND
                });
    }
}
