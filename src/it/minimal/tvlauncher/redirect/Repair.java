// Adapted from Home Redirect (https://github.com/Home-Redirect/firetv-home-redirect), MIT Licence.
package it.minimal.tvlauncher.redirect;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

import it.minimal.tvlauncher.data.PlatformDetector;

/** Auto-repairs our Accessibility Service on boot / update / app launch (preserving other services). */
public class Repair extends BroadcastReceiver {
    public static final String PERMISSION = "android.permission.WRITE_SECURE_SETTINGS";
    private static final String KEY_BOUND_PID = "service_bound_pid";

    @Override
    public void onReceive(Context c, Intent i) {
        if (!PlatformDetector.isFireOs(c)) return;
        ensureServiceOn(c);
        if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) {
            FastHome.ensure(c, "boot completed");
        } else {
            FastHome.refresh(c);
        }
    }

    public static ComponentName mine(Context c) {
        return new ComponentName(c.getPackageName(), RedirectService.class.getName());
    }

    public static boolean allowed(Context c) {
        return c.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean setUp(Context c) {
        return allowed(c) || serviceOn(c);
    }

    static List<String> enabled(Context c) {
        String on = Settings.Secure.getString(c.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        List<String> out = new ArrayList<String>();
        if (on == null) return out;
        for (String s : on.split(":")) {
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    public static boolean isOn(Context c, ComponentName svc) {
        for (String s : enabled(c)) {
            if (svc.equals(ComponentName.unflattenFromString(s))) return true;
        }
        return false;
    }

    public static boolean serviceOn(Context c) {
        return isOn(c, mine(c));
    }

    public static boolean set(Context c, ComponentName svc, boolean on) {
        if (!allowed(c)) return false;
        try {
            List<String> list = new ArrayList<String>();
            for (String s : enabled(c)) {
                if (!svc.equals(ComponentName.unflattenFromString(s))) list.add(s);
            }
            if (on) list.add(svc.flattenToString());
            ContentResolver r = c.getContentResolver();
            Settings.Secure.putString(r, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, join(list));
            if (on) Settings.Secure.putInt(r, Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            Log.i(RedirectService.TAG, "switched " + svc.flattenToShortString() + (on ? " on" : " off"));
        } catch (Exception e) {
            Log.w(RedirectService.TAG, "could not change " + svc.flattenToShortString(), e);
        }
        return isOn(c, svc) == on;
    }

    public static boolean ensureServiceOn(Context c) {
        if (serviceOn(c)) return true;
        set(c, mine(c), true);
        return serviceOn(c);
    }

    public static boolean blocked(Context c) {
        return allowed(c) && !RedirectService.accessibilityRunning() && !serviceOn(c);
    }

    static String join(List<String> list) {
        StringBuilder b = new StringBuilder();
        for (String s : list) {
            if (b.length() > 0) b.append(':');
            b.append(s);
        }
        return b.toString();
    }

    /**
     * Fire OS grants fast activity launch to accessibility services only on clean bind.
     * Toggle off/on once per process so the service gets that allowance after a kill/update.
     */
    static boolean freshStart(Context c) {
        if (!allowed(c)) return false;
        int pid = android.os.Process.myPid();
        SharedPreferences p = Prefs.get(c);
        if (p.getInt(KEY_BOUND_PID, 0) == pid) return false;
        p.edit().putInt(KEY_BOUND_PID, pid).commit();
        final Context app = c.getApplicationContext();
        final ComponentName svc = mine(app);
        Log.i(RedirectService.TAG, "restarting redirect service cleanly");
        set(app, svc, false);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() { set(app, svc, true); }
        }, 500);
        return true;
    }
}
