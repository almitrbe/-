package com.ex.ex.managers;

import android.content.SharedPreferences;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.camera.core.Camera;
import androidx.camera.core.ZoomState;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import java.util.Locale;

/**
 * مدير زوم احترافي يعتمد على CameraControl.setZoomRatio مع حفظ القيمة في SharedPreferences.
 */
public class CameraZoomManager {

    public static final String KEY_ZOOM_RATIO = "camera_zoom_ratio";
    private static final int SEEK_MAX = 1000;
    private static final float MIN_ZOOM = 1.0f;
    private static final float USER_MAX_ZOOM = 10.0f;

    private final SeekBar zoomSeekBar;
    private final TextView zoomRatioText;
    private final SharedPreferences prefs;

    private Camera camera;
    private LiveData<ZoomState> zoomStateLiveData;
    private Observer<ZoomState> zoomStateObserver;
    private boolean updatingFromCamera = false;
    private float maxAllowedZoom = USER_MAX_ZOOM;

    public CameraZoomManager(SeekBar zoomSeekBar, TextView zoomRatioText, SharedPreferences prefs) {
        this.zoomSeekBar = zoomSeekBar;
        this.zoomRatioText = zoomRatioText;
        this.prefs = prefs;
        this.zoomSeekBar.setMax(SEEK_MAX);
        setupSeekBar();
        updateRatioLabel(getPersistedZoomRatio());
    }

    private void setupSeekBar() {
        zoomSeekBar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        float ratio = progressToRatio(progress);
                        updateRatioLabel(ratio);
                        if (fromUser && !updatingFromCamera && camera != null) {
                            setZoomRatio(ratio);
                        }
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {}
                });
    }

    public void attach(@NonNull LifecycleOwner owner, @NonNull Camera camera) {
        detach(owner);
        this.camera = camera;
        zoomStateLiveData = camera.getCameraInfo().getZoomState();
        zoomStateObserver =
                zoomState -> {
                    if (zoomState == null) return;
                    maxAllowedZoom = Math.max(MIN_ZOOM, Math.min(USER_MAX_ZOOM, zoomState.getMaxZoomRatio()));
                    float current = clampZoomRatio(zoomState.getZoomRatio());
                    updatingFromCamera = true;
                    zoomSeekBar.setProgress(ratioToProgress(current));
                    updatingFromCamera = false;
                    updateRatioLabel(current);
                };
        zoomStateLiveData.observe(owner, zoomStateObserver);
        restorePersistedZoom();
    }

    public void detach(@NonNull LifecycleOwner owner) {
        if (zoomStateLiveData != null) {
            zoomStateLiveData.removeObservers(owner);
        }
        zoomStateLiveData = null;
        zoomStateObserver = null;
        camera = null;
    }

    public void restorePersistedZoom() {
        float persisted = getPersistedZoomRatio();
        updateRatioLabel(persisted);
        zoomSeekBar.setProgress(ratioToProgress(persisted));
        if (camera != null) {
            setZoomRatio(persisted);
        }
    }

    public void nudgeWithScaleFactor(float scaleFactor) {
        if (camera == null) return;
        float current = getPersistedZoomRatio();
        setZoomRatio(current * scaleFactor);
    }

    public float getPersistedZoomRatio() {
        return clampZoomRatio(prefs.getFloat(KEY_ZOOM_RATIO, MIN_ZOOM));
    }

    public void reset() {
        setZoomRatio(MIN_ZOOM);
    }

    private void setZoomRatio(float ratio) {
        if (camera == null) return;
        float safeRatio = clampZoomRatio(ratio);
        camera.getCameraControl().setZoomRatio(safeRatio);
        prefs.edit().putFloat(KEY_ZOOM_RATIO, safeRatio).apply();
        updateRatioLabel(safeRatio);
    }

    private float clampZoomRatio(float ratio) {
        return Math.max(MIN_ZOOM, Math.min(ratio, maxAllowedZoom));
    }

    private int ratioToProgress(float ratio) {
        if (maxAllowedZoom <= MIN_ZOOM) return 0;
        float normalized = (clampZoomRatio(ratio) - MIN_ZOOM) / (maxAllowedZoom - MIN_ZOOM);
        return Math.max(0, Math.min(SEEK_MAX, Math.round(normalized * SEEK_MAX)));
    }

    private float progressToRatio(int progress) {
        if (maxAllowedZoom <= MIN_ZOOM) return MIN_ZOOM;
        float normalized = progress / (float) SEEK_MAX;
        return MIN_ZOOM + ((maxAllowedZoom - MIN_ZOOM) * normalized);
    }

    private void updateRatioLabel(float ratio) {
        zoomRatioText.setText(String.format(Locale.US, "%.1fx", clampZoomRatio(ratio)));
    }
}
