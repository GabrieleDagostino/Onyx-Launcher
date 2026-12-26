// Adapted from Home Redirect (https://github.com/Home-Redirect/firetv-home-redirect), MIT Licence.
package it.minimal.tvlauncher.redirect;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.VpnService;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import it.minimal.tvlauncher.data.PlatformDetector;
import it.minimal.tvlauncher.ui.TvIcons;
import it.minimal.tvlauncher.ui.TvTokens;

import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import it.minimal.tvlauncher.SetupActivity;
import it.minimal.tvlauncher.data.I18n;
import it.minimal.tvlauncher.redirect.adb.AdbClient;
import it.minimal.tvlauncher.redirect.adb.AdbVpnService;

/** On-TV loopback ADB setup (grants WRITE_SECURE_SETTINGS, READ_LOGS, SYSTEM_ALERT_WINDOW, whitelist and starts Instant Home). */
public final class TvSetup {
    public static final int VPN_REQUEST = 43;
    private static final String TAG = RedirectService.TAG;
    private static final String DONE = "MINIMAL_TV_SETUP_DONE";
    private static final String KEY_RECONNECT = "reconnect_vpn";

    private final Activity activity;
    private final Runnable computerSetup;
    private AlertDialog working;
    private boolean retried;
    private boolean hadVpn;

    public TvSetup(Activity activity, Runnable computerSetup) {
        this.activity = activity;
        this.computerSetup = computerSetup;
    }

    public void start() {
        retried = false;
        if (!adbOn(activity)) {
            dialog(I18n.dlgAdbRequiredTitle(activity),
                    I18n.dlgAdbRequiredFireMsg(activity),
                    I18n.dlgOpenSettings(activity), new Runnable() {
                        @Override public void run() { openDeveloperOptions(); }
                    });
            return;
        }
        if (alwaysOnVpn(activity) != null) {
            alwaysOnBlocked();
            return;
        }
        hadVpn = otherVpn(activity);
        dialog(I18n.dlgTvSetupTitle(activity),
                I18n.dlgTvSetupMsg(activity, hadVpn),
                I18n.dlgStartSetup(activity), new Runnable() {
                    @Override public void run() { askForVpn(); }
                });
    }

    private void askForVpn() {
        Intent ask;
        try {
            ask = VpnService.prepare(activity);
        } catch (Exception e) {
            failed(I18n.dlgLocalNotAllowed(activity));
            return;
        }
        if (ask == null) {
            run();
            return;
        }
        try {
            activity.startActivityForResult(ask, VPN_REQUEST);
        } catch (Exception e) {
            failed(I18n.dlgLocalNotAllowed(activity));
        }
    }

    public void vpnAnswered(boolean ok) {
        if (ok) run();
        else if (alwaysOnVpn(activity) != null) alwaysOnBlocked();
        else failed(I18n.dlgConnectionRefused(activity));
    }

    private void alwaysOnBlocked() {
        failed(I18n.dlgVpnBlockedMsg(activity));
    }

    private void rememberVpn(String allowed) {
        String pkg = vpnToReconnect(activity, allowed);
        Prefs.get(activity).edit().putString(KEY_RECONNECT, pkg).apply();
    }

    static String vpnToReconnect(Context c, String allowed) {
        String found = "";
        int count = 0;
        if (allowed != null) {
            for (String line : allowed.split("\\s+")) {
                String p = line.trim();
                if (p.length() == 0 || p.equals(c.getPackageName()) || p.indexOf('.') < 0) continue;
                found = p;
                count++;
            }
        }
        return count == 1 ? found : "";
    }

    public static void reconnectVpn(final Activity a) {
        SharedPreferences p = Prefs.get(a);
        if (!p.contains(KEY_RECONNECT)) return;
        final String pkg = p.getString(KEY_RECONNECT, "");
        p.edit().remove(KEY_RECONNECT).apply();
        reconnect(a, pkg, a);
    }

    static void reconnect(final Context c, final String pkg, final Activity a) {
        if (otherVpn(c) || pkg == null || pkg.length() == 0) return;
        Intent connect = new Intent(pkg + ".CONNECT_VPN").setPackage(pkg);
        boolean canAsk = !c.getPackageManager().queryBroadcastReceivers(connect, 0).isEmpty();
        if (canAsk) {
            c.sendBroadcast(connect);
        } else if (a != null) {
            PackageManager pm = a.getPackageManager();
            Intent open = pm.getLeanbackLaunchIntentForPackage(pkg);
            if (open == null) open = pm.getLaunchIntentForPackage(pkg);
            if (open != null) {
                try {
                    a.startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    Toast.makeText(a, I18n.toastReconnectVpn(a), Toast.LENGTH_LONG).show();
                } catch (Exception ignored) {}
            }
        }
    }

    public static String alwaysOnVpn(Context c) {
        try {
            String app = Settings.Secure.getString(c.getContentResolver(), "always_on_vpn_app");
            if (app == null || app.length() == 0 || app.equals(c.getPackageName())) return null;
            return app;
        } catch (Exception e) {
            return null;
        }
    }

    private void run() {
        List<String> commands = new ArrayList<String>();
        if (hadVpn) commands.add("appops query-op ACTIVATE_VPN allow");
        commands.add(script(activity.getPackageName()));
        if (Prefs.instant(activity)) commands.add(FastHome.script(activity, true));
        final boolean[] settled = new boolean[1];
        final Handler watchdog = new Handler(Looper.getMainLooper());
        boolean started = AdbVpnService.run(activity, commands, new AdbVpnService.Callback() {
            @Override public void done(List<String> outputs, String error) {
                if (settled[0]) return;
                settled[0] = true;
                watchdog.removeCallbacksAndMessages(null);
                finished(outputs, error);
            }
        });
        if (!started) {
            failed(I18n.dlgBusyMsg(activity));
            return;
        }
        if (!activity.isFinishing() && !activity.isDestroyed()) {
            working = new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(I18n.dlgWorkingTitle(activity))
                    .setMessage(I18n.dlgWorkingMsg(activity))
                    .setCancelable(true)
                    .setNegativeButton(I18n.btnCancel(activity), new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            if (settled[0]) return;
                            settled[0] = true;
                            watchdog.removeCallbacksAndMessages(null);
                            AdbVpnService.cancelCurrent();
                            working = null;
                            Toast.makeText(activity, I18n.toastSetupCancelled(activity), Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setOnCancelListener(new DialogInterface.OnCancelListener() {
                        @Override public void onCancel(DialogInterface d) {
                            if (settled[0]) return;
                            settled[0] = true;
                            watchdog.removeCallbacksAndMessages(null);
                            AdbVpnService.cancelCurrent();
                            working = null;
                            Toast.makeText(activity, I18n.toastSetupCancelled(activity), Toast.LENGTH_SHORT).show();
                        }
                    })
                    .show();
            leftAlign(working);
        }
        watchdog.postDelayed(new Runnable() {
            @Override public void run() {
                if (settled[0]) return;
                settled[0] = true;
                AdbVpnService.cancelCurrent();
                if (working != null) {
                    try { working.dismiss(); } catch (Exception ignored) {}
                    working = null;
                }
                failed(I18n.dlgTimeoutMsg(activity));
            }
        }, 30000L);
    }

    static String script(String pkg) {
        StringBuilder sh = new StringBuilder();
        String[] steps = SetupScript.steps(pkg);
        for (int i = 0; i < steps.length; i++) {
            sh.append(steps[i]).append(" >/dev/null 2>&1 || echo failed:").append(i + 1).append("; ");
        }
        return sh.append("echo ").append(DONE).toString();
    }

    private void finished(List<String> outputs, String error) {
        if (working != null) {
            try { working.dismiss(); } catch (Exception ignored) {}
            working = null;
        }
        if (AdbVpnService.CANCELLED.equals(error)) {
            Toast.makeText(activity, I18n.toastSetupCancelled(activity), Toast.LENGTH_SHORT).show();
            return;
        }
        if (hadVpn) rememberVpn(outputs.isEmpty() ? null : outputs.get(0));
        int at = hadVpn ? 1 : 0;
        String out = outputs.size() > at ? outputs.get(at) : "";
        FastHome.startedBySetup(activity, outputs.size() > at + 1 ? outputs.get(at + 1) : null);
        Log.i(TAG, "tv setup done: error=" + error + " out=" + out);

        if (error == null && out.contains(DONE)) {
            restart(out.contains("failed:"));
            return;
        }
        if (AdbClient.NO_ANSWER.equals(error)) {
            promptClosed();
            return;
        }
        failed(I18n.toastNotComplete(activity, error));
        reconnectVpn(activity);
    }

    private void promptClosed() {
        if (!retried && Repair.allowed(activity)) {
            retried = true;
            Toast.makeText(activity, I18n.toastRetryAllow(activity), Toast.LENGTH_LONG).show();
            final ContentResolver cr = activity.getContentResolver();
            new Thread(new Runnable() {
                @Override public void run() {
                    try {
                        Settings.Global.putInt(cr, Settings.Global.ADB_ENABLED, 0);
                        Thread.sleep(1500);
                        Settings.Global.putInt(cr, Settings.Global.ADB_ENABLED, 1);
                        Thread.sleep(3000);
                    } catch (Exception ignored) {}
                    activity.runOnUiThread(new Runnable() {
                        @Override public void run() {
                            if (!activity.isFinishing()) run();
                        }
                    });
                }
            }, "MinimalTvAdbRestart").start();
            return;
        }
        reconnectVpn(activity);
        dialog(I18n.dlgNoAnswerTitle(activity),
                I18n.dlgNoAnswerMsg(activity),
                I18n.dlgOpenSettings(activity), new Runnable() {
                    @Override public void run() { openDeveloperOptions(); }
                });
    }

    private void failed(String why) {
        dialog(I18n.dlgSetupFailedTitle(activity),
                I18n.dlgTryAgainFromPc(activity, why),
                I18n.dlgShowPcCommands(activity), computerSetup);
    }

    private void restart(boolean someFailed) {
        Toast.makeText(activity,
                I18n.toastSetupDone(activity, someFailed),
                Toast.LENGTH_LONG).show();
        Intent open = new Intent(activity, SetupActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int flags = PendingIntent.FLAG_CANCEL_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent pi = PendingIntent.getActivity(activity, 1, open, flags);
        AlarmManager am = (AlarmManager) activity.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 2500, pi);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() {
                activity.finishAffinity();
                android.os.Process.killProcess(android.os.Process.myPid());
            }
        }, 700);
    }

    public static boolean adbOn(Context c) {
        return Settings.Global.getInt(c.getContentResolver(), Settings.Global.ADB_ENABLED, 0) == 1;
    }

    static boolean otherVpn(Context c) {
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                String name = n.getName() == null ? "" : n.getName();
                if (n.isUp() && name.matches("(tun|ppp|wg|tailscale|ipsec)[0-9]*")) return true;
            }
        } catch (Exception ignored) {}
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            for (Network n : cm.getAllNetworks()) {
                NetworkCapabilities caps = cm.getNetworkCapabilities(n);
                if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return true;
            }
        } catch (Exception ignored) {}
        return false;
    }

    public void openDeveloperOptions() {
        openDeveloperOptions(activity);
    }

    public static void openDeveloperOptions(Activity activity) {
        try {
            activity.startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
        } catch (Exception e) {
            try {
                activity.startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {}
        }
    }

    private void dialog(String title, String message, String action, final Runnable onAction) {
        dialog(activity, title, message, action, onAction);
    }

    public static void dialog(Activity activity, String title, String message, String action, final Runnable onAction) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        AlertDialog.Builder b = new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title).setMessage(message).setNegativeButton(I18n.labelClose(activity), null);
        if (onAction != null) {
            b.setPositiveButton(action, new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { onAction.run(); }
            });
        }
        leftAlign(b.show());
    }

    public static void dialog2(Activity activity, String title, String message, String first, final Runnable onFirst,
                               String second, final Runnable onSecond) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        AlertDialog.Builder b = new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title).setMessage(message).setNegativeButton(I18n.btnCancel(activity), null)
                .setNeutralButton(first, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { onFirst.run(); }
                })
                .setPositiveButton(second, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { onSecond.run(); }
                });
        leftAlign(b.show());
    }

    static void leftAlign(AlertDialog d) {
        TextView message = (TextView) d.findViewById(android.R.id.message);
        if (message != null) {
            message.setGravity(Gravity.START);
            message.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        }
    }

    /**
     * Redesigned Onyx Silent Luxury Titanium ADB Commands Modal (matches dialog-adb from redesign).
     * Pairs of {comment, command} lines rendered in a crisp #0B0D10 monospace terminal box.
     */
    public static void showAdbCommandsDialog(final Activity activity, String title, String description, String[] comments, String[] commands) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        final android.app.Dialog dlg = new android.app.Dialog(activity);
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(0x00000000));
            dlg.getWindow().setDimAmount(0.82f);
        }

        int screenW = activity.getResources().getDisplayMetrics().widthPixels;
        int modalW = Math.min(TvTokens.dp(activity, 740), Math.round(screenW * 0.90f));

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(TvTokens.SURFACE_1);
        cardBg.setCornerRadius(TvTokens.dpf(activity, 14));
        cardBg.setStroke(TvTokens.dp(activity, 1), TvTokens.BORDER_STRONG);
        card.setBackground(cardBg);

        // Header
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(TvTokens.dp(activity, 24), TvTokens.dp(activity, 20), TvTokens.dp(activity, 24), TvTokens.dp(activity, 16));

        FrameLayout iconWrap = new FrameLayout(activity);
        GradientDrawable iwb = new GradientDrawable();
        iwb.setColor(TvTokens.SURFACE_2);
        iwb.setCornerRadius(TvTokens.dpf(activity, 8));
        iwb.setStroke(TvTokens.dp(activity, 1), TvTokens.BORDER_HAIRLINE);
        iconWrap.setBackground(iwb);
        View ico = TvIcons.iconView(activity, TvIcons.INFO, TvTokens.TEXT_SECONDARY, 20);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(TvTokens.dp(activity, 20), TvTokens.dp(activity, 20));
        ilp.gravity = Gravity.CENTER;
        iconWrap.addView(ico, ilp);
        LinearLayout.LayoutParams iwlp = new LinearLayout.LayoutParams(TvTokens.dp(activity, 42), TvTokens.dp(activity, 42));
        iwlp.rightMargin = TvTokens.dp(activity, 14);
        header.addView(iconWrap, iwlp);

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = new TextView(activity);
        titleView.setText(title);
        titleView.setTextColor(TvTokens.TEXT_PRIMARY);
        titleView.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
        titleView.setTextSize(20f);
        titleCol.addView(titleView);

        String ip = PlatformDetector.getLocalIpAddress();
        TextView subView = new TextView(activity);
        subView.setText(PlatformDetector.deviceLabel() + " · " + ip + ":5555");
        subView.setTextColor(TvTokens.TEXT_TERTIARY);
        subView.setTypeface(TvTokens.FONT_MONO);
        subView.setTextSize(12f);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = TvTokens.dp(activity, 2);
        titleCol.addView(subView, subLp);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(header);

        // Header divider
        View hDiv = new View(activity);
        hDiv.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        card.addView(hDiv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, TvTokens.dp(activity, 1)));

        // Body
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(TvTokens.dp(activity, 24), TvTokens.dp(activity, 18), TvTokens.dp(activity, 24), TvTokens.dp(activity, 18));

        if (description != null && description.length() > 0) {
            TextView descView = new TextView(activity);
            descView.setText(description);
            descView.setTextColor(TvTokens.TEXT_SECONDARY);
            descView.setTypeface(TvTokens.FONT_REGULAR);
            descView.setTextSize(13.5f);
            descView.setLineSpacing(TvTokens.dpf(activity, 3), 1f);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.bottomMargin = TvTokens.dp(activity, 14);
            body.addView(descView, dlp);
        }

        // Terminal code block (#0B0D10)
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        int count = Math.max(comments != null ? comments.length : 0, commands != null ? commands.length : 0);
        for (int i = 0; i < count; i++) {
            if (i > 0) ssb.append("\n\n");
            if (comments != null && i < comments.length && comments[i] != null && comments[i].length() > 0) {
                int start = ssb.length();
                ssb.append(comments[i]).append("\n");
                ssb.setSpan(new ForegroundColorSpan(TvTokens.TEXT_TERTIARY), start, ssb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (commands != null && i < commands.length && commands[i] != null) {
                int start = ssb.length();
                ssb.append(commands[i]);
                ssb.setSpan(new ForegroundColorSpan(TvTokens.TEXT_PRIMARY), start, ssb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }

        TextView codeView = new TextView(activity);
        codeView.setText(ssb);
        codeView.setTypeface(TvTokens.FONT_MONO);
        codeView.setTextSize(12f);
        codeView.setLineSpacing(TvTokens.dpf(activity, 4), 1f);
        codeView.setTextIsSelectable(true);
        GradientDrawable codeBg = new GradientDrawable();
        codeBg.setColor(TvTokens.BG_CANVAS);
        codeBg.setCornerRadius(TvTokens.dpf(activity, 10));
        codeBg.setStroke(TvTokens.dp(activity, 1), TvTokens.BORDER_STRONG);
        codeView.setBackground(codeBg);
        codeView.setPadding(TvTokens.dp(activity, 18), TvTokens.dp(activity, 16), TvTokens.dp(activity, 18), TvTokens.dp(activity, 16));
        body.addView(codeView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(body);

        // Footer divider
        View fDiv = new View(activity);
        fDiv.setBackgroundColor(TvTokens.BORDER_HAIRLINE);
        card.addView(fDiv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, TvTokens.dp(activity, 1)));

        // Footer actions (inverted Ice Titanium Close button)
        LinearLayout footer = new LinearLayout(activity);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        footer.setPadding(TvTokens.dp(activity, 24), TvTokens.dp(activity, 14), TvTokens.dp(activity, 24), TvTokens.dp(activity, 18));

        TextView closeBtn = new TextView(activity);
        closeBtn.setText(I18n.labelClose(activity));
        closeBtn.setTextColor(TvTokens.TEXT_INVERSE);
        closeBtn.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
        closeBtn.setTextSize(14f);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(TvTokens.ACCENT);
        btnBg.setCornerRadius(TvTokens.dpf(activity, 10));
        btnBg.setStroke(TvTokens.dp(activity, 2), TvTokens.FOCUS_RING);
        closeBtn.setBackground(btnBg);
        closeBtn.setPadding(TvTokens.dp(activity, 22), TvTokens.dp(activity, 10), TvTokens.dp(activity, 22), TvTokens.dp(activity, 10));
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dlg.dismiss(); }
        });
        footer.addView(closeBtn);
        card.addView(footer);

        dlg.setContentView(card, new ViewGroup.LayoutParams(modalW, ViewGroup.LayoutParams.WRAP_CONTENT));
        dlg.setOnKeyListener(new DialogInterface.OnKeyListener() {
            @Override public boolean onKey(DialogInterface d, int keyCode, KeyEvent event) {
                if (event.getAction() == KeyEvent.ACTION_DOWN
                        && (keyCode == KeyEvent.KEYCODE_BACK
                        || keyCode == KeyEvent.KEYCODE_DPAD_CENTER
                        || keyCode == KeyEvent.KEYCODE_ENTER)) {
                    dlg.dismiss();
                    return true;
                }
                return false;
            }
        });
        dlg.show();
    }
}
