// Adapted from Home Redirect (https://github.com/Home-Redirect/firetv-home-redirect), MIT Licence.
package it.minimal.tvlauncher.redirect;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.ActivityOptions;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.FrameLayout;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import it.minimal.tvlauncher.data.PlatformDetector;
import it.minimal.tvlauncher.ui.LoaderView;

/**
 * Accessibility + READ_LOGS fallback service for Fire OS 7/8.
 * Works alongside FastHome (Instant Home):
 *  - While FastHome runs, short Home presses go straight to Minimal TV Launcher with ZERO flash.
 *  - RedirectService catches cold boot, wake from sleep, Back-to-Amazon-home, and any press
 *    before FastHome has finished starting.
 */
public class RedirectService extends AccessibilityService
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    public static final String TAG = "MinimalTVLauncher";

    private static final long FALLBACK_OPEN = 900;
    private static final long POLL = 300;
    private static final long STALE = 150;
    private static final long RELAUNCH_GAP = 350;
    private static final long HOLD_AFTER_ARRIVAL = 450;
    private static final long COVER_LIMIT = 3500;
    private static final long LOADER_DELAY = 250;
    private static final long APP_HANDOFF = 2500;
    private static final long SETTLE_NO_LOG = 150;
    private static final long WAKE_HOME = 8000;
    private static final long JUST_WOKE = 2000;
    private static final long BOOT_WINDOW = 180000;
    private static final long SOUND_GAP = 250;

    private static final Pattern START_LINE =
            Pattern.compile("START u\\d+ \\{.*category\\.HOME.*cmp=([\\w.]+)/.*from uid (\\d+)");
    private static final Set<String> WAKE_SCREENS = new HashSet<String>(Arrays.asList(
            "com.amazon.ftv.profilepicker", "com.amazon.tv.consents"));
    private static final String BOOT_SCREEN = "com.amazon.tv.settings.v2";
    private static final String CEC_OTHER = "other_input";
    private static final String CEC_OURS = "our_address";

    private static volatile RedirectService running;
    private static boolean startupChecked;

    private final Handler main = new Handler(Looper.getMainLooper());
    private String target;
    private volatile boolean usable;
    private Map<String, Set<String>> stockHomes = Collections.emptyMap();

    private boolean redirecting;
    private long redirectStart;
    private long lastOpen;
    private boolean targetArrived;
    private String lastStockActivity = "";
    private long appHandoffUntil;
    private boolean screenOn = true;
    private long screenOnAt;
    private long wakeHomeUntil;
    private boolean visiting;
    private long visitAt;
    private int bounces;
    private long bouncedAt;
    private long restUntil;
    private long soundAt = -SOUND_GAP;

    private volatile boolean tvOff;
    private volatile boolean otherInput;
    private volatile String ourAddress;

    private WindowManager wm;
    private FrameLayout cover;
    private LoaderView logo;
    private boolean coverShown;
    private int keysIgnored;

    private volatile boolean logRunning;
    private volatile Process logProcess;

    public static boolean isRunning() { return running != null; }
    public static boolean accessibilityRunning() { return running != null; }

    /** Allows user to temporarily visit Amazon Home from our Settings without getting bounced back. */
    public static boolean allowTemporaryAmazonHome(android.app.Activity from) {
        Intent amazon = Launchers.builtInHome(from);
        if (amazon == null) return false;
        final RedirectService s = running;
        if (s != null) {
            long now = SystemClock.uptimeMillis();
            s.visiting = true;
            s.visitAt = now;
            s.appHandoffUntil = now + 4000L;
            s.bounces = 0;
            s.restUntil = 0;
            s.main.post(new Runnable() {
                @Override public void run() { s.finishRedirect(); }
            });
            Log.i(TAG, "starting temporary visit to Amazon Home");
        }
        try {
            from.startActivity(amazon);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "failed to launch Amazon Home", e);
            return false;
        }
    }

    @Override
    protected void onServiceConnected() {
        if (!PlatformDetector.isFireOs(this)) {
            Log.i(TAG, "Pure Android TV detected; Accessibility redirect not needed");
            return;
        }
        if (Repair.freshStart(this)) return;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        running = this;
        Prefs.get(this).registerOnSharedPreferenceChangeListener(this);

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_REPLACED);
        f.addDataScheme("package");
        registerReceiver(packagesChanged, f);

        IntentFilter sf = new IntentFilter(Intent.ACTION_SCREEN_ON);
        sf.addAction(Intent.ACTION_SCREEN_OFF);
        registerReceiver(screenChanged, sf);

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        screenOn = pm == null || pm.isInteractive();
        otherInput = Prefs.cec(this).getBoolean(CEC_OTHER, false);
        ourAddress = Prefs.cec(this).getString(CEC_OURS, null);

        reload();
        startLogWatcher();
        Log.i(TAG, "RedirectService running; stockHomes=" + stockHomes.keySet() + " systemLog=" + logRunning);
        if (screenOn) {
            FastHome.setSleeping(this, false);
        } else {
            FastHome.setSleeping(this, true);
        }
        FastHome.syncSelf(this);
        FastHome.changed();

        if (SystemClock.elapsedRealtime() < BOOT_WINDOW) {
            main.postDelayed(startupCheck, 500);
        }
        learnOurAddress();
    }

    @Override
    public void onDestroy() {
        if (running == this) {
            running = null;
            HomeSound.set(this, false);
            FastHome.changed();
        }
        try { Prefs.get(this).unregisterOnSharedPreferenceChangeListener(this); } catch (Exception ignored) {}
        try { unregisterReceiver(packagesChanged); } catch (Exception ignored) {}
        try { unregisterReceiver(screenChanged); } catch (Exception ignored) {}
        stopLogWatcher();
        main.removeCallbacksAndMessages(null);
        removeCover();
        super.onDestroy();
    }

    @Override
    public void onInterrupt() {
        finishRedirect();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        reload();
    }

    private void reload() {
        target = Prefs.target(this);
        stockHomes = Launchers.stockHomes(this, target);
        HomeSound.set(this, Prefs.homeSound(this));
        usable = target != null && Prefs.enabled(this) && Launchers.openIntent(this, target) != null;
        if (!usable && redirecting) finishRedirect();
    }

    private final BroadcastReceiver packagesChanged = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { reload(); }
    };

    private final BroadcastReceiver screenChanged = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            boolean on = Intent.ACTION_SCREEN_ON.equals(i.getAction());
            if (on && !screenOn) screenOnAt = SystemClock.uptimeMillis();
            screenOn = on;
            if (!on) endVisit("screen off");
            FastHome.setSleeping(c, !on);
        }
    };

    // ------------------------------------------------------------------ CEC helpers

    private void learnOurAddress() {
        if (ourAddress != null) return;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    Process p = new ProcessBuilder("logcat", "-d", "-s", "HDMI:D")
                            .redirectErrorStream(true).start();
                    BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                    for (String line; (line = r.readLine()) != null; ) {
                        if (line.contains("[S]:<Active Source>") || line.contains("[S]:<Report Physical Address>")) {
                            cecUs(line);
                        }
                    }
                    p.destroy();
                } catch (Exception ignored) {}
            }
        }, "MinimalTvCec").start();
    }

    private void tvMessage(String line) {
        boolean tvSaysOff = line.matches(".*\\[R\\]:<Report Power Status> 0.:90:0[13].*");
        if (line.contains("[R]:<Standby>") || line.contains("[S]:<Standby>") || tvSaysOff) {
            tvOff = true;
        } else if (line.contains("[S]:<Text View On>") || line.contains("[S]:<Image View On>")
                || line.contains("[R]:<Request Active Source>") || line.contains("[R]:<Set Stream Path>")
                || line.contains("[R]:<Routing Change>") || line.matches(".*\\[R\\]:<Report Power Status> 0.:90:0[02].*")) {
            tvOff = false;
        }
        if (line.contains("[S]:<Active Source>")) {
            cecUs(line);
            cecOther(false);
        } else if (line.contains("[S]:<Report Physical Address>")) {
            cecUs(line);
        } else if (line.contains("[R]:<Active Source>") || line.contains("[R]:<Set Stream Path>")
                || line.contains("[R]:<Routing Change>")) {
            String a = cecAddress(line, line.contains("<Routing Change>") ? 4 : 2);
            if (a != null && ourAddress != null) cecOther(!a.equals(ourAddress));
        }
    }

    private static String cecAddress(String line, int fromByte) {
        int space = line.lastIndexOf(' ');
        if (space < 0) return null;
        String[] hex = line.substring(space + 1).split(":");
        return hex.length < fromByte + 2 ? null : hex[fromByte] + ":" + hex[fromByte + 1];
    }

    private void cecUs(String line) {
        String a = cecAddress(line, 2);
        if (a == null || a.equals(ourAddress)) return;
        ourAddress = a;
        Prefs.cec(this).edit().putString(CEC_OURS, a).apply();
    }

    private void cecOther(boolean other) {
        if (other == otherInput) return;
        otherInput = other;
        Prefs.cec(this).edit().putBoolean(CEC_OTHER, other).apply();
    }

    // ------------------------------------------------------------------ startup check

    private final Runnable startupCheck = new Runnable() {
        @Override public void run() {
            if (startupChecked || !logRunning) return;
            startupChecked = true;
            new Thread(new Runnable() {
                @Override public void run() {
                    String last = null;
                    try {
                        Process p = new ProcessBuilder("logcat", "-d", "-s", "ActivityTaskManager:I", "ActivityManager:I")
                                .redirectErrorStream(true).start();
                        BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                        for (String line; (line = r.readLine()) != null; ) {
                            if (line.contains("START u")) last = line;
                        }
                        p.destroy();
                    } catch (Exception e) {
                        return;
                    }
                    Matcher m = last == null ? null : START_LINE.matcher(last);
                    if (m == null || !m.find()) return;
                    final String pkg = m.group(1);
                    final int uid = Integer.parseInt(m.group(2));
                    main.post(new Runnable() {
                        @Override public void run() {
                            if (running != RedirectService.this || !usable || !screenOn || redirecting || visiting()) return;
                            if (!stockHomes.containsKey(pkg) || !Arrays.asList(packagesOrNone(uid)).contains(BOOT_SCREEN)) return;
                            if (!pkg.equals(topAppPackage())) return;
                            appHandoffUntil = 0;
                            beginRedirect("built-in home open at startup");
                            main.removeCallbacks(fallbackOpen);
                            main.postDelayed(fallbackOpen, SETTLE_NO_LOG);
                        }
                    });
                }
            }, "MinimalTvStartup").start();
        }
    };

    // ------------------------------------------------------------------ accessibility events

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        try {
            handleEvent(e);
        } catch (Throwable ex) {
            Log.e(TAG, "error handling window event", ex);
        }
    }

    private boolean tugOfWar() {
        long now = SystemClock.uptimeMillis();
        if (now < restUntil) return true;
        if (now - bouncedAt > 10000) bounces = 0;
        bouncedAt = now;
        if (++bounces > 3) {
            bounces = 0;
            restUntil = now + 60000;
            Log.i(TAG, "built-in home keeps coming back; pausing redirect 60s");
            return true;
        }
        return false;
    }

    private boolean visiting() {
        return visiting && (logRunning || FastHome.running());
    }

    private void endVisit(String why) {
        if (!visiting) return;
        visiting = false;
        Log.i(TAG, "visit to Amazon home ended (" + why + ")");
    }

    private void handleEvent(AccessibilityEvent e) {
        if (e == null || !usable) return;
        if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            String pkg = str(e.getPackageName());
            String cls = str(e.getClassName());
            if (pkg == null) return;

            if (pkg.equals(target)) {
                if (e.getEventTime() > visitAt + 3500) endVisit("launcher opened");
                if (redirecting && e.getEventTime() >= lastOpen && lastOpen > 0) onTargetArrived();
                return;
            }
            Set<String> homes = stockHomes.get(pkg);
            if (homes == null) return;

            if (homes.contains(cls)) {
                lastStockActivity = cls;
                if (SystemClock.uptimeMillis() < appHandoffUntil || visiting()) return;
                if (!redirecting) {
                    if (tugOfWar()) return;
                    beginRedirect("built-in home appeared");
                }
                main.removeCallbacks(fallbackOpen);
                if (logRunning) {
                    openTarget("built-in home settled");
                } else {
                    main.postDelayed(fallbackOpen, SETTLE_NO_LOG);
                }
            } else if (isActivity(pkg, cls)) {
                lastStockActivity = cls;
                if (redirecting) finishRedirect();
            }
            return;
        }

        if (!redirecting && !visiting() && SystemClock.uptimeMillis() >= appHandoffUntil) {
            String top = topAppPackage();
            Set<String> homes = top == null ? null : stockHomes.get(top);
            if (homes != null && homes.contains(lastStockActivity)) {
                if (tugOfWar()) return;
                beginRedirect("back on built-in home");
                main.removeCallbacks(fallbackOpen);
                main.postDelayed(fallbackOpen, SETTLE_NO_LOG);
            }
        }
    }

    // ------------------------------------------------------------------ READ_LOGS watcher

    private void startLogWatcher() {
        if (logRunning) return;
        if (checkSelfPermission("android.permission.READ_LOGS") != PackageManager.PERMISSION_GRANTED) {
            Log.i(TAG, "READ_LOGS not granted; using window events only");
            return;
        }
        logRunning = true;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                while (logRunning) {
                    long started = SystemClock.elapsedRealtime();
                    try {
                        logProcess = Runtime.getRuntime().exec(new String[]{
                                "logcat", "-b", "system", "-b", "main", "-v", "brief", "-T", "1",
                                "ActivityTaskManager:I", "ActivityManager:I", "HDMI:D", "*:S"});
                        BufferedReader r = new BufferedReader(new InputStreamReader(logProcess.getInputStream()));
                        String line;
                        while (logRunning && (line = r.readLine()) != null) {
                            if (SystemClock.elapsedRealtime() - started < 800) continue;
                            if (line.contains("HDMI")) { tvMessage(line); continue; }
                            Matcher m = START_LINE.matcher(line);
                            if (!m.find()) continue;
                            final String pkg = m.group(1);
                            final int uid = Integer.parseInt(m.group(2));
                            main.post(new Runnable() {
                                @Override public void run() { onHomeStarting(pkg, uid); }
                            });
                        }
                    } catch (Exception ex) {
                        Log.w(TAG, "log watcher stopped", ex);
                    } finally {
                        Process p = logProcess;
                        if (p != null) p.destroy();
                    }
                    if (logRunning) SystemClock.sleep(2000);
                }
            }
        }, "MinimalTvLog");
        t.setDaemon(true);
        t.start();
    }

    private void stopLogWatcher() {
        logRunning = false;
        Process p = logProcess;
        if (p != null) p.destroy();
    }

    private void onHomeStarting(String pkg, int uid) {
        if (running != this || !usable || !stockHomes.containsKey(pkg)) return;
        String why = "Home pressed";
        if (uid != 0 && uid != 1000) {
            String opener = wakeScreen(uid);
            if (opener == null && !startupChecked && SystemClock.elapsedRealtime() < BOOT_WINDOW
                    && Arrays.asList(packagesOrNone(uid)).contains(BOOT_SCREEN)) {
                startupChecked = true;
                opener = "startup screen";
            }
            if (opener == null) {
                appHandoffUntil = SystemClock.uptimeMillis() + APP_HANDOFF;
                if (redirecting) finishRedirect();
                return;
            }
            why = "built-in home opened by " + opener;
        }
        endVisit(why);
        appHandoffUntil = 0;
        bounces = 0;
        restUntil = 0;
        boolean afterWake = SystemClock.uptimeMillis() < wakeHomeUntil;
        if ((uid == 0 || uid == 1000) && !afterWake && screenOn
                && SystemClock.uptimeMillis() - screenOnAt > JUST_WOKE) {
            homeSound();
        }
        beginRedirect(afterWake ? why + " after wake" : why);
        main.removeCallbacks(fallbackOpen);
        if (afterWake) {
            lastOpen = 0;
            openTarget("home on wake");
            main.postDelayed(fallbackOpen, RELAUNCH_GAP);
            return;
        }
        main.postDelayed(fallbackOpen, FALLBACK_OPEN);
    }

    private String wakeScreen(int uid) {
        String[] pkgs = getPackageManager().getPackagesForUid(uid);
        if (pkgs != null) {
            for (String p : pkgs) {
                if (WAKE_SCREENS.contains(p)) return p;
            }
        }
        return null;
    }

    private String[] packagesOrNone(int uid) {
        String[] pkgs = getPackageManager().getPackagesForUid(uid);
        return pkgs == null ? new String[0] : pkgs;
    }

    // ------------------------------------------------------------------ Instant Home helper callback

    static boolean takeHomeFromHelper() {
        final RedirectService s = running;
        if (s == null || !s.usable) return false;
        if (!s.screenOn || s.tvOff) {
            s.tvOff = false;
            return false;
        }
        if (s.otherInput) {
            s.cecOther(false);
            return false;
        }
        if (Prefs.homeTwice(s) && s.target != null && s.target.equals(s.topAppPackage())) {
            return false;
        }
        s.main.post(new Runnable() {
            @Override public void run() { s.openFromHelper(); }
        });
        return true;
    }

    private void homeSound() {
        long now = SystemClock.uptimeMillis();
        if (now - soundAt < SOUND_GAP) return;
        soundAt = now;
        HomeSound.play(this);
    }

    private void openFromHelper() {
        long now = SystemClock.uptimeMillis();
        homeSound();
        endVisit("Home pressed");
        if (!screenOn || now - screenOnAt < JUST_WOKE) {
            wakeHomeUntil = now + WAKE_HOME;
        }
        if (redirecting) {
            lastOpen = 0;
            openTarget("helper during redirect");
            return;
        }
        Intent i = Launchers.openIntent(this, target);
        if (i == null) return;
        i.setFlags(i.getFlags() & ~Intent.FLAG_ACTIVITY_NO_ANIMATION);
        try {
            startActivity(i, ActivityOptions.makeCustomAnimation(this,
                    android.R.anim.fade_in, android.R.anim.fade_out).toBundle());
        } catch (Exception ex) {
            Log.w(TAG, "could not open launcher", ex);
        }
    }

    // ------------------------------------------------------------------ fallback redirect loop

    private void beginRedirect(String why) {
        if (!redirecting) {
            redirecting = true;
            targetArrived = false;
            redirectStart = SystemClock.uptimeMillis();
            lastOpen = 0;
            Log.i(TAG, "redirect: " + why);
        }
        main.removeCallbacks(finishLater);
        showCover();
        main.removeCallbacks(poll);
        main.postDelayed(poll, POLL);
        main.removeCallbacks(coverLimit);
        main.postDelayed(coverLimit, COVER_LIMIT);
    }

    private final Runnable fallbackOpen = new Runnable() {
        @Override public void run() {
            if (redirecting && !targetArrived) openTarget("fallback");
        }
    };

    private void openTarget(String why) {
        long now = SystemClock.uptimeMillis();
        if (lastOpen > 0 && now - lastOpen < RELAUNCH_GAP) return;
        Intent i = Launchers.openIntent(this, target);
        if (i == null) return;
        try {
            startActivity(i);
            lastOpen = now;
            Log.i(TAG, "opening launcher (" + why + ")");
        } catch (Exception ex) {
            Log.w(TAG, "could not open launcher", ex);
            finishRedirect();
        }
    }

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            if (!redirecting) return;
            if (!usable || target == null) { finishRedirect(); return; }
            String top = topAppPackage();
            long sinceOpen = SystemClock.uptimeMillis() - lastOpen;
            if (target.equals(top) && lastOpen > 0 && sinceOpen >= STALE) {
                onTargetArrived();
                return;
            }
            if (top != null && stockHomes.containsKey(top) && lastOpen > 0) {
                openTarget("built-in home still in front");
            }
            main.postDelayed(this, POLL);
        }
    };

    private void onTargetArrived() {
        if (!redirecting || targetArrived) return;
        targetArrived = true;
        Log.i(TAG, "launcher in front " + (SystemClock.uptimeMillis() - redirectStart) + " ms after Home");
        main.removeCallbacks(poll);
        main.removeCallbacks(fallbackOpen);
        main.postDelayed(finishLater, HOLD_AFTER_ARRIVAL);
    }

    private final Runnable finishLater = new Runnable() {
        @Override public void run() {
            String top = topAppPackage();
            if (top != null && stockHomes.containsKey(top)) {
                targetArrived = false;
                openTarget("built-in home back in front");
                main.removeCallbacks(poll);
                main.postDelayed(poll, POLL);
                return;
            }
            finishRedirect();
        }
    };

    private final Runnable coverLimit = new Runnable() {
        @Override public void run() {
            finishRedirect();
        }
    };

    private void finishRedirect() {
        keysIgnored = 0;
        redirecting = false;
        main.removeCallbacks(finishLater);
        main.removeCallbacks(poll);
        main.removeCallbacks(fallbackOpen);
        main.removeCallbacks(coverLimit);
        removeCover();
    }

    private void showCover() {
        if (coverShown || wm == null) return;
        try {
            if (cover == null) {
                cover = new FrameLayout(this);
                cover.setBackgroundColor(Color.BLACK);
                float dp = getResources().getDisplayMetrics().density;
                logo = new LoaderView(this);
                cover.addView(logo, new FrameLayout.LayoutParams(
                        (int) (96 * dp), (int) (96 * dp), Gravity.CENTER));
            }
            logo.animate().cancel();
            logo.setVisibility(View.INVISIBLE);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.OPAQUE);
            lp.windowAnimations = 0;
            wm.addView(cover, lp);
            coverShown = true;
            filterKeys(true);
            main.postDelayed(showLoader, LOADER_DELAY);
        } catch (Exception ex) {
            Log.w(TAG, "could not show cover", ex);
        }
    }

    private final Runnable showLoader = new Runnable() {
        @Override public void run() {
            if (!coverShown) return;
            logo.restart();
            logo.setAlpha(0f);
            logo.setVisibility(View.VISIBLE);
            logo.animate().alpha(1f).setDuration(200).start();
        }
    };

    private void removeCover() {
        main.removeCallbacks(showLoader);
        if (!coverShown) return;
        filterKeys(false);
        try {
            wm.removeViewImmediate(cover);
        } catch (Exception ignored) {}
        coverShown = false;
    }

    private void filterKeys(boolean on) {
        try {
            AccessibilityServiceInfo info = getServiceInfo();
            if (info == null) return;
            int flags = on ? (info.flags | AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS)
                    : (info.flags & ~AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS);
            if (flags == info.flags) return;
            info.flags = flags;
            setServiceInfo(info);
        } catch (Exception ignored) {}
    }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        if (!coverShown) return false;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_HOME:
            case KeyEvent.KEYCODE_VOLUME_UP:
            case KeyEvent.KEYCODE_VOLUME_DOWN:
            case KeyEvent.KEYCODE_VOLUME_MUTE:
            case KeyEvent.KEYCODE_POWER:
            case KeyEvent.KEYCODE_SLEEP:
            case KeyEvent.KEYCODE_WAKEUP:
                return false;
            default:
                if (e.getAction() == KeyEvent.ACTION_DOWN) keysIgnored++;
                return true;
        }
    }

    private String topAppPackage() {
        try {
            List<AccessibilityWindowInfo> wins = getWindows();
            for (AccessibilityWindowInfo w : wins) {
                if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
                AccessibilityNodeInfo root = w.getRoot();
                if (root != null && root.getPackageName() != null) {
                    return root.getPackageName().toString();
                }
                break;
            }
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null && root.getPackageName() != null) {
                return root.getPackageName().toString();
            }
        } catch (Exception ignored) {}
        return null;
    }

    private boolean isActivity(String pkg, String cls) {
        if (cls == null) return false;
        try {
            getPackageManager().getActivityInfo(new ComponentName(pkg, cls), 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private static String str(CharSequence s) {
        return s == null ? null : s.toString();
    }
}
