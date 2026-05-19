package com.ex.ex.widgets;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;

import com.ex.ex.models.WidgetConfig;

/**
 * الأساس المشترك لجميع الـ Widgets.
 *
 * يدعم:
 * 1. نظام Snap مغناطيسي (وسط + حواف) مع إشعار SnapGuideOverlay
 * 2. نظام Layers: قفل، إخفاء، شفافية، ترتيب Z
 * 3. أنيميشن سلس عند التحديد/الضغط
 * 4. حدود تحديد احترافية مع corner handles
 * 5. Hardware Layer للأداء
 */
public abstract class OverlayWidget extends FrameLayout {

    protected WidgetConfig config;
    protected final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // Selection paints
    private final Paint selBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selCornerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // Touch tracking
    private float lastRawX, lastRawY;
    private float rotationAngle = 0f;

    // Gesture detectors
    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;

    // Listener
    private OnWidgetInteractionListener interactionListener;

    // Layer state
    private boolean isLocked = false;
    private boolean isHidden = false;

    // Snap system
    private SnapGuideOverlay snapGuideOverlay;
    private float snapThresholdPx;
    private long lastVibrateTimeMs = 0L;

    // ─────────────────────────────────────────────────
    //  INTERFACE
    // ─────────────────────────────────────────────────

    public interface OnWidgetInteractionListener {
        void onWidgetMoved(OverlayWidget widget);
        void onWidgetScaled(OverlayWidget widget);
        void onWidgetRotated(OverlayWidget widget);
        void onWidgetDoubleTap(OverlayWidget widget);
        void onWidgetSelected(OverlayWidget widget);
    }

    // ─────────────────────────────────────────────────
    //  CONSTRUCTORS
    // ─────────────────────────────────────────────────

    public OverlayWidget(Context context) {
        super(context);
        scaleDetector = new ScaleGestureDetector(context, new ScaleListener());
        gestureDetector = new GestureDetector(context, new GestureListener());
        init(context);
    }

    public OverlayWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        scaleDetector = new ScaleGestureDetector(context, new ScaleListener());
        gestureDetector = new GestureDetector(context, new GestureListener());
        init(context);
    }

    private void init(Context context) {
        setClickable(true);
        setFocusable(true);
        setWillNotDraw(false);
        setLayerType(LAYER_TYPE_HARDWARE, null);

        float density = context.getResources().getDisplayMetrics().density;
        snapThresholdPx = 14f * density;

        // Selection border: dashed blue
        selBorderPaint.setStyle(Paint.Style.STROKE);
        selBorderPaint.setStrokeWidth(2f * density);
        selBorderPaint.setColor(0xFF2196F3);
        selBorderPaint.setPathEffect(new DashPathEffect(
                new float[]{9f * density, 5f * density}, 0f));

        // Corner handles: solid blue
        selCornerPaint.setStyle(Paint.Style.STROKE);
        selCornerPaint.setStrokeWidth(3.5f * density);
        selCornerPaint.setColor(0xFF2196F3);
        selCornerPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    // ─────────────────────────────────────────────────
    //  CONFIG
    // ─────────────────────────────────────────────────

    public void setConfig(WidgetConfig config) {
        this.config = config;
        if (isAttachedToWindow()) applyConfig();
        else post(this::applyConfig);
        invalidate();
    }

    public WidgetConfig getConfig() { return config; }

    protected void applyConfig() {
        if (config == null) return;
        int pw = getReferenceWidth(), ph = getReferenceHeight();
        if (pw <= 0 || ph <= 0) { post(this::applyConfig); return; }

        setX(config.x * pw);
        setY(config.y * ph);
        setScaleX(config.scale);
        setScaleY(config.scale);
        setRotation(config.rotation);
        setAlpha(config.opacity);

        paint.setColor(config.textColor);
        paint.setTextSize(config.textSize);
        backgroundPaint.setColor(config.backgroundColor);
        backgroundPaint.setAlpha(config.backgroundAlpha);
        setVisibility(config.isVisible ? VISIBLE : GONE);

        isLocked = config.isLocked;
    }

    // ─────────────────────────────────────────────────
    //  TOUCH / GESTURE
    // ─────────────────────────────────────────────────

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (isLocked) return false;

        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);

        switch (event.getActionMasked()) {

            case MotionEvent.ACTION_DOWN:
                lastRawX = event.getRawX();
                lastRawY = event.getRawY();
                if (interactionListener != null)
                    interactionListener.onWidgetSelected(this);
                // Press feedback
                animate().scaleX(getScaleX() * 1.03f)
                        .scaleY(getScaleY() * 1.03f)
                        .setDuration(80).start();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (scaleDetector.isInProgress()) break;
                if (event.getPointerCount() == 1) {
                    float dx = event.getRawX() - lastRawX;
                    float dy = event.getRawY() - lastRawY;
                    float[] snapped = applySnap(getX() + dx, getY() + dy);
                    setX(snapped[0]);
                    setY(snapped[1]);
                    lastRawX = event.getRawX();
                    lastRawY = event.getRawY();
                    updateConfigFromView();
                    if (interactionListener != null)
                        interactionListener.onWidgetMoved(this);
                } else if (event.getPointerCount() == 2) {
                    handleTwoFingerRotation(event);
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                // Spring back to normal scale
                float tgtScaleX = config != null ? config.scale : getScaleX();
                float tgtScaleY = config != null ? config.scale : getScaleY();
                animate().scaleX(tgtScaleX).scaleY(tgtScaleY)
                        .setDuration(220)
                        .setInterpolator(new OvershootInterpolator(2.2f))
                        .start();
                // Hide snap guides
                if (snapGuideOverlay != null) snapGuideOverlay.hideImmediate();
                updateConfigFromView();
                return true;
        }
        return super.onTouchEvent(event);
    }

    // ─────────────────────────────────────────────────
    //  SNAP SYSTEM
    // ─────────────────────────────────────────────────

    /**
     * يطبق المحاذاة المغناطيسية ويُحدّث SnapGuideOverlay
     */
    private float[] applySnap(float x, float y) {
        ViewGroup parent = (ViewGroup) getParent();
        if (parent == null) return new float[]{x, y};

        float containerW = parent.getWidth();
        float containerH = parent.getHeight();
        float halfW = getWidth() * getScaleX() / 2f;
        float halfH = getHeight() * getScaleY() / 2f;
        float right = x + getWidth() * getScaleX();
        float bottom = y + getHeight() * getScaleY();
        float centerX = x + halfW;
        float centerY = y + halfH;

        boolean snapH = false, snapV = false;
        float gX = 0f, gY = 0f;
        float snapX = x, snapY = y;

        // ── Vertical snap (horizontal guide) ──
        float midH = containerH / 2f;
        if (Math.abs(centerY - midH) < snapThresholdPx) {
            snapY = midH - halfH; snapH = true; gY = midH;
            vibrate();
        } else if (Math.abs(y) < snapThresholdPx) {
            snapY = 0f; snapH = true; gY = 0f; vibrate();
        } else if (Math.abs(bottom - containerH) < snapThresholdPx) {
            snapY = containerH - getHeight() * getScaleY(); snapH = true; gY = containerH; vibrate();
        }

        // ── Horizontal snap (vertical guide) ──
        float midW = containerW / 2f;
        if (Math.abs(centerX - midW) < snapThresholdPx) {
            snapX = midW - halfW; snapV = true; gX = midW; vibrate();
        } else if (Math.abs(x) < snapThresholdPx) {
            snapX = 0f; snapV = true; gX = 0f; vibrate();
        } else if (Math.abs(right - containerW) < snapThresholdPx) {
            snapX = containerW - getWidth() * getScaleX(); snapV = true; gX = containerW; vibrate();
        }

        // Notify overlay
        if (snapGuideOverlay != null) {
            if (snapH || snapV) {
                snapGuideOverlay.showGuides(snapH, gY, snapV, gX);
            } else {
                snapGuideOverlay.hideImmediate();
            }
        }

        return new float[]{snapX, snapY};
    }

    private void vibrate() {
        long now = System.currentTimeMillis();
        if (now - lastVibrateTimeMs < 300L) return;
        lastVibrateTimeMs = now;
        try {
            Vibrator v = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(18);
            }
        } catch (Exception ignored) {}
    }

    // ─────────────────────────────────────────────────
    //  ROTATION (Two fingers)
    // ─────────────────────────────────────────────────

    private void handleTwoFingerRotation(MotionEvent event) {
        if (event.getPointerCount() < 2 || config == null) return;
        float angle = (float) Math.toDegrees(
                Math.atan2(event.getY(1) - event.getY(0),
                        event.getX(1) - event.getX(0)));
        if (rotationAngle != 0f) {
            float delta = angle - rotationAngle;
            setRotation(getRotation() + delta);
            updateConfigFromView();
            if (interactionListener != null)
                interactionListener.onWidgetRotated(this);
        }
        rotationAngle = angle;
    }

    // ─────────────────────────────────────────────────
    //  SCALE GESTURE
    // ─────────────────────────────────────────────────

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            if (config == null) return false;
            float newScale = Math.max(0.4f, Math.min(config.scale * detector.getScaleFactor(), 5f));
            setScaleX(newScale);
            setScaleY(newScale);
            config.scale = newScale;
            updateConfigFromView();
            if (interactionListener != null)
                interactionListener.onWidgetScaled(OverlayWidget.this);
            return true;
        }
    }

    private class GestureListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDoubleTap(MotionEvent e) {
            if (interactionListener != null)
                interactionListener.onWidgetDoubleTap(OverlayWidget.this);
            return true;
        }
    }

    // ─────────────────────────────────────────────────
    //  CONFIG SYNC
    // ─────────────────────────────────────────────────

    protected void updateConfigFromView() {
        if (config == null) return;
        int pw = getReferenceWidth(), ph = getReferenceHeight();
        if (pw <= 0 || ph <= 0) return;
        config.x = clamp01(getX() / pw);
        config.y = clamp01(getY() / ph);
        config.width = clampPositive((getWidth() * getScaleX()) / pw, config.width);
        config.height = clampPositive((getHeight() * getScaleY()) / ph, config.height);
        config.scale = getScaleX();
        config.rotation = getRotation();
        config.positionPreset = "custom";
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        updateConfigFromView();
    }

    // ─────────────────────────────────────────────────
    //  DRAW
    // ─────────────────────────────────────────────────

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // Background
        if (config != null && config.backgroundAlpha > 0) {
            canvas.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()),
                    14f, 14f, backgroundPaint);
        }
        // Selection indicator
        if (isSelected()) drawSelectionBorder(canvas);
    }

    private void drawSelectionBorder(Canvas canvas) {
        float p = 5f;
        float cl = 22f; // corner length
        float l = p, t = p, r = getWidth() - p, b = getHeight() - p;

        canvas.drawRoundRect(new RectF(l, t, r, b), 11f, 11f, selBorderPaint);

        // Corners
        canvas.drawLine(l, t, l + cl, t, selCornerPaint);
        canvas.drawLine(l, t, l, t + cl, selCornerPaint);
        canvas.drawLine(r - cl, t, r, t, selCornerPaint);
        canvas.drawLine(r, t, r, t + cl, selCornerPaint);
        canvas.drawLine(l, b - cl, l, b, selCornerPaint);
        canvas.drawLine(l, b, l + cl, b, selCornerPaint);
        canvas.drawLine(r - cl, b, r, b, selCornerPaint);
        canvas.drawLine(r, b - cl, r, b, selCornerPaint);
    }

    @Override
    public void setSelected(boolean selected) {
        super.setSelected(selected);
        if (selected) {
            backgroundPaint.setAlpha(
                    Math.min(255, Math.max(config != null ? config.backgroundAlpha : 120, 180)));
        } else if (config != null) {
            backgroundPaint.setAlpha(config.backgroundAlpha);
        }
        invalidate();
    }

    // ─────────────────────────────────────────────────
    //  LAYER SYSTEM
    // ─────────────────────────────────────────────────

    public void setLayerLocked(boolean locked) {
        this.isLocked = locked;
        if (config != null) config.isLocked = locked;
        float opacity = config != null ? config.opacity : 1f;
        animate().alpha(locked ? opacity * 0.55f : opacity).setDuration(220).start();
    }

    public boolean isLayerLocked() { return isLocked; }

    public void setLayerHidden(boolean hidden) {
        this.isHidden = hidden;
        if (config != null) config.isVisible = !hidden;
        if (hidden) {
            animate().alpha(0f).setDuration(220)
                    .withEndAction(() -> setVisibility(GONE)).start();
        } else {
            setVisibility(VISIBLE);
            animate().alpha(config != null ? config.opacity : 1f).setDuration(220).start();
        }
    }

    public boolean isLayerHidden() { return isHidden; }

    public void setLayerOpacity(float opacity) {
        if (config != null) config.opacity = opacity;
        animate().alpha(opacity).setDuration(180).start();
    }

    public float getLayerOpacity() {
        return config != null ? config.opacity : getAlpha();
    }

    public void bringLayerToFront() {
        bringToFront();
        if (config != null) config.zIndex = Integer.MAX_VALUE;
    }

    public void sendLayerToBack() {
        ViewGroup parent = (ViewGroup) getParent();
        if (parent != null) { parent.removeView(this); parent.addView(this, 0); }
        if (config != null) config.zIndex = 0;
    }

    // ─────────────────────────────────────────────────
    //  SNAP PROVIDER
    // ─────────────────────────────────────────────────

    public void setSnapGuideOverlay(SnapGuideOverlay overlay) {
        this.snapGuideOverlay = overlay;
    }

    // ─────────────────────────────────────────────────
    //  LISTENERS
    // ─────────────────────────────────────────────────

    public void setOnWidgetInteractionListener(OnWidgetInteractionListener listener) {
        this.interactionListener = listener;
    }

    // ─────────────────────────────────────────────────
    //  HELPERS
    // ─────────────────────────────────────────────────

    protected int getReferenceWidth() {
        ViewGroup p = (ViewGroup) getParent();
        return (p != null && p.getWidth() > 0) ? p.getWidth()
                : getResources().getDisplayMetrics().widthPixels;
    }

    protected int getReferenceHeight() {
        ViewGroup p = (ViewGroup) getParent();
        return (p != null && p.getHeight() > 0) ? p.getHeight()
                : getResources().getDisplayMetrics().heightPixels;
    }

    protected float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }

    protected float clampPositive(float v, float fallback) {
        return v > 0f ? v : (fallback > 0f ? fallback : 0.1f);
    }

    // ─────────────────────────────────────────────────
    //  ABSTRACT
    // ─────────────────────────────────────────────────

    public abstract String getWidgetType();
    public abstract void updateContent();
}
