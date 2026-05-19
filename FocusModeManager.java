package com.ex.ex.managers;

import android.content.Context;
import android.hardware.camera2.CaptureRequest;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.camera.camera2.interop.Camera2CameraControl;
import androidx.camera.camera2.interop.CaptureRequestOptions;
import androidx.camera.core.Camera;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.MeteringPoint;
import androidx.camera.view.PreviewView;

import com.ex.ex.widgets.FocusRingView;

import java.util.concurrent.TimeUnit;

/**
 * مدير التركيز الاحترافي.
 * يدعم: Auto Focus | Manual Focus | Focus Lock | Tap-to-Focus
 * يستخدم Camera2Interop للتحكم الدقيق في التركيز.
 */
@androidx.camera.camera2.interop.ExperimentalCamera2Interop
public class FocusModeManager {

    private static final String TAG = "FocusModeManager";

    public static final int MODE_AUTO   = 0;
    public static final int MODE_MANUAL = 1;

    private Camera camera;
    private final PreviewView previewView;
    private final FocusRingView focusRingView;
    private final SeekBar focusSlider;

    private int currentMode = MODE_AUTO;
    private boolean focusLocked = false;
    private float manualDistanceNormalized = 0f; // 0 = near, 1 = infinity

    private OnFocusModeChangeListener listener;

    public interface OnFocusModeChangeListener {
        void onModeChanged(int mode);
        void onFocusLockChanged(boolean locked);
    }

    public FocusModeManager(@NonNull PreviewView previewView,
                             @NonNull FocusRingView focusRingView,
                             SeekBar focusSlider) {
        this.previewView   = previewView;
        this.focusRingView = focusRingView;
        this.focusSlider   = focusSlider;
        setupSlider();
    }

    public void attachCamera(@NonNull Camera camera) {
        this.camera = camera;
        this.focusLocked = false;
        applyCurrentMode();
    }

    public void release() {
        camera = null;
    }

    // ─────────────────────────────────────────────────
    //  SLIDER
    // ─────────────────────────────────────────────────

    private void setupSlider() {
        if (focusSlider == null) return;
        focusSlider.setMax(100);
        focusSlider.setProgress(0);
        focusSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser && currentMode == MODE_MANUAL) {
                    manualDistanceNormalized = progress / 100f;
                    applyManualFocusDistance(manualDistanceNormalized);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
    }

    // ─────────────────────────────────────────────────
    //  TOUCH → TAP-TO-FOCUS
    // ─────────────────────────────────────────────────

    /**
     * يعالج لمسة الشاشة - Tap to Focus في الوضع Auto
     * @return true إذا تم التعامل مع الحدث
     */
    public boolean handleTouch(MotionEvent event) {
        if (event.getPointerCount() > 1) return false;
        if (event.getActionMasked() != MotionEvent.ACTION_UP) return false;

        float x = event.getX();
        float y = event.getY();

        // Show focus ring regardless of mode
        if (!focusLocked) {
            focusRingView.showAt(x, y);
        }

        if (currentMode == MODE_AUTO && !focusLocked) {
            triggerAutoFocusAt(x, y);
            return true;
        }
        return currentMode == MODE_MANUAL;
    }

    private void triggerAutoFocusAt(float x, float y) {
        if (camera == null || previewView.getWidth() == 0) return;
        try {
            MeteringPoint point = previewView.getMeteringPointFactory().createPoint(x, y);
            FocusMeteringAction action = new FocusMeteringAction.Builder(point)
                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                    .build();
            camera.getCameraControl().startFocusAndMetering(action);
        } catch (Exception e) {
            Log.w(TAG, "Tap-to-focus failed", e);
        }
    }

    // ─────────────────────────────────────────────────
    //  MODE CONTROL
    // ─────────────────────────────────────────────────

    public void setMode(int mode) {
        this.currentMode = mode;
        this.focusLocked  = false;

        // Show/hide slider with animation
        if (focusSlider != null) {
            View container = (View) focusSlider.getParent();
            if (container != null) {
                if (mode == MODE_MANUAL) {
                    container.setVisibility(View.VISIBLE);
                    container.animate().alpha(1f).translationY(0f)
                            .setDuration(260).start();
                } else {
                    container.animate().alpha(0f).translationY(18f)
                            .setDuration(200)
                            .withEndAction(() -> container.setVisibility(View.GONE))
                            .start();
                }
            }
        }

        applyCurrentMode();
        if (listener != null) listener.onModeChanged(mode);
    }

    public int getMode() { return currentMode; }

    // ─────────────────────────────────────────────────
    //  FOCUS LOCK
    // ─────────────────────────────────────────────────

    public void toggleFocusLock() {
        if (currentMode != MODE_AUTO) return;
        focusLocked = !focusLocked;
        if (focusLocked) {
            lockCurrentFocus();
            focusRingView.setLocked(true);
        } else {
            unlockFocus();
            focusRingView.setLocked(false);
        }
        if (listener != null) listener.onFocusLockChanged(focusLocked);
    }

    public boolean isFocusLocked() { return focusLocked; }

    private void lockCurrentFocus() {
        if (camera == null) return;
        try {
            Camera2CameraControl c2 = Camera2CameraControl.from(camera.getCameraControl());
            c2.addCaptureRequestOptions(new CaptureRequestOptions.Builder()
                    .setCaptureRequestOption(
                            CaptureRequest.CONTROL_AF_TRIGGER,
                            CaptureRequest.CONTROL_AF_TRIGGER_CANCEL)
                    .build());
        } catch (Exception e) {
            Log.w(TAG, "Lock focus failed", e);
        }
    }

    private void unlockFocus() {
        if (camera == null) return;
        try { camera.getCameraControl().cancelFocusAndMetering(); }
        catch (Exception e) { Log.w(TAG, "Unlock focus failed", e); }
        applyAutoFocusMode();
    }

    // ─────────────────────────────────────────────────
    //  CAMERA2INTEROP APPLICATION
    // ─────────────────────────────────────────────────

    private void applyCurrentMode() {
        if (camera == null) return;
        if (currentMode == MODE_MANUAL) applyManualMode();
        else applyAutoFocusMode();
    }

    private void applyAutoFocusMode() {
        if (camera == null) return;
        try {
            Camera2CameraControl c2 = Camera2CameraControl.from(camera.getCameraControl());
            c2.addCaptureRequestOptions(new CaptureRequestOptions.Builder()
                    .setCaptureRequestOption(
                            CaptureRequest.CONTROL_AF_MODE,
                            CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                    .build());
        } catch (Exception e) {
            Log.w(TAG, "Apply auto AF failed", e);
        }
    }

    private void applyManualMode() {
        if (camera == null) return;
        try {
            camera.getCameraControl().cancelFocusAndMetering();
            Camera2CameraControl c2 = Camera2CameraControl.from(camera.getCameraControl());
            // Switch to manual AF
            c2.addCaptureRequestOptions(new CaptureRequestOptions.Builder()
                    .setCaptureRequestOption(
                            CaptureRequest.CONTROL_AF_MODE,
                            CaptureRequest.CONTROL_AF_MODE_OFF)
                    .build());
            // Apply initial distance
            applyManualFocusDistance(manualDistanceNormalized);
        } catch (Exception e) {
            Log.w(TAG, "Apply manual focus failed", e);
        }
    }

    private void applyManualFocusDistance(float normalized) {
        if (camera == null) return;
        try {
            // Map 0→infinity (far) to 1→minimum (near) diopters convention
            // Normalized 0=near, 1=far; LENS_FOCUS_DISTANCE 0=infinity, max=minimum focus distance
            // We invert: focusDistance = maxDist * (1 - normalized)
            float maxDiopter = 10f; // safe default max (1/f where f~100mm)
            float focusDiopter = maxDiopter * (1f - normalized);

            Camera2CameraControl c2 = Camera2CameraControl.from(camera.getCameraControl());
            c2.addCaptureRequestOptions(new CaptureRequestOptions.Builder()
                    .setCaptureRequestOption(
                            CaptureRequest.LENS_FOCUS_DISTANCE,
                            focusDiopter)
                    .build());
        } catch (Exception e) {
            Log.w(TAG, "Set manual focus distance failed: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────
    //  LISTENER
    // ─────────────────────────────────────────────────

    public void setOnFocusModeChangeListener(OnFocusModeChangeListener l) {
        this.listener = l;
    }
}
