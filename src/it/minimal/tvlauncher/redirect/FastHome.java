// Adapted from Home Redirect (https://github.com/Home-Redirect/firetv-home-redirect), MIT Licence.
// Uses native/homekeyd.c (based on Stickman remapd by Mohamed Nofal, MIT Licence).
package it.minimal.tvlauncher.redirect;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.VpnService;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import it.minimal.tvlauncher.data.I18n;
import it.minimal.tvlauncher.redirect.adb.AdbVpnService;

/**
 * Instant Home helper lifecycle (native/homekeyd.c):
 * Runs as shell (uid 2000), grabs the remote below Fire OS, passes every button through unchanged
 * except short Home presses, which open Minimal TV Launcher straight away with zero Amazon flash.
 * Long-press Home passes to Fire OS (quick menu). Hold Back for 10s for emergency release.
 */
public final class FastHome {
    public static final int VPN_REQUEST = 44;
    private static final String TAG = RedirectService.TAG;
    public static final int PORT = 47821;
    public static final String DIR = "/data/local/tmp/minimaltvlauncher";
    private static final String KEY_WORKED = "fast_home_worked";
    private static final String KEY_PAUSED = "fast_home_paused";
    private static final String STARTED = "FAST_STARTED";
    private static final String RELEASED = "FAST_RELEASED";
    public static final String COMMAND = "adb shell \"content read --uri content://"
            + SetupScript.AUTHORITY + "/instant | sh\"";
    private static final long NET_WAIT_UNTIL = 180000;
    private static final long[] RETRY = {5000, 30000, 120000, 600000};

    public static final String READY = "ready";
    public static final String SETUP = "setup";
    public static final String ADB_OFF = "adb";
    public static final String VPN_BLOCKED = "vpn";

    private static final Object lock = new Object();
    private static Context app;
    private static Thread watcher;
    private static String why;
    private static boolean starting;
    private static int retries;
    private static long nextTry;
    private static String lastBlocker;
    private static boolean netWaitSaid;
    private static volatile boolean connected;
    private static volatile boolean sleeping;
    private static volatile Socket socket;
    private static volatile OutputStream helperOut;
    private static volatile String selfSent;
    private static volatile int helperVersion;
    private static volatile boolean replaceOld;
    private static volatile long swappingUntil;
    private static boolean updateAsked;
    private static boolean turnedAway;
    private static volatile String remote;
    private static volatile String lastError;
    private static volatile Runnable listener;
    private static Runnable pendingRefresh;

    private static final int SWAPS_ITSELF = 3;
    private static final int SELF_MODE = 6;

    private FastHome() {}

    public static boolean running() { return connected; }
    public static boolean starting() { synchronized (lock) { return starting; } }
    public static String getRemote() { return remote; }
    public static String getLastError() { return lastError; }
    public static int getHelperVersion() { return helperVersion; }
    public static void setListener(Runnable r) { listener = r; }

    public static boolean selfMode() {
        String s = selfSent;
        return connected && s != null && !"-".equals(s);
    }

    public static String remoteState() {
        String r = remote;
        if (!connected || r == null) return null;
        int sp = r.indexOf(' ');
        return sp < 0 ? r : r.substring(0, sp);
    }

    public static String describe(Context c) {
        if (connected) {
            return I18n.fastActive(c);
        }
        String st = state(c);
        if (starting()) return I18n.fastStarting(c);
        if (ADB_OFF.equals(st)) return I18n.fastAdbOff(c);
        if (VPN_BLOCKED.equals(st)) return I18n.fastVpnBlocked(c);
        if (SETUP.equals(st)) return I18n.fastNeedsSetup(c);
        return I18n.fastInactive(c);
    }

    private static double sinceBoot() {
        return SystemClock.elapsedRealtime() / 1000.0;
    }

    private static boolean wanted(Context c) {
        return Prefs.instant(c) || Prefs.get(c).getBoolean(KEY_PAUSED, false);
    }

    @SuppressWarnings("deprecation")
    public static boolean vpnAllowed(Context c) {
        try {
            android.app.AppOpsManager ops = (android.app.AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
            return ops != null && ops.checkOpNoThrow("android:activate_vpn",
                    android.os.Process.myUid(), c.getPackageName()) == android.app.AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return Prefs.get(c).getBoolean(KEY_WORKED, false);
        }
    }

    public static String state(Context c) {
        if (TvSetup.alwaysOnVpn(c) != null) return VPN_BLOCKED;
        if (!TvSetup.adbOn(c)) return ADB_OFF;
        if (!Prefs.get(c).getBoolean(KEY_WORKED, false)) return SETUP;
        if (!vpnAllowed(c)) return SETUP;
        return READY;
    }

    static boolean networkReady(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            for (Network n : cm.getAllNetworks()) {
                NetworkCapabilities nc = cm.getNetworkCapabilities(n);
                if (nc != null && !nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                        && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return true;
        }
    }

    public static void setSleeping(Context c, boolean isSleeping) {
        sleeping = isSleeping;
        if (isSleeping) {
            synchronized (lock) {
                if (app == null) app = c.getApplicationContext();
                nextTry = 0;
                retries = 0;
                lock.notifyAll();
            }
            if (connected || socket != null) {
                stop(c, "screen off");
            }
        } else {
            ensure(c, "screen on");
        }
    }

    public static void ensure(Context c, String reason) {
        synchronized (lock) {
            if (app == null) app = c.getApplicationContext();
            why = reason;
            nextTry = 0;
            retries = 0;
            if (watcher == null) {
                watcher = new Thread(new Runnable() {
                    @Override public void run() { watch(); }
                }, "MinimalTvFastHome");
                watcher.setDaemon(true);
                watcher.start();
            }
            lock.notifyAll();
        }
    }

    public static void refresh(Context c) {
        replaceOld = true;
        ensure(c, "app updated");
        int v = helperVersion;
        if (connected && v > 0 && v < SWAPS_ITSELF && Prefs.instant(c) && READY.equals(state(c)) && claim()) {
            updateAsked = true;
            replaceOld = false;
            start(c.getApplicationContext(), false, "app updated", null);
        }
    }

    public static void switched(Context c) {
        if (!Prefs.instant(c)) {
            if (connected && !READY.equals(state(c))) {
                Prefs.get(c).edit().putBoolean(KEY_PAUSED, true).apply();
                changed();
            } else {
                unpause(c, "switched off");
                stop(c, "switched off");
            }
            return;
        }
        Prefs.get(c).edit().putBoolean(KEY_PAUSED, false).apply();
        ensure(c, "switched on");
        if (!READY.equals(state(c)) || !claim()) return;
        start(c.getApplicationContext(), true, "switched on", null);
    }

    static void startedBySetup(Context c, String output) {
        if (output == null || !output.contains(STARTED)) {
            Log.i(TAG, "instant Home: not started by setup (" + output + ")");
            return;
        }
        Prefs.get(c).edit().putBoolean(KEY_WORKED, true).apply();
        Log.i(TAG, String.format(Locale.US, "instant Home: helper started by setup, %.1f s after boot", sinceBoot()));
        changed();
    }

    static void syncSelf(Context c) {
        final Context a = c.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                OutputStream out = helperOut;
                if (out == null || !connected || helperVersion < SELF_MODE) return;
                String want = "-";
                if (Prefs.instant(a) && Repair.blocked(a)) {
                    Intent i = Launchers.openIntent(a, Prefs.target(a));
                    if (i != null && i.getComponent() != null) {
                        want = i.getComponent().flattenToShortString();
                    }
                }
                synchronized (out) {
                    if (want.equals(selfSent)) return;
                    try {
                        out.write(("SELF " + want + "\n").getBytes("UTF-8"));
                        out.flush();
                        selfSent = want;
                        changed();
                    } catch (Exception ignored) {
                    }
                }
            }
        }, "MinimalTvSelfMode").start();
    }

    static void changed() {
        Runnable r = listener;
        if (r != null) new Handler(Looper.getMainLooper()).post(r);
    }

    private static void unpause(Context c, String reason) {
        if (!Prefs.get(c).getBoolean(KEY_PAUSED, false)) return;
        Prefs.get(c).edit().putBoolean(KEY_PAUSED, false).apply();
        Log.i(TAG, "instant Home unpaused: " + reason);
        changed();
    }

    private static boolean claim() {
        synchronized (lock) {
            if (starting) return false;
            starting = true;
            return true;
        }
    }

    private static void idle(long ms) {
        synchronized (lock) { idleLocked(ms); }
    }

    private static void idleLocked(long ms) {
        try { lock.wait(ms); } catch (InterruptedException ignored) {}
    }

    private static void watch() {
        for (;;) {
            Context c;
            synchronized (lock) { c = app; }
            if (!wanted(c) || sleeping) { idle(0); continue; }
            if (connect(c)) { idle(300); continue; }
            if (!Prefs.instant(c) || sleeping) {
                if (!Prefs.instant(c)) unpause(c, "helper not running");
                continue;
            }
            String reason;
            synchronized (lock) {
                if (starting) { idleLocked(500); continue; }
                if (SystemClock.elapsedRealtime() < swappingUntil) { idleLocked(300); continue; }
                long wait = nextTry - SystemClock.elapsedRealtime();
                if (wait > 0) { idleLocked(wait); continue; }
                if (retries > RETRY.length) { idleLocked(0); continue; }
                String s = state(c);
                if (!READY.equals(s)) {
                    if (!s.equals(lastBlocker)) {
                        Log.i(TAG, "instant Home blocked (" + s + "); using Accessibility fallback");
                    }
                    lastBlocker = s;
                    idleLocked(5000);
                    continue;
                }
                lastBlocker = null;
                if (SystemClock.elapsedRealtime() < NET_WAIT_UNTIL && !networkReady(c)) {
                    if (!netWaitSaid) {
                        Log.i(TAG, "instant Home waiting for validated network after boot");
                    }
                    netWaitSaid = true;
                    idleLocked(1000);
                    continue;
                }
                netWaitSaid = false;
                reason = why == null ? "check" : why;
                starting = true;
            }
            start(c, false, reason, null);
            idle(500);
        }
    }

    private static void updateHelper(Context c, int version, OutputStream out) throws java.io.IOException {
        if (updateAsked || !Prefs.instant(c)) return;
        if (version >= SWAPS_ITSELF) {
            updateAsked = true;
            replaceOld = false;
            swappingUntil = SystemClock.elapsedRealtime() + 15000;
            out.write("UPDATE\n".getBytes("UTF-8"));
            out.flush();
        } else if (replaceOld && READY.equals(state(c)) && claim()) {
            updateAsked = true;
            replaceOld = false;
            start(c, false, "app updated", null);
        }
    }

    private static boolean connect(Context c) {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress("127.0.0.1", PORT), 500);
        } catch (Exception e) {
            try { s.close(); } catch (Exception ignored) {}
            return false;
        }
        socket = s;
        boolean released = false;
        boolean hadHello = false;
        try {
            s.setTcpNoDelay(true);
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
            OutputStream out = s.getOutputStream();
            selfSent = null;
            helperOut = out;
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith("HELLO ")) {
                    connected = true;
                    turnedAway = false;
                    synchronized (lock) { retries = 0; nextTry = 0; }
                    int version = 0;
                    try { version = Integer.parseInt(line.substring(6).trim()); } catch (NumberFormatException ignored) {}
                    helperVersion = version;
                    Log.i(TAG, "instant Home connected (v" + version + ")");
                    changed();
                    updateHelper(c, version, out);
                    final Context sc = c;
                    new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                        @Override public void run() { syncSelf(sc); }
                    }, 3500);
                } else if ("HOME".equals(line)) {
                    boolean ok = Prefs.instant(c) && RedirectService.takeHomeFromHelper();
                    synchronized (out) {
                        out.write((ok ? "OK\n" : "NO\n").getBytes("UTF-8"));
                        out.flush();
                    }
                } else if (line.startsWith("KEY ")) {
                    // Let preset buttons (Prime, Netflix, Live TV, etc.) pass through to Fire OS unchanged
                    synchronized (out) {
                        out.write("NO\n".getBytes("UTF-8"));
                        out.flush();
                    }
                } else if ("RELEASED".equals(line)) {
                    released = true;
                } else if (line.startsWith("REMOTE ")) {
                    String r = line.substring(7);
                    if (!r.equals(remote)) {
                        remote = r;
                        Log.i(TAG, "instant Home remote: " + r);
                        changed();
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            try { s.close(); } catch (Exception ignored) {}
            helperOut = null;
            selfSent = null;
            socket = null;
            hadHello = connected;
            connected = false;
            helperVersion = 0;
            remote = null;
        }
        if (!hadHello) {
            if (!turnedAway) Log.i(TAG, "instant Home helper belongs to another install; waiting");
            turnedAway = true;
            idle(3000);
            return true;
        }
        if (released) {
            unpause(c, "Back held for 10 seconds");
            releasedByBack(c);
        } else if (sleeping) {
            synchronized (lock) {
                retries = 0;
                nextTry = 0;
            }
        } else if (!Prefs.instant(c)) {
            unpause(c, "helper stopped");
        } else {
            synchronized (lock) {
                if (starting || SystemClock.elapsedRealtime() < swappingUntil) {
                    return true;
                }
                long wait = retries < RETRY.length ? RETRY[retries] : 0;
                retries++;
                nextTry = SystemClock.elapsedRealtime() + wait;
                why = "helper stopped";
            }
        }
        changed();
        return true;
    }

    private static void releasedByBack(final Context c) {
        Log.i(TAG, "Back held 10s: emergency release, redirect disabled");
        Prefs.get(c).edit().putBoolean(Prefs.KEY_ENABLED, false).apply();
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override public void run() {
                Toast.makeText(c, I18n.fastReleasedBack(c), Toast.LENGTH_LONG).show();
            }
        });
        changed();
    }

    public static void stop(Context c, String reason) {
        final Socket s = socket;
        Log.i(TAG, "instant Home stopping (" + reason + ")");
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    if (s != null) {
                        s.getOutputStream().write("STOP\n".getBytes("UTF-8"));
                        s.getOutputStream().flush();
                    } else {
                        Socket t = new Socket();
                        t.connect(new InetSocketAddress("127.0.0.1", PORT), 500);
                        t.setSoTimeout(2000);
                        t.getOutputStream().write("STOP\n".getBytes("UTF-8"));
                        try {
                            while (t.getInputStream().read() >= 0) {}
                        } finally {
                            t.close();
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }, "MinimalTvFastHomeOff").start();
        changed();
    }

    public interface Result {
        void done(boolean ok, String error);
    }

    public static void startWithVpnPrompt(Activity a, Runnable refresh) {
        String s = state(a);
        if (VPN_BLOCKED.equals(s)) {
            TvSetup.dialog(a, I18n.dlgVpnBlockedTitle(a),
                    I18n.fastVpnBlockedMsg(a, COMMAND), null, null);
            return;
        }
        if (ADB_OFF.equals(s)) {
            TvSetup.dialog(a, I18n.dlgAdbRequiredTitle(a),
                    I18n.fastAdbRequiredMsg(a),
                    I18n.dlgOpenSettings(a), new Runnable() {
                        @Override public void run() { TvSetup.openDeveloperOptions(a); }
                    });
            return;
        }
        if (vpnAllowed(a)) {
            startByUser(a, refresh);
            return;
        }
        Intent ask;
        try {
            ask = VpnService.prepare(a);
        } catch (Exception e) {
            TvSetup.dialog(a, I18n.fastCantStartTitle(a), I18n.dlgLocalNotAllowed(a), null, null);
            return;
        }
        if (ask == null) {
            startByUser(a, refresh);
            return;
        }
        pendingRefresh = refresh;
        a.startActivityForResult(ask, VPN_REQUEST);
    }

    public static void vpnAnswered(Activity a, boolean ok) {
        Runnable r = pendingRefresh;
        pendingRefresh = null;
        if (ok) startByUser(a, r);
        else Toast.makeText(a, I18n.toastConnCancelled(a), Toast.LENGTH_LONG).show();
    }

    private static void startByUser(final Activity a, final Runnable refresh) {
        if (!claim()) {
            Toast.makeText(a, I18n.fastStarting(a), Toast.LENGTH_SHORT).show();
            return;
        }
        start(a, true, "started by user", new Result() {
            @Override public void done(boolean ok, String error) {
                if (ok) {
                    Toast.makeText(a, I18n.fastStarted(a), Toast.LENGTH_SHORT).show();
                    ensure(a, "started by user");
                } else {
                    Toast.makeText(a, I18n.fastStartFailed(a, error), Toast.LENGTH_LONG).show();
                }
                if (refresh != null) refresh.run();
            }
        });
    }

    private static void start(final Context c, final boolean byUser, final String reason, final Result result) {
        changed();
        final boolean hadVpn = TvSetup.otherVpn(c);
        List<String> commands = new ArrayList<String>();
        if (hadVpn) commands.add("appops query-op ACTIVATE_VPN allow");
        commands.add(script(c, byUser));
        boolean ok = AdbVpnService.run(c, commands, I18n.fastStartingNotif(c), new AdbVpnService.Callback() {
            @Override public void done(List<String> outputs, String error) {
                String out = outputs.size() > (hadVpn ? 1 : 0) ? outputs.get(hadVpn ? 1 : 0) : "";
                boolean started = error == null && out.contains(STARTED);
                lastError = started ? null : (error != null ? error : out.trim().replace('\n', ' '));
                if (started) {
                    Prefs.get(c).edit().putBoolean(KEY_WORKED, true).apply();
                } else if (out.contains(RELEASED)) {
                    releasedByBack(c);
                } else {
                    synchronized (lock) {
                        long wait = retries < RETRY.length ? RETRY[retries] : 0;
                        retries++;
                        nextTry = SystemClock.elapsedRealtime() + wait;
                    }
                }
                if (hadVpn) {
                    String pkg = TvSetup.vpnToReconnect(c, outputs.isEmpty() ? null : outputs.get(0));
                    TvSetup.reconnect(c, pkg, c instanceof Activity ? (Activity) c : null);
                }
                synchronized (lock) {
                    starting = false;
                    lock.notifyAll();
                }
                changed();
                if (result != null) result.done(started, lastError);
            }
        });
        if (!ok) {
            synchronized (lock) {
                starting = false;
                nextTry = SystemClock.elapsedRealtime() + 10000;
            }
            changed();
            if (result != null) {
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override public void run() { result.done(false, "connessione occupata"); }
                });
            }
        }
    }

    static String script(Context c, boolean byUser) {
        int uid = android.os.Process.myUid();
        String lib = c.getApplicationInfo().nativeLibraryDir + "/libhomekeyd.so";
        return "D=" + DIR + "; mkdir -p $D && cd $D || { echo FAST_FAILED: no folder; exit 0; }; "
                + (byUser ? "rm -f released; " : "[ -f released ] && { echo " + RELEASED + "; exit 0; }; ")
                + "alive() { P=$(cat homekeyd.pid 2>/dev/null); [ -n \"$P\" ] && [ \"$(cat /proc/$P/comm 2>/dev/null)\" = homekeyd ]; }; "
                + "NEW=0; cmp -s '" + lib + "' homekeyd || { cp '" + lib + "' homekeyd.new && chmod 755 homekeyd.new "
                + "&& mv homekeyd.new homekeyd && NEW=1; }; "
                + "[ \"$(cat uid 2>/dev/null)\" = " + uid + " ] || NEW=1; "
                + "if alive && [ $NEW = 1 ]; then kill $P; sleep 0.5; fi; "
                + "alive || { rm -f state; setsid nohup ./homekeyd " + uid + " '" + c.getPackageCodePath() + "' </dev/null >/dev/null 2>&1 & }; "
                + "i=0; while [ $i -lt 30 ] && ! alive; do sleep 0.1; i=$((i+1)); done; "
                + "if alive; then echo " + STARTED + " $P; else echo FAST_FAILED: not running; fi";
    }

    static String externalScript(Context c) {
        if (!Repair.setUp(c)) {
            return "echo 'Onyx Launcher non ancora configurato sulla TV.'\n";
        }
        if (!Prefs.enabled(c)) {
            return "echo 'Redirect tasto Home disattivato nelle impostazioni.'\n";
        }
        if (!Prefs.instant(c)) {
            return "echo 'Instant Home disattivato nelle impostazioni.'\n";
        }
        String report = "i=0; while [ $i -lt 30 ]; do S=$(cat state 2>/dev/null); "
                + "case \"$S\" in ''|starting*) sleep 0.1; i=$((i+1));; *) break;; esac; done; "
                + "case \"$S\" in "
                + "ok*) echo 'Instant Home attivo.';; "
                + "notfound*) echo 'Instant Home attivo: aggancerà il telecomando alla prossima pressione.';; "
                + "nocopy*) echo 'Instant Home non supportato su questa TV: resterà attivo il fallback Accessibilità.';; "
                + "busy*) echo 'Telecomando occupato da un'\''altra app di rimappatura.';; "
                + "*) echo 'Instant Home avviato (verifica stato tra qualche secondo).';; "
                + "esac";
        return script(c, true)
                .replace("echo " + STARTED + " $P", report)
                .replace("FAST_FAILED: ", "Instant Home non avviato: ") + "\n";
    }
}
