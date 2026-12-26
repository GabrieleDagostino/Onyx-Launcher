package it.minimal.tvlauncher.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

/** Minimal breathing house emblem shown on the black cover during fallback redirects. */
public final class LoaderView extends View {
    private static final long BREATH_MS = 1500;
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path roofPath = new Path();
    private final Path wallsPath = new Path();
    private long start;

    public LoaderView(Context c) {
        super(c);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        strokePaint.setColor(0xFFF5F7FA);

        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(0xFF5EC28A);
    }

    public void restart() {
        start = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        float u = Math.min(w, h);
        float cx = w / 2f;
        float cy = h / 2f;
        strokePaint.setStrokeWidth(u * 0.055f);

        roofPath.reset();
        roofPath.moveTo(cx - u * 0.34f, cy - u * 0.02f);
        roofPath.lineTo(cx, cy - u * 0.32f);
        roofPath.lineTo(cx + u * 0.34f, cy - u * 0.02f);

        wallsPath.reset();
        wallsPath.moveTo(cx - u * 0.24f, cy - u * 0.07f);
        wallsPath.lineTo(cx - u * 0.24f, cy + u * 0.28f);
        wallsPath.lineTo(cx + u * 0.24f, cy + u * 0.28f);
        wallsPath.lineTo(cx + u * 0.24f, cy - u * 0.07f);
    }

    @Override
    protected void onDraw(Canvas c) {
        long t = (SystemClock.uptimeMillis() - start) % BREATH_MS;
        float b = 0.5f - 0.5f * (float) Math.cos(2 * Math.PI * t / BREATH_MS);
        float scale = 0.94f + 0.06f * b;
        int alpha = Math.round(115 + 140 * b);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float r = Math.min(getWidth(), getHeight()) * 0.055f;

        c.save();
        c.scale(scale, scale, cx, cy);
        strokePaint.setAlpha(alpha);
        c.drawPath(roofPath, strokePaint);
        c.drawPath(wallsPath, strokePaint);
        dotPaint.setAlpha(Math.round(140 + 115 * b));
        c.drawCircle(cx, cy + Math.min(getWidth(), getHeight()) * 0.08f, r, dotPaint);
        c.restore();

        if (getVisibility() == VISIBLE && isAttachedToWindow()) {
            postInvalidateOnAnimation();
        }
    }
}
