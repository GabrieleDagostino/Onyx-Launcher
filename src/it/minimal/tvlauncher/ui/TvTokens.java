package it.minimal.tvlauncher.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.util.TypedValue;
import android.view.animation.PathInterpolator;

/**
 * Onyx Launcher Design Tokens — "Silent Luxury Titanium" (Apple tvOS meets Uber Base).
 * Exact tokens from tokens.css / LauncherTokens.kt + bundled Manrope, DM Sans & IBM Plex Mono fonts.
 */
public final class TvTokens {
    // 1. Matte Obsidian & Titanium Surfaces (Onyx Silent Luxury Titanium)
    public static final int BG_CANVAS = 0xFF0B0D10;
    public static final int SURFACE_1 = 0xFF12161D;
    public static final int SURFACE_2 = 0xFF181D26;
    public static final int SURFACE_3 = 0xFF222936;
    public static final int SURFACE_CARD = SURFACE_1;
    public static final int SURFACE_FOCUSED = SURFACE_2;
    public static final int SURFACE_PILL = SURFACE_1;
    public static final int SURFACE_SHEET = SURFACE_1;
    public static final int SURFACE_DRAWER = 0xF50B0D10;
    public static final int SURFACE_SCRIM = 0xCC0B0D10;
    public static final int SURFACE_KEY_BADGE = SURFACE_1;
    public static final int SURFACE_ICON_BOX = SURFACE_2;

    // 2. Hairline Borders
    public static final int BORDER_HAIRLINE = 0x17E4ECF5; // rgba(228,236,245,0.09)
    public static final int BORDER_SUBTLE = 0x33E4ECF5;   // rgba(228,236,245,0.20)
    public static final int BORDER_STRONG = 0x33E4ECF5;   // rgba(228,236,245,0.20)
    public static final int BORDER_HOVER = 0x5CE4ECF5;    // rgba(228,236,245,0.36)
    public static final int DIVIDER_MARK = 0xFF283140;

    // 3. Single Restrained Accent — Ice Titanium + Double Focus Ring
    public static final int ACCENT = 0xFFE4ECF5;
    public static final int ACCENT_HOVER = 0xFFF4F8FC;
    public static final int ACCENT_ACTIVE = 0xFFC9D7E6;
    public static final int ACCENT_MUTED = 0x1FE4ECF5;    // 0.12
    public static final int FOCUS_RING = 0xFFE4ECF5;
    public static final int FOCUS_RING_INNER = 0xFF0B0D10;
    public static final int BORDER_FOCUSED = FOCUS_RING;

    // 4. Typography Ink (WCAG AA verified in dark rooms)
    public static final int TEXT_PRIMARY = 0xFFE4ECF5;
    public static final int TEXT_SECONDARY = 0xFFA8B6C8;
    public static final int TEXT_TERTIARY = 0xFF8493A6;
    public static final int TEXT_MUTED = TEXT_TERTIARY;
    public static final int TEXT_INVERSE = 0xFF0B0D10;
    public static final int TEXT_INVERSE_MUTED = 0xFF27303D;

    // 5. Semantic Status (desaturated for 10-foot viewing)
    public static final int STATUS_OK = 0xFF7CC49E;
    public static final int STATUS_OK_BG = 0x1F7CC49E;
    public static final int STATUS_OK_BORDER = 0x527CC49E;
    public static final int STATUS_WARN = 0xFFDFB46A;
    public static final int STATUS_WARN_BG = 0x1FDFB46A;
    public static final int STATUS_WARN_BORDER = 0x52DFB46A;
    public static final int STATUS_ERR = 0xFFE58086;
    public static final int STATUS_DANGER_BG = 0x1FE58086;
    public static final int STATUS_DANGER_BORDER = 0x52E58086;
    public static final int STATUS_INFO = 0xFF8AB4E8;

    // 6. Ambient Light Ceiling
    public static final float AMBIENT_OPACITY = 0.18f;

    // 7. Motion — GPU-Only Spring Curves
    public static final PathInterpolator EASE_TV = new PathInterpolator(0.22f, 1f, 0.36f, 1f);
    public static final PathInterpolator EASE_EXIT = new PathInterpolator(0.4f, 0f, 1f, 1f);
    public static final PathInterpolator EASE_AMBIENT = new PathInterpolator(0.25f, 0.1f, 0.25f, 1f);
    public static final long DURATION_FOCUS = 185L;
    public static final long DURATION_EXIT = 125L;
    public static final long DURATION_BACKDROP = 420L;
    public static final long DURATION_MODAL = 210L;
    public static final long LONG_PRESS_MS = 480L;
    public static final long TOAST_DURATION_MS = 2400L;

    // 8. Loaded Typeset (Manrope Display / DM Sans UI / IBM Plex Mono)
    public static Typeface FONT_DISPLAY_MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public static Typeface FONT_DISPLAY_SEMI = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public static Typeface FONT_DISPLAY_BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    public static Typeface FONT_REGULAR = Typeface.create("sans-serif", Typeface.NORMAL);
    public static Typeface FONT_MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public static Typeface FONT_BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    public static Typeface FONT_MONO = Typeface.MONOSPACE;
    public static Typeface FONT_MONO_MED = Typeface.MONOSPACE;
    public static Typeface FONT_MONO_SEMI = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);

    private static boolean fontsLoaded;

    private TvTokens() {}

    public static void initFonts(Context c) {
        if (fontsLoaded) return;
        fontsLoaded = true;
        try {
            FONT_DISPLAY_MED = loadVarFont(c, "fonts/manrope_medium.ttf", 500, FONT_DISPLAY_MED);
            FONT_DISPLAY_SEMI = loadVarFont(c, "fonts/manrope_medium.ttf", 600, FONT_DISPLAY_SEMI);
            FONT_DISPLAY_BOLD = loadVarFont(c, "fonts/manrope_medium.ttf", 700, FONT_DISPLAY_BOLD);

            FONT_REGULAR = loadVarFont(c, "fonts/dm_sans.ttf", 400, FONT_REGULAR);
            FONT_MEDIUM = loadVarFont(c, "fonts/dm_sans.ttf", 500, FONT_MEDIUM);
            FONT_BOLD = loadVarFont(c, "fonts/dm_sans.ttf", 600, FONT_BOLD);

            FONT_MONO = Typeface.createFromAsset(c.getAssets(), "fonts/ibm_plex_mono_reg.ttf");
            FONT_MONO_MED = Typeface.createFromAsset(c.getAssets(), "fonts/ibm_plex_mono_med.ttf");
            FONT_MONO_SEMI = Typeface.createFromAsset(c.getAssets(), "fonts/ibm_plex_mono_semi.ttf");
        } catch (Exception ignored) {
        }
    }

    private static Typeface loadVarFont(Context c, String assetPath, int weight, Typeface fallback) {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                Typeface tf = new Typeface.Builder(c.getAssets(), assetPath)
                        .setFontVariationSettings("'wght' " + weight)
                        .build();
                if (tf != null) return tf;
            }
            return Typeface.createFromAsset(c.getAssets(), assetPath);
        } catch (Exception e) {
            return fallback;
        }
    }

    public static int dp(Context c, float dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, c.getResources().getDisplayMetrics()));
    }

    public static float dpf(Context c, float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, c.getResources().getDisplayMetrics());
    }

    public static int withAlpha(int color, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color));
    }
}
