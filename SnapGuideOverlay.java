package com.ex.ex.widgets;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * طبقة تُرسم فوق جميع الـ Widgets لعرض خطوط المحاذاة (Snap Guides).
 * تُستدعى من OverlayWidget لحظة الالتقاط المغناطيسي.
 */
public class SnapGuideOverlay extends View {

    private final Paint hLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint vLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private boolean showH = false;
    private boolean showV = false;
    private float guideY = 0f;
    private float guideX = 0f;
    private float alpha = 1f;
    private ValueAnimator hideAnimator;
    private Runnable autoHideRunnable;

    private static final long AUTO_HIDE_DELAY_MS = 800L;
    private static final long FADE_DURATION_MS = 350L;

    public SnapGuideOverlay(Context context) {
        super(context);
        init(context);
    }

    public SnapGuideOverlay(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        float density = context.getResources().getDisplayMetrics().density;

        hLinePaint.setColor(0xCCFF4444);
        hLinePaint.setStyle(Paint.Style.STROKE);
        hLinePaint.setStrokeWidth(1.5f * density);
        hLinePaint.setPathEffect(new DashPathEffect(new float[]{6f * density, 3f * density}, 0f));

        vLinePaint.setColor(0xCCFF4444);
        vLinePaint.setStyle(Paint.Style.STROKE);
        vLinePaint.setStrokeWidth(1.5f * density);
        vLinePaint.setPathEffect(new DashPathEffect(new float[]{6f * density, 3f * density}, 0f));

        centerDotPaint.setColor(0xFFFF4444);
        centerDotPaint.setStyle(Paint.Style.FILL);

        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
        setAlpha(0f);
    }

    /**
     * يُظهر خطوط المحاذاة في الموضع المحدد
     */
    public void showGuides(boolean showHorizontal, float y, boolean showVertical, float x) {
        cancelHide();
        this.showH = showHorizontal;
        this.showV = showVertical;
        this.guideY = y;
        this.guideX = x;

        if (!showH && !showV) {
            hide();
            return;
        }

        // Fade in
        animate().cancel();
        animate()
                .alpha(1f)
                .setDuration(120)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        invalidate();

        scheduleAutoHide();
    }

    /**
     * يُخفي خطوط المحاذاة فوراً
     */
    public void hide() {
        cancelHide();
        animate().cancel();
        animate()
                .alpha(0f)
                .setDuration(FADE_DURATION_MS)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    showH = false;
                    showV = false;
                    invalidate();
                })
                .start();
    }

    /**
     * إخفاء فوري بدون أنيميشن (عند رفع الإصبع)
     */
    public void hideImmediate() {
        cancelHide();
        animate().cancel();
        setAlpha(0f);
        showH = false;
        showV = false;
        invalidate();
    }

    private void scheduleAutoHide() {
        cancelHide();
        autoHideRunnable = this::hide;
        postDelayed(autoHideRunnable, AUTO_HIDE_DELAY_MS);
    }

    private void cancelHide() {
        if (autoHideRunnable != null) {
            removeCallbacks(autoHideRunnable);
            autoHideRunnable = null;
        }
        if (hideAnimator != null && hideAnimator.isRunning()) {
            hideAnimator.cancel();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!showH && !showV) return;

        int width = getWidth();
        int height = getHeight();

        if (showH) {
            canvas.drawLine(0, guideY, width, guideY, hLinePaint);
            // Center dot
            if (showV) {
                canvas.drawCircle(guideX, guideY, 5f, centerDotPaint);
            } else {
                canvas.drawCircle(width / 2f, guideY, 4f, centerDotPaint);
            }
        }

        if (showV) {
            canvas.drawLine(guideX, 0, guideX, height, vLinePaint);
            if (!showH) {
                canvas.drawCircle(guideX, height / 2f, 4f, centerDotPaint);
            }
        }
    }
}
