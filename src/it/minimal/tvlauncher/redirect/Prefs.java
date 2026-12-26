package it.minimal.tvlauncher.redirect;

import android.content.Context;
import android.content.SharedPreferences;

/** Redirect engine settings. Target launcher is always this app itself. */
public final class Prefs {
    private static final String FILE = "redirect_settings";
    private static final String CEC_FILE = "redirect_cec";
    public static final String KEY_ENABLED = "enabled";
    public static final String KEY_INSTANT = "instant_home";
    public static final String KEY_HOME_SOUND = "home_sound";
    public static final String KEY_TWICE = "home_twice";

    private Prefs() {}

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static SharedPreferences cec(Context c) {
        return c.getSharedPreferences(CEC_FILE, Context.MODE_PRIVATE);
    }

    /** Always redirects Home to this launcher itself. */
    public static String target(Context c) {
        return c.getPackageName();
    }

    public static boolean enabled(Context c) {
        return get(c).getBoolean(KEY_ENABLED, true);
    }

    public static boolean instant(Context c) {
        return enabled(c) && get(c).getBoolean(KEY_INSTANT, true);
    }

    public static boolean homeSound(Context c) {
        return enabled(c) && get(c).getBoolean(KEY_HOME_SOUND, false);
    }

    public static boolean homeTwice(Context c) {
        return instant(c) && get(c).getBoolean(KEY_TWICE, false);
    }
}
