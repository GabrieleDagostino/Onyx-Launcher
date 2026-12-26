package it.minimal.tvlauncher.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Non-intrusive bottom pill toast matching #tv-toast from the design prototype. */
public final class ToastPill extends TextView {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable hideTask = new Runnable() {
        @Override public void run() {
            animate().alpha(0f).translationY(TvTokens.dpf(getContext(), 14))
                    .setDuration(180L).setInterpolator(TvTokens.EASE_TV).start();
        }
    };

    public ToastPill(Context c) {
        super(c);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(TvTokens.SURFACE_2);
        bg.setCornerRadius(TvTokens.dpf(c, 999));
        bg.setStroke(TvTokens.dp(c, 1), TvTokens.BORDER_STRONG);
        setBackground(bg);
        setTextColor(TvTokens.TEXT_PRIMARY);
        setTypeface(TvTokens.FONT_MEDIUM);
        setTextSize(14);
        setSingleLine(true);
        setEllipsize(TextUtils.TruncateAt.END);
        setPadding(TvTokens.dp(c, 22), TvTokens.dp(c, 10), TvTokens.dp(c, 22), TvTokens.dp(c, 10));
        setElevation(TvTokens.dpf(c, 12));
        setAlpha(0f);
        setTranslationY(TvTokens.dpf(c, 14));
        setGravity(Gravity.CENTER);
        setVisibility(View.VISIBLE);
    }

    public void show(String msg) {
        handler.removeCallbacks(hideTask);
        setText(msg);
        animate().cancel();
        animate().alpha(1f).translationY(0f)
                .setDuration(180L).setInterpolator(TvTokens.EASE_TV).start();
        handler.postDelayed(hideTask, TvTokens.TOAST_DURATION_MS);
    }

    public FrameLayout.LayoutParams createLayoutParams(Context c) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        lp.bottomMargin = TvTokens.dp(c, 68);
        return lp;
    }
}
