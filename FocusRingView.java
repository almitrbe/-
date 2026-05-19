package com.ex.ex.widgets;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/**
 * حلقة التركيز الاحترافية.
 * تظهر عند لمس الشاشة بأنيميشن Scale-in ناعم
 * تتحول ذهبية عند قفل التركيز (AFL)
 * تختفي تدريجياً Fade Out بعد 1.8 ثانية
 */
public class FocusRingView extends View {

    // ─── Colors ───────────────────────────────────
    private static final int RING_COLOR        = 0xFFFFFFFF;
    private static final int RING_COLOR_LOCKED = 0xFFFFCC00;

    // ─── Dimensions ───────────────────────────────
    private static final float RING_SIZE_DP        = 80f;
    private static final float RING_SIZE_LOCKED_DP = 54f;
    private static final float STROKE_DP           = 2.2f;
    private static final float CORNER_LEN_DP       = 14f;

    // ─── Timing ───────────────────────────────────
    private static final long FADE_DELAY_MS    = 1800L;
    private static final long FADE_DURATION_MS = 600L;
    private static final long SHOW_DURATION_MS = 200L;

    // ─── Paints ───────────────────────────────────
    private final Paint ringPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cornerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ringRect    = new RectF();

    // ─── State ────────────────────────────────────
    private float centerX = 0f, centerY = 0f;
    private float ringSize, ringSizeLocked, cornerLen;
    private boolean isLocked  = false;
    private boolean isDrawing = false;

    private AnimatorSet showAnimator;
    private Runnable    fadeRunnable;

    // ─────────────────────────────────────────────

    public FocusRingView(Context context) {
        super(context);
        init(context);
    }

    public FocusRingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        float d = context.getResources().getDisplayMetrics().density;
        ringSize       = RING_SIZE_DP        * d;
        ringSizeLocked = RING_SIZE_LOCKED_DP * d;
        cornerLen      = CORNER_LEN_DP       * d;

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(STROKE_DP * d);
        ringPaint.setColor(RING_COLOR);

        cornerPaint.setStyle(Paint.Style.STROKE);
        cornerPaint.setStrokeWidth((STROKE_DP + 0.8f) * d);
        cornerPaint.setColor(RING_COLOR);
        cornerPaint.setStrokeCap(Paint.Cap.ROUND);

        setVisibility(INVISIBLE);
        setAlpha(0f);
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
    }

    // ─────────────────────────────────────────────
    //  PUBLIC API
    // ─────────────────────────────────────────────

    /**
     * يُظهر حلقة التركيز في الموضع المحدد
     */
    public void showAt(float x, float y) {
        cancelAll();
        isLocked  = false;
        isDrawing = true;
        centerX   = x;
        centerY   = y;

        ringPaint.setColor(RING_COLOR);
        cornerPaint.setColor(RING_COLOR);

        setVisibility(VISIBLE);
        setAlpha(0f);
        setScaleX(1.4f);
        setScaleY(1.4f);
        invalidate();

        // Scale in + fade in
        AnimatorSet set = new AnimatorSet();
        ObjectAnimator sx   = ObjectAnimator.ofFloat(this, "scaleX", 1.4f, 1f);
        ObjectAnimator sy   = ObjectAnimator.ofFloat(this, "scaleY", 1.4f, 1f);
        ObjectAnimator fade = ObjectAnimator.ofFloat(this, "alpha",  0f,   1f);
        sx.setInterpolator(new DecelerateInterpolator(2f));
        sy.setInterpolator(new DecelerateInterpolator(2f));
        sx.setDuration(SHOW_DURATION_MS);
        sy.setDuration(SHOW_DURATION_MS);
        fade.setDuration(SHOW_DURATION_MS - 40);
        set.playTogether(sx, sy, fade);
        showAnimator = set;
        set.start();

        scheduleFadeOut();
    }

    /**
     * تحوّل الحلقة ذهبية ومقفولة (لا تختفي تلقائياً)
     */
    public void setLocked(boolean locked) {
        isLocked = locked;

        if (locked) {
            cancelFadeOut();
            ringPaint.setColor(RING_COLOR_LOCKED);
            cornerPaint.setColor(RING_COLOR_LOCKED);
            setVisibility(VISIBLE);
            isDrawing = true;

            // Pulse animation for lock confirmation
            AnimatorSet lockPulse = new AnimatorSet();
            ObjectAnimator sx = ObjectAnimator.ofFloat(this, "scaleX", 1f, 1.15f, 0.95f, 1f);
            ObjectAnimator sy = ObjectAnimator.ofFloat(this, "scaleY", 1f, 1.15f, 0.95f, 1f);
            sx.setDuration(400);
            sy.setDuration(400);
            sx.setInterpolator(new OvershootInterpolator(2f));
            sy.setInterpolator(new OvershootInterpolator(2f));
            lockPulse.playTogether(sx, sy);
            animate().alpha(1f).setDuration(180).start();
            lockPulse.start();
        } else {
            ringPaint.setColor(RING_COLOR);
            cornerPaint.setColor(RING_COLOR);
            scheduleFadeOut();
        }
        invalidate();
    }

    /**
     * يُظهر نبضة "تم التركيز" (اختياري)
     */
    public void showFocused() {
        cancelFadeOut();
        ObjectAnimator pulse = ObjectAnimator.ofFloat(this, "scaleX",
                getScaleX(), 0.88f, 0.96f, 1f);
        pulse.setDuration(380);
        pulse.setInterpolator(new OvershootInterpolator(1.8f));
        pulse.start();
        ObjectAnimator pulseY = ObjectAnimator.ofFloat(this, "scaleY",
                getScaleY(), 0.88f, 0.96f, 1f);
        pulseY.setDuration(380);
        pulseY.start();
        scheduleFadeOut();
    }

    /**
     * يُخفي الحلقة فوراً بأنيميشن
     */
    public void hide() {
        cancelAll();
        isDrawing = false;
        isLocked  = false;
        animate()
                .alpha(0f)
                .setDuration(FADE_DURATION_MS)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> setVisibility(INVISIBLE))
                .start();
    }

    public boolean isLocked() { return isLocked; }

    // ─────────────────────────────────────────────
    //  DRAW
    // ─────────────────────────────────────────────

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!isDrawing && getAlpha() == 0f) return;

        float size = isLocked ? ringSizeLocked : ringSize;
        float half = size / 2f;

        ringRect.set(centerX - half, centerY - half, centerX + half, centerY + half);
        canvas.drawOval(ringRect, ringPaint);

        // Corner brackets
        float cl = cornerLen / 2f;
        float cx = centerX, cy = centerY;

        // Top-left
        canvas.drawLine(cx - half, cy - half, cx - half + cl, cy - half, cornerPaint);
        canvas.drawLine(cx - half, cy - half, cx - half, cy - half + cl, cornerPaint);
        // Top-right
        canvas.drawLine(cx + half - cl, cy - half, cx + half, cy - half, cornerPaint);
        canvas.drawLine(cx + half, cy - half, cx + half, cy - half + cl, cornerPaint);
        // Bottom-left
        canvas.drawLine(cx - half, cy + half - cl, cx - half, cy + half, cornerPaint);
        canvas.drawLine(cx - half, cy + half, cx - half + cl, cy + half, cornerPaint);
        // Bottom-right
        canvas.drawLine(cx + half - cl, cy + half, cx + half, cy + half, cornerPaint);
        canvas.drawLine(cx + half, cy + half - cl, cx + half, cy + half, cornerPaint);
    }

    // ─────────────────────────────────────────────
    //  HELPERS
    // ─────────────────────────────────────────────

    private void scheduleFadeOut() {
        cancelFadeOut();
        fadeRunnable = () -> {
            if (!isLocked) {
                animate()
                        .alpha(0f)
                        .setDuration(FADE_DURATION_MS)
                        .setInterpolator(new AccelerateDecelerateInterpolator())
                        .withEndAction(() -> {
                            if (!isLocked) {
                                isDrawing = false;
                                setVisibility(INVISIBLE);
                            }
                        })
                        .start();
            }
        };
        postDelayed(fadeRunnable, FADE_DELAY_MS);
    }

    private void cancelFadeOut() {
        if (fadeRunnable != null) {
            removeCallbacks(fadeRunnable);
            fadeRunnable = null;
        }
    }

    private void cancelAll() {
        cancelFadeOut();
        if (showAnimator != null && showAnimator.isRunning()) showAnimator.cancel();
        animate().cancel();
    }

    /**
     * يُظهر حالة قفل مباشرة في نقطة محددة
     */
    public void showLocked(float x, float y) {
        centerX = x;
        centerY = y;
        setLocked(true);
    }
}
