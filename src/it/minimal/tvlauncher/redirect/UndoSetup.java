// Adapted from Home Redirect (https://github.com/Home-Redirect/firetv-home-redirect), MIT Licence.
package it.minimal.tvlauncher.redirect;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.VpnService;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;

import it.minimal.tvlauncher.data.I18n;
import it.minimal.tvlauncher.redirect.adb.AdbClient;
import it.minimal.tvlauncher.redirect.adb.AdbVpnService;

/** Reverts all permissions, stops Instant Home, and restores stock Amazon Home behavior. */
public final class UndoSetup {
    public static final int VPN_REQUEST = 45;
    public static final String COMMAND = "adb shell \"content read --uri content://"
            + SetupScript.AUTHORITY + "/undo | sh\"";
    private static final String STARTED = "UNDO_STARTED";
    private static final String MARKER = "/data/local/tmp/minimaltvlauncher-undo";

    private UndoSetup() {}

    static String script(Context c) {
        String pkg = c.getPackageName();
        return "undo() {\n"
                + "am force-stop " + pkg + "\n"
                + "L=$(settings get secure enabled_accessibility_services); N=\n"
                + "[ \"$L\" = null ] && L=\n"
                + "O=$IFS; IFS=:\n"
                + "for s in $L; do case \"$s\" in ''|" + pkg + "/*) ;; *) N=\"${N:+$N:}$s\";; esac; done\n"
                + "IFS=$O\n"
                + "if [ -n \"$N\" ]; then settings put secure enabled_accessibility_services \"$N\"\n"
                + "else settings delete secure enabled_accessibility_services; settings put secure accessibility_enabled 0; fi\n"
                + "P=$(cat " + FastHome.DIR + "/homekeyd.pid 2>/dev/null)\n"
                + "[ -n \"$P\" ] && [ \"$(cat /proc/$P/comm 2>/dev/null)\" = homekeyd ] && kill $P\n"
                + "rm -rf " + FastHome.DIR + "\n"
                + "pm revoke " + pkg + " android.permission.WRITE_SECURE_SETTINGS\n"
                + "pm revoke " + pkg + " android.permission.READ_LOGS\n"
                + "appops set " + pkg + " SYSTEM_ALERT_WINDOW default\n"
                + "appops set " + pkg + " ACTIVATE_VPN default\n"
                + "dumpsys deviceidle whitelist -" + pkg + "\n"
                + "am start -n " + pkg + "/.SetupActivity\n"
                + "}\n"
                + "undo </dev/null >/dev/null 2>&1\n"
                + "echo 'Ripristino completato. Il tasto Home torna ad Amazon.'\n";
    }

    private static String tvCommand(Context c) {
        String pkg = c.getPackageName();
        return "trap '' HUP; F=" + MARKER + "; rm -f $F; "
                + "S=$(content read --uri content://" + pkg + "/undo); "
                + "case \"$S\" in 'undo()'*) "
                + "if command -v setsid >/dev/null 2>&1; then setsid nohup sh -c \": > $F; sleep 3\n$S\" </dev/null >/dev/null 2>&1 & "
                + "else nohup sh -c \": > $F; sleep 3\n$S\" </dev/null >/dev/null 2>&1 & fi; "
                + "i=0; while [ $i -lt 30 ] && ! [ -f $F ]; do sleep 0.1; i=$((i+1)); done; "
                + "if [ -f $F ]; then rm -f $F; echo " + STARTED + "; else echo not running; fi;; "
                + "*) echo no commands;; esac";
    }

    public static void selected(final Activity a, final Runnable computerUndo) {
        if (!TvSetup.adbOn(a)) {
            TvSetup.dialog(a, I18n.dlgAdbRequiredTitle(a),
                    I18n.dlgAdbRequiredUndoFireMsg(a),
                    I18n.dlgOpenSettings(a), new Runnable() {
                        @Override public void run() { TvSetup.openDeveloperOptions(a); }
                    });
            return;
        }
        String what = I18n.dlgUndoFireMsg(a);
        if (TvSetup.alwaysOnVpn(a) != null) {
            TvSetup.dialog(a, I18n.dlgUndoFireTitle(a), what + "\n\n" + I18n.dlgVpnBlockedRestoreMsg(a),
                    I18n.dlgPcCommands(a), computerUndo);
            return;
        }
        TvSetup.dialog2(a, I18n.dlgUndoFireTitle(a), what, I18n.dlgUsePc(a), computerUndo,
                I18n.dlgRestoreNow(a), new Runnable() {
                    @Override public void run() { askForVpn(a, computerUndo); }
                });
    }

    private static void askForVpn(Activity a, Runnable computerUndo) {
        if (FastHome.vpnAllowed(a)) {
            run(a, computerUndo);
            return;
        }
        try {
            Intent ask = VpnService.prepare(a);
            if (ask == null) run(a, computerUndo);
            else a.startActivityForResult(ask, VPN_REQUEST);
        } catch (Exception e) {
            TvSetup.dialog(a, I18n.dlgRestoreFailedTitle(a), I18n.dlgUndoInterruptedMsg(a), I18n.dlgPcCommands(a), computerUndo);
        }
    }

    public static void vpnAnswered(Activity a, boolean ok, Runnable computerUndo) {
        if (ok) run(a, computerUndo);
        else TvSetup.dialog(a, I18n.toastRestoreCancelled(a), I18n.dlgConnectionRefused(a), I18n.dlgPcCommands(a), computerUndo);
    }

    private static void run(final Activity a, final Runnable computerUndo) {
        List<String> commands = new ArrayList<String>();
        commands.add(tvCommand(a));
        final AlertDialog[] working = new AlertDialog[1];
        final boolean[] settled = new boolean[1];
        final Handler watchdog = new Handler(Looper.getMainLooper());

        final Runnable cancelAction = new Runnable() {
            @Override public void run() {
                if (settled[0]) return;
                settled[0] = true;
                watchdog.removeCallbacksAndMessages(null);
                AdbVpnService.cancelCurrent();
                try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
                android.widget.Toast.makeText(a, I18n.toastRestoreCancelled(a), android.widget.Toast.LENGTH_SHORT).show();
            }
        };

        boolean started = AdbVpnService.run(a, commands, I18n.dlgRestoringTitle(a), new AdbVpnService.Callback() {
            @Override public void done(List<String> outputs, String error) {
                if (settled[0]) return;
                if (AdbVpnService.CANCELLED.equals(error)) {
                    settled[0] = true;
                    watchdog.removeCallbacksAndMessages(null);
                    try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
                    return;
                }
                String out = outputs.isEmpty() ? "" : outputs.get(0);
                if (out.contains(STARTED)) {
                    watchdog.removeCallbacksAndMessages(null);
                    watchdog.postDelayed(new Runnable() {
                        @Override public void run() {
                            if (settled[0]) return;
                            settled[0] = true;
                            try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
                            TvSetup.dialog(a, I18n.dlgUndoInterruptedTitle(a), I18n.dlgUndoInterruptedMsg(a), I18n.dlgPcCommands(a), computerUndo);
                        }
                    }, 12000);
                    return;
                }
                settled[0] = true;
                watchdog.removeCallbacksAndMessages(null);
                try { if (working[0] != null) working[0].dismiss(); } catch (Exception ignored) {}
                String msg = AdbClient.NO_ANSWER.equals(error) ? I18n.dlgNoAnswerShort(a) : I18n.toastRestoreNotComplete(a, error);
                TvSetup.dialog(a, I18n.dlgRestoreFailedTitle(a), msg, I18n.dlgPcCommands(a), computerUndo);
            }
        });
        if (!started) {
            TvSetup.dialog(a, I18n.dlgBusyTitle(a), I18n.dlgBusyMsg(a), null, null);
            return;
        }
        if (!a.isFinishing() && !a.isDestroyed()) {
            working[0] = new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(I18n.dlgRestoringTitle(a))
                    .setMessage(I18n.dlgRestoringFireMsg(a))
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
                        I18n.dlgPcCommands(a), computerUndo);
            }
        }, 25000L);
    }
}
