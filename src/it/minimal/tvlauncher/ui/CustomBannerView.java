package it.minimal.tvlauncher.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import it.minimal.tvlauncher.data.AppEntry;

/**
 * Pixel-faithful native Canvas port of focusedCard.js buildBannerSvg() (320x180 design space).
 * Features:
 *  - Custom matte Obsidian radial gradient (cx=78%, cy=18%)
 *  - Subtle top-left diagonal sheen
 *  - Signature soft accent circle in top-right corner (282, 24, r=76)
 *  - Minimalist custom vector logo lockups for major TV streaming, gaming, music & smart-home apps
 *  - Bottom hairline divider (y=148), uppercase tracked tagline (bottom-left), and accent dot (294, 162.5)
 */
public final class CustomBannerView extends View {
    private static final float VW = 320f;
    private static final float VH = 180f;

    private final AppEntry app;
    private final int bg;
    private final int subtle;
    private final int accent;
    private final String tagline;
    private boolean colorful;
    private boolean focusedState;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rf = new RectF();
    private Shader radialBg;
    private Shader sheenBg;
    private int lastW, lastH;

    public CustomBannerView(Context c, AppEntry app) {
        this(c, app, false);
    }

    public CustomBannerView(Context c, AppEntry app, boolean colorful) {
        super(c);
        this.app = app;
        this.colorful = colorful;
        Theme t = resolveTheme(app);
        this.bg = t.bg;
        this.subtle = t.subtle;
        this.accent = t.accent;
        this.tagline = t.tagline;
    }

    public void setColorful(boolean colorful) {
        if (this.colorful != colorful) {
            this.colorful = colorful;
            invalidate();
        }
    }

    public void setCardFocused(boolean focused) {
        if (this.focusedState != focused) {
            this.focusedState = focused;
            if (!colorful) invalidate();
        }
    }

    private static final class Theme {
        final int bg, subtle, accent;
        final String tagline;
        Theme(int bg, int subtle, int accent, String tagline) {
            this.bg = bg; this.subtle = subtle; this.accent = accent; this.tagline = tagline;
        }
    }

    private static boolean is(String p, String... ids) {
        if (p == null) return false;
        for (String id : ids) {
            if (id.equals(p)) return true;
        }
        return false;
    }

    private static boolean isAlexa(String p, String title) {
        if (p != null && (p.equals("com.xiaomi.amazon.alexa") || p.equals("com.amazon.vizzini")
                || p.contains(".alexa"))) return true;
        return title != null && title.equalsIgnoreCase("Alexa");
    }

    private static Theme resolveTheme(AppEntry app) {
        String p = app.packageName;
        String lbl = app.title;
        if (is(p, "com.netflix.ninja")) {
            return new Theme(0xFF160B0D, 0xFF381216, 0xFFE50914, "4K DOLBY VISION");
        }
        if (is(p, "com.amazon.avod", "com.amazon.amazonvideo.livingroom")) {
            return new Theme(0xFF0B1622, 0xFF142D45, 0xFF2EA8E6, "HDR10+ CINEMA");
        }
        if (is(p, "com.amazon.firetv.youtube", "com.google.android.youtube.tv", "com.teamsmart.videomanager.tv")) {
            return new Theme(0xFF181010, 0xFF32191A, 0xFFFF3B30, "SUBSCRIPTIONS & 4K60");
        }
        if (is(p, "com.google.android.youtube.tvmusic")) {
            return new Theme(0xFF1A0E10, 0xFF3A181B, 0xFFFF3B30, "MUSIC & MIXES");
        }
        if (is(p, "com.disney.disneyplus")) {
            return new Theme(0xFF0D1322, 0xFF172342, 0xFF5D86E5, "IMAX ENHANCED");
        }
        if (is(p, "com.spotify.tv.android")) {
            return new Theme(0xFF0C1712, 0xFF153022, 0xFF1DB954, "LOSSLESS & PODCASTS");
        }
        if (is(p, "tv.twitch.android.app")) {
            return new Theme(0xFF140E1F, 0xFF2E1E4A, 0xFF9146FF, "LIVE & GAMING");
        }
        if (isAlexa(p, lbl)) {
            return new Theme(0xFF081820, 0xFF103242, 0xFF00CAFF, "VOICE ASSISTANT");
        }
        if (is(p, "com.apple.atve.amazon.appletv", "com.apple.atve.androidtv.appletv")) {
            return new Theme(0xFF131518, 0xFF232830, 0xFFE8ECF2, "ORIGINALS");
        }
        if (is(p, "com.wbd.stream", "com.hbo.hbonow")) {
            return new Theme(0xFF0B0F1F, 0xFF18224A, 0xFF4F6DFF, "HBO ORIGINALS & 4K");
        }
        if (is(p, "com.cbs.ott", "com.cbs.ca", "com.viacomcbs.paramountplus")) {
            return new Theme(0xFF091224, 0xFF112A56, 0xFF1A7BFF, "SHOWTIME & CINEMA");
        }
        if (is(p, "com.dazn")) {
            return new Theme(0xFF121417, 0xFF24282E, 0xFFF2F5F8, "LIVE SPORTS");
        }
        if (is(p, "it.rainet.androidtv", "it.rainet.raiplay")) {
            return new Theme(0xFF091322, 0xFF112B4E, 0xFF1B82F1, "ON DEMAND & LIVE");
        }
        if (is(p, "com.mediaset.infinitytv", "it.mediaset.infinitytv")) {
            return new Theme(0xFF091524, 0xFF103052, 0xFF0099FF, "CINEMA & TV");
        }
        if (is(p, "com.bskyb.nowtv.beta", "com.nowtv.tv", "it.sky.now") || (p != null && p.contains("nowtv"))) {
            return new Theme(0xFF0A1718, 0xFF113134, 0xFF00D1B2, "SHOWS & SPORT");
        }
        if (is(p, "com.discovery.discoveryplus.androidtv", "com.discovery.dplay")) {
            return new Theme(0xFF0A1320, 0xFF132A47, 0xFF2E82E5, "DOCS & REALITY");
        }
        if (is(p, "it.telecomitalia.cubovision")) {
            return new Theme(0xFF180C11, 0xFF361422, 0xFFE4002B, "SERIES & SPORT");
        }
        if (is(p, "com.crunchyroll.crunchyroid")) {
            return new Theme(0xFF1A1109, 0xFF3B2210, 0xFFF47521, "ANIME SIMULCAST");
        }
        if (is(p, "com.mubi")) {
            return new Theme(0xFF111317, 0xFF22272F, 0xFFE8ECF2, "CURATED CINEMA");
        }
        if (is(p, "tv.wuaki.apptv", "com.rakuten.tv")) {
            return new Theme(0xFF1A0B0C, 0xFF3C1417, 0xFFE61922, "4K STORE & LIVE");
        }
        if (is(p, "tv.pluto.android")) {
            return new Theme(0xFF17160B, 0xFF332F12, 0xFFFFE600, "FREE LIVE CHANNELS");
        }
        if (is(p, "com.tubitv")) {
            return new Theme(0xFF1A0C0C, 0xFF3D1717, 0xFFFA382F, "FREE MOVIES & TV");
        }
        if (is(p, "com.peacocktv.peacockandroid")) {
            return new Theme(0xFF121318, 0xFF232631, 0xFFE8ECF2, "NBCUNIVERSAL");
        }
        if (is(p, "com.plexapp.android")) {
            return new Theme(0xFF17140D, 0xFF332813, 0xFFE5A00D, "LOCAL LIBRARY");
        }
        if (is(p, "org.jellyfin.androidtv")) {
            return new Theme(0xFF111420, 0xFF1D2540, 0xFF7B8CDE, "DIRECT PLAY");
        }
        if (is(p, "org.xbmc.kodi")) {
            return new Theme(0xFF0E171D, 0xFF182D3B, 0xFF3FA7D6, "HOME THEATER");
        }
        if (is(p, "org.videolan.vlc")) {
            return new Theme(0xFF19120A, 0xFF3B2611, 0xFFFF8800, "UNIVERSAL PLAYER");
        }
        if (is(p, "com.stremio.one")) {
            return new Theme(0xFF12101A, 0xFF261F38, 0xFF9B87D9, "MEDIA ADD-ONS");
        }
        if (is(p, "com.valvesoftware.steamlink")) {
            return new Theme(0xFF0C1520, 0xFF172C44, 0xFF66C0F4, "PC GAME STREAMING");
        }
        if (is(p, "com.airconsole.androidtv")) {
            return new Theme(0xFF190E14, 0xFF3B1A2A, 0xFFFF3B6B, "PARTY GAMING");
        }
        if (is(p, "com.limelight")) {
            return new Theme(0xFF0E141C, 0xFF1B2B3D, 0xFF78A9D6, "GAME STREAMING");
        }
        if (is(p, "com.amazon.spiderpork")) {
            return new Theme(0xFF141022, 0xFF2B1C4C, 0xFF9D6BFF, "CLOUD GAMING");
        }
        if (is(p, "com.vimeo.android.videoapp")) {
            return new Theme(0xFF0A161C, 0xFF122F3D, 0xFF1AB7EA, "HD & 4K VIDEO");
        }
        if (is(p, "com.amazon.bueller.music")) {
            return new Theme(0xFF081719, 0xFF123236, 0xFF25D1DA, "HD AUDIO");
        }
        if (is(p, "com.android.vending")) {
            return new Theme(0xFF0E1714, 0xFF183129, 0xFF34A853, "APPS & GAMES");
        }
        if (is(p, "tv.okko.androidtv")) {
            return new Theme(0xFF120F1F, 0xFF261D46, 0xFF7D5FFF, "CINEMA & SERIES");
        }
        if (is(p, "com.amazon.tv.settings.v2", "com.android.tv.settings")) {
            return new Theme(0xFF12151A, 0xFF232934, 0xFFA4ADB9, "SYSTEM SETTINGS");
        }

        // Subtle custom Obsidian fallback using app's dominant accent
        int baseAccent = app.accentColor == 0 ? 0xFFE4ECF5
                : Color.rgb(
                        Math.min(255, Color.red(app.accentColor) + 90),
                        Math.min(255, Color.green(app.accentColor) + 90),
                        Math.min(255, Color.blue(app.accentColor) + 95));
        int subtleTint = Color.rgb(
                18 + Math.round(Color.red(baseAccent) * 0.14f),
                20 + Math.round(Color.green(baseAccent) * 0.14f),
                24 + Math.round(Color.blue(baseAccent) * 0.14f));
        String tag = app.category == null ? "TV APP" : app.category.toUpperCase();
        return new Theme(0xFF111419, subtleTint, baseAccent, tag);
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        if (w != lastW || h != lastH) {
            lastW = w;
            lastH = h;
            radialBg = new RadialGradient(VW * 0.78f, VH * 0.18f, VW * 0.72f,
                    new int[]{subtle, bg}, new float[]{0f, 1f}, Shader.TileMode.CLAMP);
            sheenBg = new LinearGradient(0f, 0f, VW * 0.65f, VH * 0.65f,
                    new int[]{0x10FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
        }

        c.save();
        c.scale(w / VW, h / VH);

        if (colorful) {
            // Classic Colorful Theme (matches user's as-is screenshot)
            // 1. Radial Obsidian base gradient
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(radialBg);
            c.drawRect(0f, 0f, VW, VH, paint);

            // 2. Subtle top-left diagonal specular sheen
            paint.setShader(sheenBg);
            c.drawRect(0f, 0f, VW, VH, paint);
            paint.setShader(null);

            // 3. Signature soft accent circle in top-right corner
            paint.setColor(TvTokens.withAlpha(accent, 0.085f));
            c.drawCircle(282f, 24f, 76f, paint);

            // 4. Custom minimalist logo lockup
            drawEmblem(c, app.packageName, app.title);

            // 5. Card footer hairline divider
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1f);
            paint.setColor(0x14FFFFFF);
            c.drawLine(22f, 148f, 298f, 148f, paint);

            // 6. Card footer uppercase tracked tagline
            paint.setStyle(Paint.Style.FILL);
            textPaint.setTypeface(TvTokens.FONT_MEDIUM);
            textPaint.setTextSize(10.5f);
            textPaint.setLetterSpacing(0.11f);
            textPaint.setColor(TvTokens.TEXT_SECONDARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText(tagline, 22f, 166.5f, textPaint);

            // 7. Card footer accent dot
            paint.setColor(TvTokens.withAlpha(accent, 0.90f));
            c.drawCircle(294f, 162.5f, 2.6f, paint);
        } else {
            // New Silent Luxury Titanium Default (clean flat matte surface, centered logo)
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setColor(focusedState ? TvTokens.SURFACE_2 : TvTokens.SURFACE_1);
            c.drawRect(0f, 0f, VW, VH, paint);

            // Center emblem vertically in the full 16:9 card
            c.save();
            c.translate(0f, 8f);
            drawEmblem(c, app.packageName, app.title);
            c.restore();
        }

        c.restore();
    }

    private void drawEmblem(Canvas c, String pkg, String label) {
        textPaint.setLetterSpacing(-0.02f);

        if (is(pkg, "com.netflix.ninja")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(TvTokens.withAlpha(accent, 0.86f));
            c.drawRect(136f, 48f, 147f, 118f, paint);
            c.drawRect(173f, 48f, 184f, 118f, paint);
            paint.setColor(accent);
            path.reset();
            path.moveTo(136f, 48f); path.lineTo(147f, 48f); path.lineTo(184f, 118f); path.lineTo(173f, 118f);
            path.close();
            c.drawPath(path, paint);

        } else if (is(pkg, "com.amazon.avod", "com.amazon.amazonvideo.livingroom")) {
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(28f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("prime video", 160f, 84f, textPaint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.2f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(accent);
            path.reset(); path.moveTo(118f, 99f); path.quadTo(160f, 118f, 202f, 99f); c.drawPath(path, paint);
            path.reset(); path.moveTo(195f, 95f); path.lineTo(203f, 99f); path.lineTo(198f, 106f); c.drawPath(path, paint);

        } else if (is(pkg, "com.amazon.firetv.youtube", "com.google.android.youtube.tv", "com.teamsmart.videomanager.tv")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            rf.set(78f, 67f, 122f, 97f);
            c.drawRoundRect(rf, 8f, 8f, paint);
            paint.setColor(TvTokens.TEXT_PRIMARY);
            path.reset(); path.moveTo(95f, 75f); path.lineTo(109f, 82f); path.lineTo(95f, 89f); path.close();
            c.drawPath(path, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(27f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("YouTube", 134f, 91f, textPaint);

        } else if (is(pkg, "com.google.android.youtube.tvmusic")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            c.drawCircle(104f, 82f, 18f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.9f);
            paint.setColor(TvTokens.TEXT_PRIMARY);
            c.drawCircle(104f, 82f, 10.5f, paint);
            paint.setStyle(Paint.Style.FILL);
            path.reset(); path.moveTo(100.5f, 76.5f); path.lineTo(110f, 82f); path.lineTo(100.5f, 87.5f); path.close();
            c.drawPath(path, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(27f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("Music", 134f, 91f, textPaint);

        } else if (is(pkg, "com.disney.disneyplus")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.6f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(accent);
            rf.set(96f, 52f, 204f, 108f);
            c.drawArc(rf, 195f, 145f, false, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(30f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("Disney+", 160f, 94f, textPaint);

        } else if (is(pkg, "com.spotify.tv.android")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(TvTokens.withAlpha(accent, 0.94f));
            c.drawCircle(102f, 82f, 18f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(0xFF0C1712);
            paint.setStrokeWidth(2.4f);
            path.reset(); path.moveTo(93f, 77f); path.quadTo(102f, 73f, 111f, 77f); c.drawPath(path, paint);
            paint.setStrokeWidth(2.1f);
            path.reset(); path.moveTo(95f, 83f); path.quadTo(102f, 80f, 109f, 83f); c.drawPath(path, paint);
            paint.setStrokeWidth(1.9f);
            path.reset(); path.moveTo(97f, 88f); path.quadTo(102f, 86f, 107f, 88f); c.drawPath(path, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(27f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("Spotify", 131f, 91f, textPaint);

        } else if (is(pkg, "tv.twitch.android.app")) {
            // Iconic Twitch speech-bubble glitch mark
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            path.reset();
            path.moveTo(94f, 64f); path.lineTo(126f, 64f); path.lineTo(126f, 88f);
            path.lineTo(116f, 98f); path.lineTo(106f, 98f); path.lineTo(99f, 104f);
            path.lineTo(99f, 98f); path.lineTo(90f, 98f); path.lineTo(90f, 70f);
            path.close();
            c.drawPath(path, paint);
            // Cutout interior
            paint.setColor(0xFF140E1F);
            c.drawRect(97f, 69f, 121f, 91f, paint);
            // Two signature eyes
            paint.setColor(TvTokens.TEXT_PRIMARY);
            c.drawRect(105f, 74f, 109f, 84f, paint);
            c.drawRect(114f, 74f, 118f, 84f, paint);
            // Wordmark
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(28f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("twitch", 138f, 92f, textPaint);

        } else if (isAlexa(pkg, label)) {
            // Iconic Alexa open cyan ring mark
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5.2f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(accent);
            rf.set(92f, 66f, 126f, 100f);
            c.drawArc(rf, 120f, 300f, false, paint);
            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(109f, 99f, 3.0f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(30f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("alexa", 140f, 92f, textPaint);

        } else if (is(pkg, "com.apple.atve.amazon.appletv", "com.apple.atve.androidtv.appletv")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.4f);
            paint.setColor(TvTokens.withAlpha(accent, 0.9f));
            c.drawCircle(122f, 82f, 14f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            path.reset(); path.moveTo(118f, 75f); path.lineTo(130f, 82f); path.lineTo(118f, 89f); path.close();
            c.drawPath(path, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(34f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("tv+", 148f, 93f, textPaint);

        } else if (is(pkg, "com.wbd.stream", "com.hbo.hbonow")) {
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(46f);
            textPaint.setLetterSpacing(-0.04f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("max", 160f, 97f, textPaint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            c.drawCircle(163.5f, 82.5f, 4.2f, paint);

        } else if (is(pkg, "com.cbs.ott", "com.cbs.ca", "com.viacomcbs.paramountplus")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.3f);
            paint.setColor(accent);
            c.drawCircle(160f, 70f, 22f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(TvTokens.TEXT_PRIMARY);
            path.reset(); path.moveTo(146f, 80f); path.lineTo(160f, 59f); path.lineTo(174f, 80f); path.close();
            c.drawPath(path, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(21f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("Paramount+", 160f, 114f, textPaint);

        } else if (is(pkg, "com.dazn")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.8f);
            paint.setColor(TvTokens.TEXT_PRIMARY);
            c.drawRect(132f, 54f, 188f, 110f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(22f);
            textPaint.setLetterSpacing(0.06f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("DA", 160f, 78f, textPaint);
            c.drawText("ZN", 160f, 100f, textPaint);

        } else if (is(pkg, "it.rainet.androidtv", "it.rainet.raiplay")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            rf.set(92f, 62f, 134f, 104f);
            c.drawRoundRect(rf, 5f, 5f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(21f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("Rai", 113f, 90f, textPaint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(30f);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("Play", 145f, 93f, textPaint);

        } else if (is(pkg, "com.mediaset.infinitytv", "it.mediaset.infinitytv")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4.0f);
            paint.setColor(accent);
            c.drawCircle(96f, 82f, 9.5f, paint);
            c.drawCircle(114.5f, 82f, 9.5f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(28f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("Infinity", 136f, 91f, textPaint);

        } else if (is(pkg, "com.bskyb.nowtv.beta", "com.nowtv.tv", "it.sky.now") || (pkg != null && pkg.contains("nowtv"))) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.6f);
            paint.setColor(accent);
            rf.set(94f, 56f, 226f, 108f);
            c.drawRoundRect(rf, 26f, 26f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(34f);
            textPaint.setLetterSpacing(0.08f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("NOW", 160f, 94f, textPaint);

        } else if (is(pkg, "com.discovery.discoveryplus.androidtv", "com.discovery.dplay")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            c.drawCircle(90f, 82f, 13f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(26f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("discovery+", 111f, 91f, textPaint);

        } else if (is(pkg, "it.telecomitalia.cubovision")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            c.drawRect(82f, 67f, 134f, 72f, paint);
            c.drawRect(82f, 93f, 134f, 98f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(23f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("TIM", 108f, 90f, textPaint);
            textPaint.setTypeface(TvTokens.FONT_MEDIUM);
            textPaint.setTextSize(23f);
            textPaint.setLetterSpacing(0.08f);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("VISION", 145f, 90f, textPaint);

        } else if (is(pkg, "com.crunchyroll.crunchyroid")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            c.drawCircle(94f, 82f, 16f, paint);
            paint.setColor(0xFF1A1109);
            c.drawCircle(98f, 85f, 10.5f, paint);
            paint.setColor(accent);
            c.drawCircle(100f, 82f, 6.2f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(23f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("crunchyroll", 120f, 90f, textPaint);

        } else if (is(pkg, "com.mubi")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(TvTokens.TEXT_PRIMARY);
            // Iconic 7-dot MUBI mark
            c.drawCircle(92f, 71f, 3.8f, paint);
            c.drawCircle(103f, 71f, 3.8f, paint);
            c.drawCircle(92f, 82f, 3.8f, paint);
            c.drawCircle(103f, 82f, 3.8f, paint);
            c.drawCircle(114f, 82f, 3.8f, paint);
            c.drawCircle(92f, 93f, 3.8f, paint);
            c.drawCircle(103f, 93f, 3.8f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(30f);
            textPaint.setLetterSpacing(0.08f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("MUBI", 130f, 93f, textPaint);

        } else if (is(pkg, "tv.wuaki.apptv", "com.rakuten.tv")) {
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(28f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("Rakuten TV", 160f, 88f, textPaint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            c.drawRect(108f, 96f, 212f, 100f, paint);

        } else if (is(pkg, "tv.pluto.android")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4.5f);
            paint.setColor(accent);
            c.drawCircle(100f, 82f, 14f, paint);
            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(100f, 82f, 4.5f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(27f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("pluto tv", 126f, 91f, textPaint);

        } else if (is(pkg, "com.tubitv")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            rf.set(112f, 56f, 208f, 108f);
            c.drawRoundRect(rf, 26f, 26f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(32f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("tubi", 160f, 93f, textPaint);

        } else if (is(pkg, "com.peacocktv.peacockandroid")) {
            int[] dots = {0xFF00B4D8, 0xFF2EC4B6, 0xFFFFD166, 0xFFF77F00, 0xFFEF476F, 0xFF8338EC};
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < dots.length; i++) {
                paint.setColor(dots[i]);
                float dx = 104f + (i / 3) * 10f;
                float dy = 70f + (i % 3) * 11f;
                c.drawCircle(dx, dy, 3.6f, paint);
            }
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(26f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("peacock", 128f, 90f, textPaint);

        } else if (is(pkg, "com.plexapp.android")) {
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(32f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.RIGHT);
            c.drawText("plex", 142f, 92f, textPaint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            path.reset(); path.moveTo(154f, 64f); path.lineTo(178f, 82f); path.lineTo(154f, 100f); path.lineTo(163f, 82f);
            path.close();
            c.drawPath(path, paint);

        } else if (is(pkg, "org.jellyfin.androidtv")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.2f);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(accent);
            path.reset(); path.moveTo(106f, 62f); path.lineTo(124f, 96f); path.lineTo(88f, 96f); path.close();
            c.drawPath(path, paint);
            paint.setStyle(Paint.Style.FILL);
            path.reset(); path.moveTo(106f, 76f); path.lineTo(114f, 91f); path.lineTo(98f, 91f); path.close();
            c.drawPath(path, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(27f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("Jellyfin", 136f, 91f, textPaint);

        } else if (is(pkg, "org.xbmc.kodi")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            path.reset(); path.moveTo(108f, 60f); path.lineTo(130f, 82f); path.lineTo(108f, 104f); path.lineTo(86f, 82f); path.close();
            c.drawPath(path, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.0f);
            paint.setColor(0xFF0E171D);
            c.drawLine(98f, 72f, 118f, 92f, paint);
            c.drawLine(118f, 72f, 98f, 92f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(29f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("Kodi", 144f, 92f, textPaint);

        } else if (is(pkg, "org.videolan.vlc")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            path.reset(); path.moveTo(108f, 60f); path.lineTo(124f, 99f); path.lineTo(92f, 99f); path.close();
            c.drawPath(path, paint);
            paint.setColor(TvTokens.TEXT_PRIMARY);
            c.drawRect(98f, 79f, 118f, 84f, paint);
            c.drawRect(95f, 89f, 121f, 94f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(30f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("VLC", 138f, 92f, textPaint);

        } else if (is(pkg, "com.stremio.one")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            path.reset(); path.moveTo(106f, 62f); path.lineTo(126f, 82f); path.lineTo(106f, 102f); path.lineTo(86f, 82f); path.close();
            c.drawPath(path, paint);
            paint.setColor(TvTokens.TEXT_PRIMARY);
            path.reset(); path.moveTo(102f, 74f); path.lineTo(114f, 82f); path.lineTo(102f, 90f); path.close();
            c.drawPath(path, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(26f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("Stremio", 138f, 91f, textPaint);

        } else if (is(pkg, "com.valvesoftware.steamlink")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.2f);
            paint.setColor(accent);
            c.drawCircle(94f, 82f, 15f, paint);
            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(98f, 76f, 5.2f, paint);
            c.drawCircle(89f, 88f, 4.0f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.8f);
            c.drawLine(89f, 88f, 98f, 76f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(24f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("Steam Link", 122f, 90f, textPaint);

        } else if (is(pkg, "com.airconsole.androidtv")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.0f);
            paint.setColor(accent);
            rf.set(78f, 69f, 114f, 95f);
            c.drawRoundRect(rf, 8f, 8f, paint);
            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(90f, 82f, 2.8f, paint);
            c.drawCircle(102f, 82f, 2.8f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(24f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("AirConsole", 126f, 90f, textPaint);

        } else if (is(pkg, "com.limelight")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            c.drawCircle(98f, 82f, 14f, paint);
            paint.setColor(0xFF0E141C);
            c.drawCircle(104f, 78f, 11f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(25f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("Moonlight", 124f, 90f, textPaint);

        } else if (is(pkg, "com.amazon.spiderpork")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            c.drawCircle(102f, 82f, 16f, paint);
            paint.setColor(0xFF141022);
            c.drawCircle(108f, 78f, 12f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(27f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("luna", 132f, 91f, textPaint);

        } else if (is(pkg, "com.vimeo.android.videoapp")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            rf.set(92f, 66f, 124f, 98f);
            c.drawRoundRect(rf, 8f, 8f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(21f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("v", 108f, 89f, textPaint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(28f);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("vimeo", 136f, 91f, textPaint);

        } else if (is(pkg, "com.amazon.bueller.music")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.2f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(accent);
            path.reset(); path.moveTo(86f, 92f); path.quadTo(104f, 102f, 122f, 92f); c.drawPath(path, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(27f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("music", 134f, 90f, textPaint);

        } else if (is(pkg, "com.android.vending")) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            path.reset(); path.moveTo(88f, 65f); path.lineTo(116f, 82f); path.lineTo(88f, 99f); path.close();
            c.drawPath(path, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(24f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("Play Store", 128f, 90f, textPaint);

        } else if (is(pkg, "tv.okko.androidtv")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.0f);
            paint.setColor(accent);
            c.drawCircle(116f, 82f, 11f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_BOLD);
            textPaint.setTextSize(30f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("okko", 138f, 92f, textPaint);

        } else if (is(pkg, "com.amazon.tv.settings.v2", "com.android.tv.settings")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.4f);
            paint.setColor(accent);
            c.drawCircle(100f, 82f, 12f, paint);
            c.drawCircle(100f, 82f, 5f, paint);
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(24f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.LEFT);
            String wm = label == null ? "Settings" : label;
            if (wm.length() > 12) wm = wm.substring(0, 11) + "…";
            c.drawText(wm, 124f, 90f, textPaint);

        } else {
            // Clean Obsidian custom wordmark for every other app
            String wm = label == null ? "" : label;
            if (wm.length() > 13) wm = wm.substring(0, 12) + "…";
            textPaint.setTypeface(TvTokens.FONT_DISPLAY_SEMI);
            textPaint.setTextSize(wm.length() > 10 ? 22f : 26f);
            textPaint.setColor(TvTokens.TEXT_PRIMARY);
            textPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText(wm, 166f, 90f, textPaint);

            float tw = textPaint.measureText(wm);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            rf.set(166f - tw / 2f - 22f, 75f, 166f - tw / 2f - 10f, 87f);
            c.drawRoundRect(rf, 3f, 3f, paint);
        }
    }
}
