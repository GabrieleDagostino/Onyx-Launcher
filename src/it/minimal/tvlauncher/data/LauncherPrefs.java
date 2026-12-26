package it.minimal.tvlauncher.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Persistent launcher preferences (pinned apps order, dimmer, onboarding state, sleep timer). */
public final class LauncherPrefs {
    private static final String FILE = "minimal_launcher_prefs";
    private static final String KEY_PINNED = "pinned_packages";
    private static final String KEY_PINNED_INIT = "pinned_initialized";
    private static final String KEY_ONBOARDING_DONE = "onboarding_done";
    private static final String KEY_DIMMED = "night_dimmer";
    private static final String KEY_ACTIVE_INPUT = "active_input_id";
    private static final String KEY_SLEEP_IDX = "sleep_timer_index";
    private static final String KEY_AUDIO_IDX = "audio_output_index";
    private static final String KEY_OVERSCAN_GUIDE = "show_overscan_guide";
    private static final String KEY_APK_BADGES = "show_apk_badges";
    private static final String KEY_COLORFUL_THEME = "colorful_theme";
    private static final String KEY_LANGUAGE = "app_language";
    private static final String KEY_ROOM = "tv_room_key";
    private static final String KEY_ROOM_CUSTOM = "tv_room_custom";

    private LauncherPrefs() {}

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static boolean isOnboardingDone(Context c) {
        return get(c).getBoolean(KEY_ONBOARDING_DONE, false);
    }

    public static void setOnboardingDone(Context c, boolean done) {
        get(c).edit().putBoolean(KEY_ONBOARDING_DONE, done).apply();
    }

    public static boolean isDimmed(Context c) {
        return get(c).getBoolean(KEY_DIMMED, false);
    }

    public static void setDimmed(Context c, boolean dimmed) {
        get(c).edit().putBoolean(KEY_DIMMED, dimmed).apply();
    }

    public static String getActiveInputId(Context c) {
        return get(c).getString(KEY_ACTIVE_INPUT, "hdmi-1");
    }

    public static void setActiveInputId(Context c, String id) {
        get(c).edit().putString(KEY_ACTIVE_INPUT, id).apply();
    }

    public static int getSleepTimerIndex(Context c) {
        return get(c).getInt(KEY_SLEEP_IDX, 0);
    }

    public static void setSleepTimerIndex(Context c, int idx) {
        get(c).edit().putInt(KEY_SLEEP_IDX, idx).apply();
    }

    public static int getAudioOutputIndex(Context c) {
        return get(c).getInt(KEY_AUDIO_IDX, 0);
    }

    public static void setAudioOutputIndex(Context c, int idx) {
        get(c).edit().putInt(KEY_AUDIO_IDX, idx).apply();
    }

    public static boolean isShowOverscanGuide(Context c) {
        return get(c).getBoolean(KEY_OVERSCAN_GUIDE, false);
    }

    public static void setShowOverscanGuide(Context c, boolean show) {
        get(c).edit().putBoolean(KEY_OVERSCAN_GUIDE, show).apply();
    }

    public static boolean isShowApkBadges(Context c) {
        return get(c).getBoolean(KEY_APK_BADGES, true);
    }

    public static void setShowApkBadges(Context c, boolean show) {
        get(c).edit().putBoolean(KEY_APK_BADGES, show).apply();
    }

    public static boolean isColorfulTheme(Context c) {
        return get(c).getBoolean(KEY_COLORFUL_THEME, false);
    }

    public static void setColorfulTheme(Context c, boolean colorful) {
        get(c).edit().putBoolean(KEY_COLORFUL_THEME, colorful).apply();
    }

    public static String getLanguage(Context c) {
        return get(c).getString(KEY_LANGUAGE, "");
    }

    public static void setLanguage(Context c, String lang) {
        get(c).edit().putString(KEY_LANGUAGE, lang).apply();
    }

    public static String getRoomKey(Context c) {
        return get(c).getString(KEY_ROOM, "living_room");
    }

    public static void setRoomKey(Context c, String key) {
        get(c).edit().putString(KEY_ROOM, key).apply();
    }

    public static String getCustomRoom(Context c) {
        return get(c).getString(KEY_ROOM_CUSTOM, "");
    }

    public static void setCustomRoom(Context c, String name) {
        get(c).edit().putString(KEY_ROOM, "custom").putString(KEY_ROOM_CUSTOM, name == null ? "" : name.trim()).apply();
    }

    public static boolean hasPinnedInitialized(Context c) {
        return get(c).getBoolean(KEY_PINNED_INIT, false);
    }

    public static List<String> getPinnedPackages(Context c) {
        String raw = get(c).getString(KEY_PINNED, "");
        List<String> out = new ArrayList<String>();
        if (raw == null || raw.trim().length() == 0) return out;
        for (String p : raw.split(",")) {
            String s = p.trim();
            if (s.length() > 0 && !out.contains(s)) out.add(s);
        }
        return out;
    }

    public static void setPinnedPackages(Context c, List<String> packages) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < packages.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(packages.get(i));
        }
        get(c).edit()
                .putBoolean(KEY_PINNED_INIT, true)
                .putString(KEY_PINNED, sb.toString())
                .apply();
    }
}
