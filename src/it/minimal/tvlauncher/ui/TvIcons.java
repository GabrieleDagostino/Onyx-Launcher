package it.minimal.tvlauncher.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Lightweight stroke vector icons mirroring TV_ICONS in apps.js (zero asset bloat). */
public final class TvIcons {
    public static final int WIFI = 1;
    public static final int SETTINGS = 2;
    public static final int GRID = 3;
    public static final int HDMI = 4;
    public static final int SLIDERS = 5;
    public static final int MOVE = 6;
    public static final int EYE_OFF = 7;
    public static final int PIN = 8;
    public static final int INFO = 9;
    public static final int VOLUME = 10;
    public static final int MOON = 11;
    public static final int SUN = 12;
    public static final int BLUETOOTH = 13;
    public static final int SHIELD = 14;
    public static final int PLAY = 15;
    public static final int CHECK = 16;
    public static final int HOME = 17;
    public static final int TRASH = 18;
    public static final int COFFEE = 19;
    public static final int CHEVRON_LEFT = 20;

    private TvIcons() {}

    public static View iconView(Context c, final int icon, final int color, int sizeDp) {
        final int px = TvTokens.dp(c, sizeDp);
        View v = new View(c) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setColor(color);
            }
            @Override protected void onDraw(Canvas canvas) {
                float w = getWidth(), h = getHeight();
                float s = Math.min(w, h) / 24f;
                p.setStrokeWidth(1.85f * s);
                canvas.save();
                canvas.scale(s, s);
                drawIcon(canvas, p, icon);
                canvas.restore();
            }
        };
        v.setLayoutParams(new android.widget.LinearLayout.LayoutParams(px, px));
        return v;
    }

    public static void drawIcon(Canvas c, Paint p, int icon) {
        RectF r = new RectF();
        Path path = new Path();
        switch (icon) {
            case WIFI:
                r.set(1.5f, 5.5f, 22.5f, 26.5f);
                c.drawArc(r, 225, 90, false, p);
                r.set(5f, 9.5f, 19f, 23.5f);
                c.drawArc(r, 225, 90, false, p);
                r.set(8.5f, 13.5f, 15.5f, 20.5f);
                c.drawArc(r, 225, 90, false, p);
                c.drawPoint(12, 19.5f, p);
                break;
            case SETTINGS:
                c.drawCircle(12, 12, 3.3f, p);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4.0;
                    float x1 = (float) (12 + Math.cos(a) * 6.8);
                    float y1 = (float) (12 + Math.sin(a) * 6.8);
                    float x2 = (float) (12 + Math.cos(a) * 9.5);
                    float y2 = (float) (12 + Math.sin(a) * 9.5);
                    c.drawLine(x1, y1, x2, y2, p);
                }
                c.drawCircle(12, 12, 6.8f, p);
                break;
            case GRID:
                r.set(3, 3, 10, 10); c.drawRoundRect(r, 1.5f, 1.5f, p);
                r.set(14, 3, 21, 10); c.drawRoundRect(r, 1.5f, 1.5f, p);
                r.set(14, 14, 21, 21); c.drawRoundRect(r, 1.5f, 1.5f, p);
                r.set(3, 14, 10, 21); c.drawRoundRect(r, 1.5f, 1.5f, p);
                break;
            case HDMI:
                r.set(2, 5, 22, 17); c.drawRoundRect(r, 2, 2, p);
                c.drawLine(8, 21, 16, 21, p);
                c.drawLine(12, 17, 12, 21, p);
                break;
            case SLIDERS:
                c.drawLine(4, 21, 4, 14, p); c.drawLine(4, 10, 4, 3, p);
                c.drawLine(12, 21, 12, 12, p); c.drawLine(12, 8, 12, 3, p);
                c.drawLine(20, 21, 20, 16, p); c.drawLine(20, 12, 20, 3, p);
                c.drawLine(1.5f, 14, 6.5f, 14, p);
                c.drawLine(9.5f, 8, 14.5f, 8, p);
                c.drawLine(17.5f, 16, 22.5f, 16, p);
                break;
            case MOVE:
                c.drawLine(3, 12, 21, 12, p);
                c.drawLine(12, 3, 12, 21, p);
                path.moveTo(6, 9); path.lineTo(3, 12); path.lineTo(6, 15);
                path.moveTo(18, 9); path.lineTo(21, 12); path.lineTo(18, 15);
                path.moveTo(9, 6); path.lineTo(12, 3); path.lineTo(15, 6);
                path.moveTo(9, 18); path.lineTo(12, 21); path.lineTo(15, 18);
                c.drawPath(path, p);
                break;
            case EYE_OFF:
                path.moveTo(3, 3); path.lineTo(21, 21);
                path.moveTo(9.9f, 9.9f); path.lineTo(14.1f, 14.1f);
                c.drawPath(path, p);
                r.set(3, 6, 21, 18);
                c.drawArc(r, 200, 140, false, p);
                c.drawArc(r, 20, 140, false, p);
                break;
            case PIN:
                c.drawLine(12, 16, 12, 22, p);
                path.moveTo(6, 16); path.lineTo(18, 16);
                path.moveTo(8, 16); path.lineTo(9, 9); path.lineTo(7, 5);
                path.lineTo(17, 5); path.lineTo(15, 9); path.lineTo(16, 16);
                c.drawPath(path, p);
                break;
            case INFO:
                c.drawCircle(12, 12, 9.5f, p);
                c.drawLine(12, 11, 12, 16.5f, p);
                c.drawPoint(12, 7.8f, p);
                break;
            case VOLUME:
                path.moveTo(11, 5); path.lineTo(6, 9); path.lineTo(2.5f, 9);
                path.lineTo(2.5f, 15); path.lineTo(6, 15); path.lineTo(11, 19); path.close();
                c.drawPath(path, p);
                r.set(12.5f, 8.5f, 18.5f, 15.5f); c.drawArc(r, -50, 100, false, p);
                r.set(12f, 5.5f, 22f, 18.5f); c.drawArc(r, -55, 110, false, p);
                break;
            case MOON:
                r.set(4, 3, 21, 20);
                c.drawArc(r, 40, 260, false, p);
                path.moveTo(14.5f, 3.8f); path.quadTo(11, 12, 19.5f, 14.5f);
                c.drawPath(path, p);
                break;
            case SUN:
                c.drawCircle(12, 12, 4.5f, p);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4.0;
                    c.drawLine((float) (12 + Math.cos(a) * 7.2), (float) (12 + Math.sin(a) * 7.2),
                            (float) (12 + Math.cos(a) * 9.8), (float) (12 + Math.sin(a) * 9.8), p);
                }
                break;
            case BLUETOOTH:
                path.moveTo(7, 7); path.lineTo(17, 16.5f); path.lineTo(12, 21.5f);
                path.lineTo(12, 2.5f); path.lineTo(17, 7.5f); path.lineTo(7, 17);
                c.drawPath(path, p);
                break;
            case SHIELD:
                path.moveTo(12, 3); path.lineTo(20, 6.5f);
                path.lineTo(20, 12); path.quadTo(20, 18.5f, 12, 21.5f);
                path.quadTo(4, 18.5f, 4, 12); path.lineTo(4, 6.5f); path.close();
                c.drawPath(path, p);
                break;
            case PLAY:
                path.moveTo(7, 4.5f); path.lineTo(19, 12); path.lineTo(7, 19.5f); path.close();
                c.drawPath(path, p);
                break;
            case CHECK:
                path.moveTo(5, 12.5f); path.lineTo(10, 17.5f); path.lineTo(19, 7);
                c.drawPath(path, p);
                break;
            case COFFEE:
                path.moveTo(4, 10); path.lineTo(16, 10);
                path.lineTo(16, 15.5f);
                path.quadTo(16, 19.5f, 12, 19.5f);
                path.lineTo(8, 19.5f);
                path.quadTo(4, 19.5f, 4, 15.5f);
                path.close();
                c.drawPath(path, p);
                r.set(14.5f, 11, 20, 16.5f);
                c.drawArc(r, -80, 160, false, p);
                c.drawLine(3, 21.5f, 17.5f, 21.5f, p);
                c.drawLine(7.5f, 7, 7.5f, 4.2f, p);
                c.drawLine(10.5f, 7, 10.5f, 3.2f, p);
                c.drawLine(13.5f, 7, 13.5f, 4.2f, p);
                break;
            case TRASH:
                c.drawLine(3.5f, 6, 20.5f, 6, p);
                path.moveTo(9, 6); path.lineTo(9, 4); path.lineTo(15, 4); path.lineTo(15, 6);
                path.moveTo(6, 6); path.lineTo(7, 20); path.lineTo(17, 20); path.lineTo(18, 6);
                c.drawPath(path, p);
                c.drawLine(10, 10.5f, 10, 16.5f, p);
                c.drawLine(14, 10.5f, 14, 16.5f, p);
                break;
            case CHEVRON_LEFT:
                path.moveTo(15, 18); path.lineTo(9, 12); path.lineTo(15, 6);
                c.drawPath(path, p);
                break;
            case HOME:
            default:
                path.moveTo(3, 10.5f); path.lineTo(12, 3); path.lineTo(21, 10.5f);
                path.moveTo(5.5f, 9.5f); path.lineTo(5.5f, 20); path.lineTo(18.5f, 20); path.lineTo(18.5f, 9.5f);
                c.drawPath(path, p);
                break;
        }
    }
}
