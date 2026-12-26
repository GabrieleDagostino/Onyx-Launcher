package it.minimal.tvlauncher.data;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Loads real installed Leanback/Android TV applications, banners, icons and metadata. */
public final class AppRepository {
    public static final String SETTINGS_VIRTUAL_ID = "__quick_settings__";

    private static final String[] PREFERRED_PIN_ORDER = {
            "com.amazon.amazonvideo.livingroom",
            "com.amazon.avod",
            "com.netflix.ninja",
            "com.amazon.firetv.youtube",
            "com.google.android.youtube.tv",
            "com.teamsmart.videomanager.tv",
            "com.disney.disneyplus",
            "com.spotify.tv.android",
            "com.stremio.one",
            "com.plexapp.android",
            "org.xbmc.kodi",
            "com.apple.atve.amazon.appletv",
            "tv.twitch.android.app",
            "it.rai.rayplaytv",
            "it.mediaset.infinity",
            "com.amazon.tv.settings.v2",
            "com.android.tv.settings"
    };

    private static final Map<String, String[]> KNOWN_META = new HashMap<String, String[]>();
    static {
        // { category, meta, badge, hexAccent(ARGB), hexFallbackTint(ARGB) }
        KNOWN_META.put("com.amazon.amazonvideo.livingroom",
                new String[]{"Streaming", "Film & Serie · Amazon", "4K HDR", "#241A84B8", "#FF0E2436"});
        KNOWN_META.put("com.amazon.avod",
                new String[]{"Streaming", "Film & Serie · Amazon", "4K HDR", "#241A84B8", "#FF0E2436"});
        KNOWN_META.put("com.netflix.ninja",
                new String[]{"Streaming", "Serie Originali & Film", "Dolby Vision", "#24B91C1C", "#FF261013"});
        KNOWN_META.put("com.amazon.firetv.youtube",
                new String[]{"Video", "Video & Canali Live · YouTube", "", "#1FD23030", "#FF1F1416"});
        KNOWN_META.put("com.google.android.youtube.tv",
                new String[]{"Video", "Video & Canali Live · Google", "", "#1FD23030", "#FF1F1416"});
        KNOWN_META.put("com.teamsmart.videomanager.tv",
                new String[]{"Video", "SmartTube · Senza pubblicità", "", "#1FD23030", "#FF1F1416"});
        KNOWN_META.put("com.disney.disneyplus",
                new String[]{"Streaming", "Disney, Pixar, Marvel & Star Wars", "IMAX", "#242A52A8", "#FF101B33"});
        KNOWN_META.put("com.spotify.tv.android",
                new String[]{"Musica", "Musica & Podcast per TV", "Lossless", "#1F1E9E56", "#FF0F2418"});
        KNOWN_META.put("com.stremio.one",
                new String[]{"Media Center", "Libreria & Add-on", "", "#1F828AA8", "#FF191A24"});
        KNOWN_META.put("com.plexapp.android",
                new String[]{"Media Server", "Libreria Media Personale", "", "#1AC49438", "#FF1F1B14"});
        KNOWN_META.put("org.xbmc.kodi",
                new String[]{"Media Center", "Home Theater Open Source", "", "#1F3684A8", "#FF131D22"});
        KNOWN_META.put("com.apple.atve.amazon.appletv",
                new String[]{"Streaming", "Apple Originals & Libreria", "", "#1AA0A8B4", "#FF1A1D22"});
        KNOWN_META.put("tv.twitch.android.app",
                new String[]{"Live", "Streaming & Gaming Live", "", "#1F8076A8", "#FF191722"});
        KNOWN_META.put("com.amazon.tv.settings.v2",
                new String[]{"Sistema", "Schermo, Rete & Audio Fire TV", "", "#1A8E96A3", "#FF1A1E26"});
        KNOWN_META.put("com.android.tv.settings",
                new String[]{"Sistema", "Schermo, Rete & Audio", "", "#1A8E96A3", "#FF1A1E26"});
    }

    private AppRepository() {}

    public static List<AppEntry> loadAllApps(Context c) {
        PackageManager pm = c.getPackageManager();
        String selfPkg = c.getPackageName();
        Map<String, ResolveInfo> found = new LinkedHashMap<String, ResolveInfo>();

        // Prefer LEANBACK_LAUNCHER entries first so TV banners & activities win
        Intent leanback = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> lbList = pm.queryIntentActivities(leanback, 0);
        for (ResolveInfo ri : lbList) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (selfPkg.equals(pkg) || isHiddenStub(pkg)) continue;
            if (!found.containsKey(pkg)) found.put(pkg, ri);
        }

        // Fallback to standard LAUNCHER apps so sideloaded apps appear too
        Intent standard = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> stList = pm.queryIntentActivities(standard, 0);
        for (ResolveInfo ri : stList) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (selfPkg.equals(pkg) || isHiddenStub(pkg)) continue;
            if (!found.containsKey(pkg)) found.put(pkg, ri);
        }

        List<AppEntry> out = new ArrayList<AppEntry>();
        for (Map.Entry<String, ResolveInfo> e : found.entrySet()) {
            String pkg = e.getKey();
            ResolveInfo ri = e.getValue();
            AppEntry entry = buildEntry(c, pm, pkg, ri);
            if (entry != null) out.add(entry);
        }

        Collections.sort(out, new Comparator<AppEntry>() {
            @Override public int compare(AppEntry a, AppEntry b) {
                return a.title.compareToIgnoreCase(b.title);
            }
        });
        return out;
    }

    private static boolean isHiddenStub(String pkg) {
        return "com.amazon.tv.launcher".equals(pkg)
                || "com.amazon.minitv.android.app".equals(pkg)
                || "com.amazon.vizzini.ftvcds".equals(pkg)
                || "com.amazon.firebat".equals(pkg);
    }

    private static AppEntry buildEntry(Context c, PackageManager pm, String pkg, ResolveInfo ri) {
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            String title = String.valueOf(pm.getApplicationLabel(ai)).trim();
            if ("com.amazon.avod".equals(pkg) || "com.amazon.amazonvideo.livingroom".equals(pkg)) {
                title = "Prime Video";
            }
            if (title.length() == 0) title = pkg;

            Drawable banner = null;
            try { banner = ri.activityInfo.loadBanner(pm); } catch (Exception ignored) {}
            if (banner == null) {
                try { banner = pm.getApplicationBanner(ai); } catch (Exception ignored) {}
            }

            Drawable icon = null;
            try { icon = ri.loadIcon(pm); } catch (Exception ignored) {}
            if (icon == null) {
                try { icon = pm.getApplicationIcon(ai); } catch (Exception ignored) {}
            }

            String version = "—";
            try {
                PackageInfo pi = pm.getPackageInfo(pkg, 0);
                if (pi.versionName != null) version = pi.versionName;
            } catch (Exception ignored) {}

            String sizeLabel = formatApkSize(ai.sourceDir);
            boolean isSystem = (ai.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;

            String[] known = KNOWN_META.get(pkg);
            String category;
            String meta;
            String badge;
            int accent;
            int fallbackTint;

            if (known != null) {
                category = isSystem ? I18n.categorySystem(c) : known[0];
                meta = I18n.metaFor(c, pkg, isSystem);
                badge = known[2];
                accent = Color.parseColor(known[3]);
                fallbackTint = Color.parseColor(known[4]);
            } else {
                category = isSystem ? I18n.categorySystem(c) : I18n.categoryTvApp(c);
                meta = I18n.metaFor(c, pkg, isSystem);
                badge = "";
                int dominant = extractAccent(banner != null ? banner : icon);
                accent = Color.argb(34, Color.red(dominant), Color.green(dominant), Color.blue(dominant));
                fallbackTint = blendDark(dominant, 0xFF14181F, 0.14f);
            }

            return new AppEntry(pkg, title, category, meta, version, sizeLabel, badge,
                    banner, icon, accent, fallbackTint, isSystem, false);
        } catch (Exception e) {
            return null;
        }
    }

    public static List<String> getDefaultPinnedPackages(List<AppEntry> allApps) {
        Map<String, AppEntry> byPkg = new HashMap<String, AppEntry>();
        for (AppEntry a : allApps) byPkg.put(a.packageName, a);

        List<String> out = new ArrayList<String>();
        for (String pref : PREFERRED_PIN_ORDER) {
            if (byPkg.containsKey(pref) && !out.contains(pref)) {
                out.add(pref);
                if (out.size() >= 8) return out;
            }
        }
        // Fill remaining slots up to 8 with apps that have native banners first
        for (AppEntry a : allApps) {
            if (out.size() >= 8) break;
            if (a.banner != null && !out.contains(a.packageName)) {
                out.add(a.packageName);
            }
        }
        for (AppEntry a : allApps) {
            if (out.size() >= 8) break;
            if (!out.contains(a.packageName)) {
                out.add(a.packageName);
            }
        }
        return out;
    }

    public static boolean launchApp(Context c, String pkg) {
        // On Fire OS 7 (e.g. Xiaomi TV F2 / AFTANNA0), com.amazon.avod is only the banner/stub;
        // the real Prime Video app is com.amazon.firebat/com.amazon.pyrocore.IgnitionActivity.
        if ("com.amazon.avod".equals(pkg)) {
            try {
                Intent firebat = new Intent(Intent.ACTION_MAIN)
                        .setClassName("com.amazon.firebat", "com.amazon.pyrocore.IgnitionActivity")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                if (c.getPackageManager().resolveActivity(firebat, 0) != null) {
                    c.startActivity(firebat);
                    return true;
                }
            } catch (Exception ignored) {
            }
        }
        PackageManager pm = c.getPackageManager();
        Intent i = pm.getLeanbackLaunchIntentForPackage(pkg);
        if (i == null) i = pm.getLaunchIntentForPackage(pkg);
        if (i == null) return false;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            c.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String formatApkSize(String path) {
        if (path == null) return "—";
        try {
            File f = new File(path);
            if (!f.exists()) return "—";
            long mb = Math.max(1, Math.round(f.length() / (1024.0 * 1024.0)));
            return mb + " MB";
        } catch (Exception e) {
            return "—";
        }
    }

    private static int extractAccent(Drawable d) {
        if (d == null) return 0xFF5A6578;
        try {
            Bitmap bmp = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bmp);
            d.setBounds(0, 0, 8, 8);
            d.draw(cv);
            long r = 0, g = 0, b = 0, count = 0;
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    int px = bmp.getPixel(x, y);
                    if (Color.alpha(px) < 120) continue;
                    r += Color.red(px);
                    g += Color.green(px);
                    b += Color.blue(px);
                    count++;
                }
            }
            bmp.recycle();
            if (count == 0) return 0xFF5A6578;
            return Color.rgb((int) (r / count), (int) (g / count), (int) (b / count));
        } catch (Exception e) {
            return 0xFF5A6578;
        }
    }

    private static int blendDark(int color, int base, float ratio) {
        int r = Math.round(Color.red(base) * (1 - ratio) + Color.red(color) * ratio);
        int g = Math.round(Color.green(base) * (1 - ratio) + Color.green(color) * ratio);
        int b = Math.round(Color.blue(base) * (1 - ratio) + Color.blue(color) * ratio);
        return Color.rgb(r, g, b);
    }
}
