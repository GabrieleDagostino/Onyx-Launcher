// Adapted from Home Redirect (https://github.com/Home-Redirect/firetv-home-redirect), MIT Licence.
package it.minimal.tvlauncher.redirect;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Resolves stock Amazon/system home screens to redirect away from, and intents to open this launcher. */
public final class Launchers {
    private Launchers() {}

    static Map<String, Set<String>> homeActivities(Context c) {
        Map<String, Set<String>> out = new HashMap<String, Set<String>>();
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo ri : c.getPackageManager().queryIntentActivities(home, 0)) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            Set<String> s = out.get(pkg);
            if (s == null) {
                s = new HashSet<String>();
                out.put(pkg, s);
            }
            s.add(ri.activityInfo.name);
        }
        return out;
    }

    /** Built-in home screen(s) to redirect away from (excludes this app and Settings). */
    public static Map<String, Set<String>> stockHomes(Context c, String target) {
        Map<String, Set<String>> all = homeActivities(c);
        Map<String, Set<String>> out = new HashMap<String, Set<String>>();
        for (Map.Entry<String, Set<String>> e : all.entrySet()) {
            String pkg = e.getKey();
            if (pkg.equals(target) || pkg.equals(c.getPackageName())) continue;
            if (pkg.toLowerCase().contains("setting")) continue;
            if (!isBuiltIn(c, pkg)) continue;
            out.put(pkg, e.getValue());
        }
        return out;
    }

    static boolean isBuiltIn(Context c, String pkg) {
        try {
            int flags = c.getPackageManager().getApplicationInfo(pkg, 0).flags;
            return (flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
        } catch (PackageManager.NameNotFoundException e) {
            return true;
        }
    }

    /** Explicit intent to open Minimal TV Launcher cleanly without stacking instances. */
    public static Intent openIntent(Context c, String pkg) {
        if (pkg == null) return null;
        Intent i = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .setClassName(c.getPackageName(), "it.minimal.tvlauncher.LauncherActivity");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        return i;
    }

    /** Opens the stock Amazon home screen (prefers com.amazon.tv.launcher explicitly). */
    public static Intent builtInHome(Context c) {
        Intent explicit = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .setClassName("com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.HomeActivity_vNext");
        if (c.getPackageManager().resolveActivity(explicit, 0) != null) {
            return explicit.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo ri : c.getPackageManager().queryIntentActivities(home, 0)) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(c.getPackageName()) || pkg.toLowerCase().contains("setting") || !isBuiltIn(c, pkg)) continue;
            return home.setClassName(pkg, ri.activityInfo.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        return null;
    }
}
