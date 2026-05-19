package com.ex.ex;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.location.Location;
import android.media.MediaActionSound;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import android.util.Size;
import android.util.SizeF;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.camera2.interop.Camera2CameraInfo;
import androidx.camera.camera2.interop.Camera2Interop;
import android.hardware.camera2.CaptureRequest;
import androidx.camera.core.AspectRatio;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraInfo;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.ex.ex.databinding.ActivityMainBinding;
import com.ex.ex.managers.CameraZoomManager;
import com.ex.ex.managers.FocusModeManager;
import com.ex.ex.managers.OrientationManager;
import com.ex.ex.managers.WidgetManager;
import com.ex.ex.models.ImportedRouteData;
import com.ex.ex.models.NearestRoutePoint;
import com.ex.ex.models.WidgetConfig;
import com.ex.ex.utils.EnhancedImageComposer;
import com.ex.ex.utils.RouteMatcher;
import com.ex.ex.utils.RouteStorage;
import com.ex.ex.widgets.FocusRingView;
import com.ex.ex.widgets.GridOverlayView;
import com.ex.ex.widgets.LayersPanelView;
import com.ex.ex.widgets.OverlayWidget;
import com.ex.ex.widgets.SnapGuideOverlay;
import com.ex.ex.widgets.StationWidget;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.common.util.concurrent.ListenableFuture;

import org.osmdroid.config.Configuration;
import org.osmdroid.util.GeoPoint;

import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@androidx.camera.camera2.interop.ExperimentalCamera2Interop
public class MainActivity extends AppCompatActivity
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static final String TAG = "MainActivity";
    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final String PREFS_NAME = "overlay_text_prefs";

    private ActivityMainBinding binding;
    private SharedPreferences prefs;

    private ProcessCameraProvider cameraProvider;
    private ImageCapture imageCapture;
    private Camera camera;
    private ExecutorService cameraExecutor;
    private CameraZoomManager cameraZoomManager;
    private FocusModeManager focusModeManager;

    private WidgetManager widgetManager;
    private OverlayWidget textWidgetRef;
    private OverlayWidget stationWidgetRef;
    private OverlayWidget compassWidgetRef;

    private OrientationManager orientationManager;
    private FusedLocationProviderClient fusedLocationClient;
    private SensorManager sensorManager;
    private SensorEventListener orientationSensorListener;
    private LocationCallback locationCallback;

    private ImportedRouteData activeRouteData;
    private List<GeoPoint> currentRoute = new ArrayList<>();
    private NearestRoutePoint nearestRoutePoint;
    private GeoPoint currentLocation;
    private float currentHeading = 0f;

    private int currentCamera = CameraSelector.LENS_FACING_BACK;
    private int flashMode = ImageCapture.FLASH_MODE_OFF;
    // 0=FULL  1=16:9  2=1:1  3=4:3
    private int currentAspectRatio = 0;
    private boolean isHdrEnabled = false;
    private boolean shutterSoundEnabled = true;
    private boolean captureVibrationEnabled = true;
    private boolean enableStationing = true;
    private boolean ultraWideEnabled = false;
    private boolean hasUltraWideCamera = false;
    private String ultraWideCameraId;
    private Uri lastCapturedImageUri;

    private MediaActionSound cameraSound;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Handler timeHandler = new Handler(Looper.getMainLooper());
    private Runnable timeUpdater;

    // UI entrance animation done flag
    private boolean uiAnimated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE));
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        initializeComponents();
        loadActiveRoute();
        setupWidgets();
        setupUi();
        setupOrientation();
        setupSensors();
        detectUltraWideCamera();
        applyAllSettings();
        checkPermissions();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!uiAnimated) {
            uiAnimated = true;
            animateUiEntrance();
        }
    }

    /**
     * أنيميشن دخول احترافي لجميع عناصر الواجهة
     */
    private void animateUiEntrance() {
        // Top bar - slides from top
        binding.topBar.setTranslationY(-80f);
        binding.topBar.setAlpha(0f);
        binding.topBar.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(380)
                .setInterpolator(new DecelerateInterpolator(2f))
                .setStartDelay(120)
                .start();

        // Bottom controls - slides from bottom
        binding.bottomControlsContainer.setTranslationY(120f);
        binding.bottomControlsContainer.setAlpha(0f);
        binding.bottomControlsContainer.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(400)
                .setInterpolator(new DecelerateInterpolator(2f))
                .setStartDelay(180)
                .start();

        // Zoom panel - fade in
        binding.zoomPanel.setAlpha(0f);
        binding.zoomPanel.animate()
                .alpha(1f)
                .setDuration(350)
                .setInterpolator(new DecelerateInterpolator())
                .setStartDelay(280)
                .start();
    }

    private void initializeComponents() {
        cameraExecutor = Executors.newSingleThreadExecutor();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

        cameraSound = new MediaActionSound();
        try {
            cameraSound.load(MediaActionSound.SHUTTER_CLICK);
        } catch (Exception e) {
            Log.w(TAG, "Unable to preload shutter sound", e);
        }

        cameraZoomManager = new CameraZoomManager(binding.zoomSeekbar, binding.zoomRatioText, prefs);
        currentAspectRatio = prefs.getInt("aspect_ratio_mode", 0);
        isHdrEnabled = prefs.getBoolean("hdr_enabled", false);
    }

    private void loadActiveRoute() {
        activeRouteData = RouteStorage.loadActiveRoute(this);
        currentRoute = RouteMatcher.toGeoPoints(activeRouteData);
    }

    private void setupWidgets() {
        binding.widgetOverlayContainer.removeAllViews();
        widgetManager = new WidgetManager(this, binding.widgetOverlayContainer);

        // Connect snap guide overlay
        widgetManager.setSnapGuideOverlay(binding.snapGuideOverlay);

        widgetManager.setOnWidgetChangeListener(
                new WidgetManager.OnWidgetChangeListener() {
                    @Override
                    public void onWidgetAdded(OverlayWidget widget) {
                        if (widget == textWidgetRef) persistTextWidgetBounds();
                    }

                    @Override
                    public void onWidgetRemoved(OverlayWidget widget) {
                        if (binding.layersPanel.getCurrentWidgetId() != null &&
                                binding.layersPanel.getCurrentWidgetId()
                                        .equals(widget.getConfig() != null ? widget.getConfig().widgetId : null)) {
                            binding.layersPanel.hidePanel();
                        }
                    }

                    @Override
                    public void onWidgetUpdated(OverlayWidget widget) {
                        if (widget == textWidgetRef) persistTextWidgetBounds();
                    }

                    @Override
                    public void onWidgetSelected(OverlayWidget widget) {
                        if (widget != null && widget.getConfig() != null) {
                            binding.layersPanel.showForWidget(
                                    widget.getConfig().widgetId, widgetManager);
                        } else {
                            binding.layersPanel.hidePanel();
                        }
                    }
                });

        // Connect layers panel actions
        binding.layersPanel.setOnLayerActionListener(
                new LayersPanelView.OnLayerActionListener() {
                    @Override
                    public void onLayerLockToggled(String id, boolean locked) {}
                    @Override
                    public void onLayerVisibilityToggled(String id, boolean visible) {}
                    @Override
                    public void onLayerOpacityChanged(String id, float opacity) {}
                    @Override
                    public void onLayerDeleted(String id) {
                        binding.layersPanel.hidePanel();
                    }
                    @Override
                    public void onLayerDuplicated(String id) {
                        if (widgetManager != null) widgetManager.duplicateWidget(id);
                    }
                    @Override
                    public void onNewLayerRequested(String currentId) {
                        if (widgetManager != null) {
                            OverlayWidget w = widgetManager.addNewTextLayer();
                            if (w != null && w.getConfig() != null) {
                                uiHandler.postDelayed(() ->
                                        binding.layersPanel.showForWidget(
                                                w.getConfig().widgetId, widgetManager), 200L);
                            }
                        }
                    }
                    @Override
                    public void onPositionPresetSelected(String id, int preset) {
                        // handled inside WidgetManager.applyPositionPreset()
                    }
                });

        addDefaultWidgets();
    }

    private void addDefaultWidgets() {
        WidgetConfig textConfig = new WidgetConfig("text_main", "TEXT");
        textConfig.x = prefs.getFloat("text_position_x", 0.04f);
        textConfig.y = prefs.getFloat("text_position_y", 0.66f);
        textConfig.width = prefs.getFloat("text_width", 0.42f);
        textConfig.height = prefs.getFloat("text_height", 0.14f);
        textConfig.scale = prefs.getFloat("text_scale", 1.0f);
        textConfig.positionPreset = prefs.getString("text_position", "custom");
        textConfig.zIndex = 10;
        textWidgetRef = widgetManager.addWidget(textConfig);

        WidgetConfig stationConfig = new WidgetConfig("station", "STATION");
        stationConfig.x = 0.04f;
        stationConfig.y = 0.84f;
        stationConfig.width = 0.28f;
        stationConfig.height = 0.08f;
        stationConfig.zIndex = 11;
        stationWidgetRef = widgetManager.addWidget(stationConfig);

        WidgetConfig compassConfig = new WidgetConfig("compass", "COMPASS");
        compassConfig.x = 0.78f;
        compassConfig.y = 0.05f;
        compassConfig.width = 0.16f;
        compassConfig.height = 0.16f;
        compassConfig.zIndex = 12;
        compassWidgetRef = widgetManager.addWidget(compassConfig);
    }

    private void setupUi() {
        binding.viewFinder.setScaleType(androidx.camera.view.PreviewView.ScaleType.FILL_CENTER);

        // Shutter button with spring animation
        binding.btnShutter.setOnClickListener(view -> {
            view.setEnabled(false);
            animateShutterPress(view);
            uiHandler.postDelayed(() -> view.setEnabled(true), 1200L);
            takePhoto();
        });

        // Settings with fade animation
        binding.settingsBtn.setOnClickListener(v -> {
            animateButtonTap(v);
            uiHandler.postDelayed(() ->
                    startActivity(new Intent(MainActivity.this, SettingsDashboardActivity.class)), 120);
        });

        // Switch camera with rotation animation
        binding.switchCameraBtn.setOnClickListener(v -> {
            animateSwitchCamera(v);
            uiHandler.postDelayed(this::switchCamera, 150);
        });

        // Flash
        binding.flashBtn.setOnClickListener(v -> {
            animateButtonTap(v);
            toggleFlash();
        });

        // Gallery
        binding.galleryBtn.setOnClickListener(v -> {
            animateButtonTap(v);
            openGallery();
        });

        // Grid
        binding.gridBtn.setOnClickListener(v -> toggleGrid());

        // Ultra wide
        binding.ultraWideBtn.setOnClickListener(v -> toggleUltraWide());

        // Timer button (aesthetic only)
        if (binding.getRoot().findViewById(R.id.timer_btn) != null) {
            binding.getRoot().findViewById(R.id.timer_btn).setOnClickListener(v ->
                    animateButtonTap(v));
        }

        // Aspect Ratio button — init label from saved prefs
        String[] arLabels = {"FULL", "16:9", "1:1", "3:4"};
        binding.aspectRatioBtn.setText(arLabels[Math.max(0, Math.min(currentAspectRatio, arLabels.length - 1))]);
        binding.aspectRatioBtn.setAlpha(currentAspectRatio != 0 ? 1f : 0.55f);
        binding.aspectRatioBtn.setOnClickListener(v -> {
            animateButtonTap(v);
            cycleAspectRatio();
        });

        // HDR button
        binding.hdrBtn.setAlpha(isHdrEnabled ? 1f : 0.45f);
        binding.hdrBtn.setOnClickListener(v -> {
            animateButtonTap(v);
            toggleHdr();
        });

        // GPS refresh button
        binding.gpsRefreshBtn.setOnClickListener(v -> {
            animateButtonTap(v);
            refreshGpsLocation();
        });

        // Tap on empty camera area → deselect widget + hide layers panel
        binding.widgetOverlayContainer.setOnClickListener(v -> {
            if (widgetManager != null) widgetManager.deselectAll();
            if (binding.layersPanel.isPanelShowing()) binding.layersPanel.hidePanel();
        });

        // Focus Mode Button
        binding.focusModeBtn.setOnClickListener(v -> toggleFocusMode());

        // Focus Lock Button
        binding.focusLockBtn.setOnClickListener(v -> toggleFocusLock());

        // Setup focus manager
        focusModeManager = new FocusModeManager(
                binding.viewFinder,
                binding.focusRingView,
                binding.focusSlider);

        focusModeManager.setOnFocusModeChangeListener(new FocusModeManager.OnFocusModeChangeListener() {
            @Override
            public void onModeChanged(int mode) {
                updateFocusModeUi(mode);
            }

            @Override
            public void onFocusLockChanged(boolean locked) {
                updateFocusLockUi(locked);
            }
        });

        // Pinch-to-zoom + tap-to-focus
        final android.view.ScaleGestureDetector zoomGestureDetector =
                new android.view.ScaleGestureDetector(
                        this,
                        new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                            @Override
                            public boolean onScale(android.view.ScaleGestureDetector detector) {
                                cameraZoomManager.nudgeWithScaleFactor(detector.getScaleFactor());
                                return true;
                            }
                        });

        binding.viewFinder.setOnTouchListener((v, event) -> {
            boolean consumed = false;
            if (event.getPointerCount() == 1 && event.getActionMasked() == MotionEvent.ACTION_UP) {
                if (focusModeManager != null) {
                    consumed = focusModeManager.handleTouch(event);
                }
            }
            zoomGestureDetector.onTouchEvent(event);
            return consumed || event.getPointerCount() > 1 ||
                    event.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN;
        });

        updateFlashIcon();
        updateUltraWideUi();
        applyGridSettings();
    }

    // ─────────────────────────────────────────────────
    //  FOCUS SYSTEM
    // ─────────────────────────────────────────────────

    private void toggleFocusMode() {
        if (focusModeManager == null) return;
        int newMode = focusModeManager.getMode() == FocusModeManager.MODE_AUTO
                ? FocusModeManager.MODE_MANUAL
                : FocusModeManager.MODE_AUTO;
        focusModeManager.setMode(newMode);
        animateButtonTap(binding.focusModeBtn);
    }

    private void toggleFocusLock() {
        if (focusModeManager == null) return;
        focusModeManager.toggleFocusLock();
        animateButtonTap(binding.focusLockBtn);

        if (focusModeManager.isFocusLocked()) {
            float cx = binding.viewFinder.getWidth() / 2f;
            float cy = binding.viewFinder.getHeight() / 2f;
            binding.focusRingView.setLocked(true);
        } else {
            binding.focusRingView.setLocked(false);
        }
    }

    private void updateFocusModeUi(int mode) {
        boolean isManual = mode == FocusModeManager.MODE_MANUAL;
        binding.focusModeBtn.setText(isManual ? "MF" : "AF");
        binding.focusModeBtn.setSelected(isManual);

        // Show/hide focus lock button
        int lockVisibility = isManual ? View.GONE : View.VISIBLE;
        animateViewVisibility(binding.focusLockBtn, !isManual);

        // Show/hide focus slider
        animateFocusSlider(isManual);

        // Update zoom text color as hint
        if (isManual) {
            binding.zoomRatioText.setTextColor(Color.parseColor("#FFFFCC00"));
        } else {
            binding.zoomRatioText.setTextColor(Color.WHITE);
        }
    }

    private void updateFocusLockUi(boolean locked) {
        binding.focusLockBtn.setSelected(locked);
        binding.focusLockBtn.setText(locked ? "AFL ●" : "AFL");
        if (locked) {
            binding.focusLockBtn.setTextColor(Color.parseColor("#FFFFCC00"));
        } else {
            binding.focusLockBtn.setTextColor(Color.WHITE);
        }
    }

    private void animateFocusSlider(boolean show) {
        if (show) {
            binding.focusSliderContainer.setVisibility(View.VISIBLE);
            binding.focusSliderContainer.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(280)
                    .setInterpolator(new DecelerateInterpolator(2f))
                    .start();
        } else {
            binding.focusSliderContainer.animate()
                    .alpha(0f)
                    .translationY(20f)
                    .setDuration(220)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> binding.focusSliderContainer.setVisibility(View.GONE))
                    .start();
        }
    }

    private void animateViewVisibility(View view, boolean show) {
        if (show) {
            view.setVisibility(View.VISIBLE);
            view.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220)
                    .setInterpolator(new OvershootInterpolator(1.2f)).start();
        } else {
            view.animate().alpha(0f).scaleX(0.8f).scaleY(0.8f).setDuration(180)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> view.setVisibility(View.GONE)).start();
        }
    }

    // ─────────────────────────────────────────────────
    //  ANIMATIONS
    // ─────────────────────────────────────────────────

    /**
     * أنيميشن زر التصوير - Spring effect احترافي
     */
    private void animateShutterPress(View view) {
        AnimatorSet set = new AnimatorSet();
        ObjectAnimator scaleDownX = ObjectAnimator.ofFloat(view, "scaleX", 1f, 0.88f);
        ObjectAnimator scaleDownY = ObjectAnimator.ofFloat(view, "scaleY", 1f, 0.88f);
        ObjectAnimator scaleUpX = ObjectAnimator.ofFloat(view, "scaleX", 0.88f, 1f);
        ObjectAnimator scaleUpY = ObjectAnimator.ofFloat(view, "scaleY", 0.88f, 1f);

        scaleDownX.setDuration(80);
        scaleDownY.setDuration(80);
        scaleUpX.setDuration(300);
        scaleUpY.setDuration(300);
        scaleUpX.setInterpolator(new OvershootInterpolator(2.5f));
        scaleUpY.setInterpolator(new OvershootInterpolator(2.5f));

        AnimatorSet downSet = new AnimatorSet();
        downSet.playTogether(scaleDownX, scaleDownY);
        AnimatorSet upSet = new AnimatorSet();
        upSet.playTogether(scaleUpX, scaleUpY);

        set.playSequentially(downSet, upSet);
        set.start();
    }

    /**
     * أنيميشن ضغط عام - Tap feedback
     */
    private void animateButtonTap(View view) {
        view.animate()
                .scaleX(0.85f)
                .scaleY(0.85f)
                .setDuration(80)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(250)
                        .setInterpolator(new OvershootInterpolator(2f))
                        .start())
                .start();
    }

    /**
     * أنيميشن تبديل الكاميرا - Rotation
     */
    private void animateSwitchCamera(View view) {
        view.animate()
                .rotation(view.getRotation() + 180f)
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(300)
                .setInterpolator(new DecelerateInterpolator(2f))
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(200)
                        .setInterpolator(new OvershootInterpolator(1.5f))
                        .start())
                .start();
    }

    // ─────────────────────────────────────────────────
    //  ORIENTATION
    // ─────────────────────────────────────────────────

    private void setupOrientation() {
        orientationManager = new OrientationManager(this);
        orientationManager.setOnOrientationChangeListener(this::rotateUiElements);
    }

    private void rotateUiElements(int orientation) {
        float rotation = -orientation;
        // Top bar buttons smooth rotation
        animateRotation(binding.settingsBtn, rotation);
        animateRotation(binding.flashBtn, rotation);
        animateRotation(binding.gridBtn, rotation);
        animateRotation(binding.ultraWideBtn, rotation);
        animateRotation(binding.zoomRatioText, rotation);
        animateRotation(binding.focusModeBtn, rotation);

        // Bottom bar buttons
        animateRotation(binding.galleryBtn, rotation);

        if (widgetManager != null) {
            for (OverlayWidget widget : widgetManager.getAllWidgets()) {
                animateRotation(widget, rotation);
            }
        }
    }

    private void animateRotation(View view, float rotation) {
        if (view != null) {
            view.animate()
                    .rotation(rotation)
                    .setDuration(280L)
                    .setInterpolator(new DecelerateInterpolator(2f))
                    .start();
        }
    }

    // ─────────────────────────────────────────────────
    //  SENSORS
    // ─────────────────────────────────────────────────

    private void setupSensors() {
        orientationSensorListener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent event) {
                currentHeading = Math.round(event.values[0]);
                if (widgetManager != null) widgetManager.updateCompassHeading(currentHeading);
            }
            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {}
        };
    }

    private void registerOrientationSensor() {
        Sensor sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ORIENTATION);
        if (sensor != null) {
            sensorManager.registerListener(
                    orientationSensorListener, sensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    // ─────────────────────────────────────────────────
    //  LOCATION
    // ─────────────────────────────────────────────────

    private void setupLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;

        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L).build();
        if (locationCallback == null) {
            locationCallback = new LocationCallback() {
                @Override
                public void onLocationResult(@NonNull LocationResult result) {
                    Location location = result.getLastLocation();
                    if (location != null) handleLocationUpdate(location);
                }
            };
        }
        fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper());
    }

    private void stopLocationUpdates() {
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }

    private void handleLocationUpdate(Location location) {
        currentLocation = new GeoPoint(location.getLatitude(), location.getLongitude());
        if (activeRouteData != null && !currentRoute.isEmpty()) {
            nearestRoutePoint = RouteMatcher.findNearestPoint(currentLocation, activeRouteData);
            if (nearestRoutePoint != null && widgetManager != null) {
                widgetManager.updateStation(nearestRoutePoint.stationMeters);
            }
        }
        updateDynamicOverlayContent();
    }

    // ─────────────────────────────────────────────────
    //  PERMISSIONS
    // ─────────────────────────────────────────────────

    private void checkPermissions() {
        if (hasAllRequiredPermissions()) {
            onPermissionsReady();
            return;
        }
        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION},
                PERMISSION_REQUEST_CODE);
    }

    private boolean hasAllRequiredPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                        == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;
    }

    private void onPermissionsReady() {
        startCamera();
        setupLocationUpdates();
        updateThumbnail(lastCapturedImageUri);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE && hasAllRequiredPermissions()) {
            onPermissionsReady();
        } else {
            Toast.makeText(this, "يلزم منح صلاحيات الكاميرا والموقع", Toast.LENGTH_LONG).show();
        }
    }

    // ─────────────────────────────────────────────────
    //  CAMERA
    // ─────────────────────────────────────────────────

    private void startCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) return;

        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                cameraProvider = future.get();
                int rotation = binding.viewFinder.getDisplay() != null
                        ? binding.viewFinder.getDisplay().getRotation()
                        : Surface.ROTATION_0;

                Preview.Builder previewBuilder = new Preview.Builder()
                        .setTargetRotation(rotation);
                ImageCapture.Builder captureBuilder = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .setFlashMode(flashMode)
                        .setTargetRotation(rotation);

                // تطبيق نسبة الأبعاد (1:1 تُعامَل كـ 4:3 ثم تُقص لاحقاً)
                if (currentAspectRatio == 1) {
                    previewBuilder.setTargetAspectRatio(AspectRatio.RATIO_16_9);
                    captureBuilder.setTargetAspectRatio(AspectRatio.RATIO_16_9);
                } else if (currentAspectRatio == 2 || currentAspectRatio == 3) {
                    previewBuilder.setTargetAspectRatio(AspectRatio.RATIO_4_3);
                    captureBuilder.setTargetAspectRatio(AspectRatio.RATIO_4_3);
                }

                // HDR عبر Camera2 (SCENE_MODE_HDR) إذا كان مُفعَّلاً
                if (isHdrEnabled) {
                    try {
                        new Camera2Interop.Extender<>(captureBuilder)
                                .setCaptureRequestOption(
                                        CaptureRequest.CONTROL_SCENE_MODE,
                                        CaptureRequest.CONTROL_SCENE_MODE_HDR);
                    } catch (Exception ignored) { /* الجهاز لا يدعم HDR */ }
                }

                Preview preview = previewBuilder.build();
                imageCapture = captureBuilder.build();

                preview.setSurfaceProvider(binding.viewFinder.getSurfaceProvider());
                cameraProvider.unbindAll();
                camera = cameraProvider.bindToLifecycle(
                        this, buildCameraSelector(), preview, imageCapture);

                cameraZoomManager.attach(this, camera);

                // Attach focus manager to new camera
                if (focusModeManager != null) {
                    focusModeManager.attachCamera(camera);
                }

                updateFlashIcon();
                updateUltraWideUi();

            } catch (Exception e) {
                Log.e(TAG, "Failed to start camera", e);
                Toast.makeText(this, "تعذر تشغيل الكاميرا", Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private CameraSelector buildCameraSelector() {
        CameraSelector.Builder builder = new CameraSelector.Builder().requireLensFacing(currentCamera);
        if (currentCamera == CameraSelector.LENS_FACING_BACK && ultraWideEnabled && ultraWideCameraId != null) {
            final String requestedCameraId = ultraWideCameraId;
            builder.addCameraFilter(cameraInfos -> {
                List<CameraInfo> matches = new ArrayList<>();
                for (CameraInfo info : cameraInfos) {
                    try {
                        String candidateId = Camera2CameraInfo.from(info).getCameraId();
                        if (requestedCameraId.equals(candidateId)) matches.add(info);
                    } catch (Exception e) {
                        Log.w(TAG, "Unable to inspect camera info", e);
                    }
                }
                return matches.isEmpty() ? cameraInfos : matches;
            });
        }
        return builder.build();
    }

    private void detectUltraWideCamera() {
        hasUltraWideCamera = false;
        ultraWideCameraId = null;
        try {
            CameraManager cameraManager = (CameraManager) getSystemService(CAMERA_SERVICE);
            if (cameraManager == null) return;

            List<LensCandidate> backCandidates = new ArrayList<>();
            for (String cameraId : cameraManager.getCameraIdList()) {
                CameraCharacteristics characteristics = cameraManager.getCameraCharacteristics(cameraId);
                Integer facing = characteristics.get(CameraCharacteristics.LENS_FACING);
                if (facing == null || facing != CameraCharacteristics.LENS_FACING_BACK) continue;
                float[] focals = characteristics.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
                SizeF sensorSize = characteristics.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
                if (focals == null || focals.length == 0 || sensorSize == null) continue;
                float shortestFocal = focals[0];
                for (float focal : focals) shortestFocal = Math.min(shortestFocal, focal);
                float diagonal = (float) Math.hypot(sensorSize.getWidth(), sensorSize.getHeight());
                double fov = Math.toDegrees(2d * Math.atan(diagonal / (2d * shortestFocal)));
                backCandidates.add(new LensCandidate(cameraId, shortestFocal, fov));
            }

            if (backCandidates.size() < 2) return;
            backCandidates.sort((a, b) -> Float.compare(a.focalLengthMm, b.focalLengthMm));
            LensCandidate widest = backCandidates.get(0);
            LensCandidate next = backCandidates.get(1);
            hasUltraWideCamera = widest.focalLengthMm < (next.focalLengthMm * 0.80f)
                    || widest.fieldOfView > (next.fieldOfView + 10d);
            if (hasUltraWideCamera) ultraWideCameraId = widest.cameraId;
        } catch (Exception e) {
            Log.w(TAG, "Ultra-wide detection failed", e);
        }
    }

    // ─────────────────────────────────────────────────
    //  CAMERA CONTROLS
    // ─────────────────────────────────────────────────

    private void toggleUltraWide() {
        if (!hasUltraWideCamera) {
            Toast.makeText(this, "لا توجد عدسة واسعة في هذا الجهاز", Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentCamera == CameraSelector.LENS_FACING_FRONT) {
            Toast.makeText(this, "العدسة الواسعة متاحة مع الكاميرا الخلفية فقط", Toast.LENGTH_SHORT).show();
            return;
        }
        ultraWideEnabled = !ultraWideEnabled;
        prefs.edit().putBoolean("ultra_wide_enabled", ultraWideEnabled).apply();
        updateUltraWideUi();
        startCamera();
    }

    private void updateUltraWideUi() {
        binding.ultraWideBtn.setVisibility(hasUltraWideCamera ? View.VISIBLE : View.GONE);
        if (!hasUltraWideCamera) return;
        binding.ultraWideBtn.setSelected(ultraWideEnabled);
        binding.ultraWideBtn.setBackgroundResource(
                ultraWideEnabled ? R.drawable.bg_zoom_selected : R.drawable.bg_zoom_pill);
        if (ultraWideEnabled) {
            binding.ultraWideBtn.setTextColor(Color.BLACK);
        } else {
            binding.ultraWideBtn.setTextColor(Color.WHITE);
        }
        binding.ultraWideBtn.setAlpha(currentCamera == CameraSelector.LENS_FACING_BACK ? 1f : 0.5f);
        binding.ultraWideBtn.setText(ultraWideEnabled ? "0.6x" : "W");
    }

    private void switchCamera() {
        currentCamera = currentCamera == CameraSelector.LENS_FACING_BACK
                ? CameraSelector.LENS_FACING_FRONT
                : CameraSelector.LENS_FACING_BACK;
        if (currentCamera == CameraSelector.LENS_FACING_FRONT) {
            ultraWideEnabled = false;
        } else {
            ultraWideEnabled = hasUltraWideCamera && prefs.getBoolean("ultra_wide_enabled", false);
        }
        updateUltraWideUi();
        startCamera();
    }

    private void toggleFlash() {
        flashMode = (flashMode + 1) % 3;
        if (imageCapture != null) imageCapture.setFlashMode(flashMode);
        updateFlashIcon();
        // Subtle tap animation on flash icon
        animateButtonTap(binding.flashBtn);
    }

    private void updateFlashIcon() {
        int[] icons = {R.drawable.ic_flash_off, R.drawable.ic_flash_on, R.drawable.ic_flash_auto};
        binding.flashBtn.setImageResource(icons[Math.max(0, Math.min(flashMode, icons.length - 1))]);
        binding.flashBtn.setAlpha(flashMode == ImageCapture.FLASH_MODE_OFF ? 0.55f : 1f);
    }

    private void toggleGrid() {
        boolean enabled = !prefs.getBoolean("show_grid", false);
        prefs.edit().putBoolean("show_grid", enabled).apply();
        applyGridSettings();
        animateButtonTap(binding.gridBtn);
    }

    private void applyGridSettings() {
        boolean showGrid = prefs.getBoolean("show_grid", false);
        int gridType = prefs.getInt("grid_type", GridOverlayView.GRID_RULE_OF_THIRDS);
        binding.gridOverlayView.setGridMode(gridType);
        binding.gridOverlayView.setGridEnabled(showGrid);

        // Animate grid overlay visibility
        if (showGrid) {
            binding.gridOverlayView.setVisibility(View.VISIBLE);
            binding.gridOverlayView.animate().alpha(1f).setDuration(200).start();
        } else {
            binding.gridOverlayView.animate().alpha(0f).setDuration(200)
                    .withEndAction(() -> binding.gridOverlayView.setVisibility(View.GONE)).start();
        }

        binding.gridBtn.setAlpha(showGrid ? 1f : 0.55f);
    }

    // ─────────────────────────────────────────────────
    //  PHOTO CAPTURE
    // ─────────────────────────────────────────────────

    private void takePhoto() {
        if (imageCapture == null) return;
        if (shutterSoundEnabled && cameraSound != null) {
            try { cameraSound.play(MediaActionSound.SHUTTER_CLICK); }
            catch (Exception e) { Log.w(TAG, "Unable to play shutter sound", e); }
        }

        if (widgetManager != null) widgetManager.deselectAll();
        // تحديث محتوى كل الـ Widgets على Main Thread قبل الالتقاط
        if (widgetManager != null) widgetManager.updateAllWidgets();
        if (widgetManager != null) widgetManager.syncAllWidgetConfigs();

        // Flash animation on capture
        animateCaptureFlash();

        String fileName = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.US).format(new Date());
        ContentValues contentValues = new ContentValues();
        contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
        contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
            contentValues.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/CameraEx");
        }

        ImageCapture.OutputFileOptions outputFileOptions = new ImageCapture.OutputFileOptions.Builder(
                getContentResolver(), MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues).build();

        imageCapture.takePicture(outputFileOptions, ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults results) {
                        lastCapturedImageUri = results.getSavedUri();
                        if (lastCapturedImageUri == null) {
                            Toast.makeText(MainActivity.this, "تعذر الوصول إلى الصورة", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        binding.widgetOverlayContainer.post(() ->
                                EnhancedImageComposer.composeImage(
                                        MainActivity.this,
                                        lastCapturedImageUri,
                                        widgetManager,
                                        resolveTargetMaxSize(),
                                        currentCamera == CameraSelector.LENS_FACING_FRONT,
                                        currentAspectRatio,
                                        new EnhancedImageComposer.OnComposeListener() {
                                            @Override
                                            public void onSuccess() {
                                                runOnUiThread(() -> {
                                                    if (captureVibrationEnabled) vibrateDevice();
                                                    updateThumbnail(lastCapturedImageUri);
                                                    animateThumbnailCapture();
                                                    Toast.makeText(MainActivity.this,
                                                            "تم حفظ الصورة مع التراكبات بنجاح",
                                                            Toast.LENGTH_SHORT).show();
                                                });
                                            }
                                            @Override
                                            public void onError(String message) {
                                                runOnUiThread(() ->
                                                        Toast.makeText(MainActivity.this,
                                                                "خطأ أثناء الدمج: " + message,
                                                                Toast.LENGTH_LONG).show());
                                            }
                                        }));
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        Toast.makeText(MainActivity.this, "فشل التصوير", Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Capture failed", exception);
                    }
                });
    }

    /**
     * وميض بسيط لمحاكاة Flash عند الالتقاط
     */
    private void animateCaptureFlash() {
        View flashView = new View(this);
        flashView.setBackgroundColor(Color.WHITE);
        flashView.setAlpha(0f);
        binding.getRoot().addView(flashView,
                new android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT));
        flashView.animate()
                .alpha(0.55f)
                .setDuration(60)
                .withEndAction(() -> flashView.animate()
                        .alpha(0f)
                        .setDuration(220)
                        .withEndAction(() -> binding.getRoot().removeView(flashView))
                        .start())
                .start();
    }

    /**
     * أنيميشن Thumbnail بعد التقاط الصورة
     */
    private void animateThumbnailCapture() {
        binding.galleryBtn.animate()
                .scaleX(1.15f)
                .scaleY(1.15f)
                .setDuration(120)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> binding.galleryBtn.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(300)
                        .setInterpolator(new OvershootInterpolator(2f))
                        .start())
                .start();
    }

    private int resolveTargetMaxSize() {
        switch (prefs.getInt("image_quality_index", 0)) {
            case 1: return 3840;
            case 2: return 1920;
            case 3: return 1280;
            default: return 0;
        }
    }

    private void vibrateDevice() {
        android.os.Vibrator vibrator = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(android.os.VibrationEffect.createOneShot(
                    45L, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrator.vibrate(45L);
        }
    }

    private void openGallery() {
        Intent intent;
        if (lastCapturedImageUri != null) {
            intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(lastCapturedImageUri, "image/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            intent = new Intent(Intent.ACTION_VIEW);
            intent.setType("image/*");
        }
        try { startActivity(intent); }
        catch (Exception e) { Toast.makeText(this, "تعذر فتح المعرض", Toast.LENGTH_SHORT).show(); }
    }

    private void updateThumbnail(Uri imageUri) {
        if (imageUri == null) return;
        cameraExecutor.execute(() -> {
            Bitmap thumbnail = null;
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    thumbnail = getContentResolver().loadThumbnail(imageUri, new Size(160, 160), null);
                }
            } catch (Exception ignored) {}

            if (thumbnail == null) thumbnail = decodeThumbnailFallback(imageUri, 220);
            final Bitmap finalThumbnail = thumbnail;
            if (finalThumbnail != null) {
                runOnUiThread(() -> binding.galleryBtn.setImageBitmap(finalThumbnail));
            }
        });
    }

    private Bitmap decodeThumbnailFallback(Uri imageUri, int maxSize) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream input = getContentResolver().openInputStream(imageUri)) {
                if (input == null) return null;
                BitmapFactory.decodeStream(input, null, bounds);
            }
            BitmapFactory.Options decode = new BitmapFactory.Options();
            decode.inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, maxSize);
            decode.inPreferredConfig = Bitmap.Config.RGB_565;
            try (InputStream input = getContentResolver().openInputStream(imageUri)) {
                if (input == null) return null;
                return BitmapFactory.decodeStream(input, null, decode);
            }
        } catch (IOException e) {
            Log.w(TAG, "Thumbnail decode failed", e);
            return null;
        }
    }

    private int calculateSampleSize(int width, int height, int maxSize) {
        int sample = 1;
        int max = Math.max(width, height);
        while (max / sample > maxSize) sample *= 2;
        return Math.max(1, sample);
    }

    // ─────────────────────────────────────────────────
    //  SETTINGS
    // ─────────────────────────────────────────────────

    private void applyAllSettings() {
        shutterSoundEnabled = prefs.getBoolean("shutter_sound_enabled", true);
        captureVibrationEnabled = prefs.getBoolean("capture_vibration_enabled", true);
        enableStationing = prefs.getBoolean("enable_stationing", activeRouteData != null);
        ultraWideEnabled = hasUltraWideCamera && prefs.getBoolean("ultra_wide_enabled", false);
        applyGridSettings();
        updateUltraWideUi();

        if (textWidgetRef != null) {
            WidgetConfig config = textWidgetRef.getConfig();
            config.content = prefs.getString("text_content", "");
            config.showDate = prefs.getBoolean("show_date", true);
            config.showTime = prefs.getBoolean("show_time", true);
            config.showSeconds = prefs.getBoolean("show_seconds", true);
            config.dateFormat = prefs.getString("date_format", "yyyy/MM/dd");
            config.timeFormat = prefs.getString("time_format", "HH:mm:ss");
            config.positionPreset = prefs.getString("text_position", "custom");
            config.textColor = prefs.getInt("text_color", Color.WHITE);
            config.textSize = prefs.getInt("text_size", 18);
            config.backgroundColor = prefs.getInt("bg_color", Color.BLACK);
            config.backgroundAlpha = Math.round(prefs.getInt("bg_alpha", 50) * 2.55f);
            config.opacity = prefs.getFloat("widget_opacity", 1.0f);
            config.fontFamily = fontNameFromIndex(prefs.getInt("font_index", 0));
            config.textBold = prefs.getBoolean("text_bold", false);
            config.textItalic = prefs.getBoolean("text_italic", false);
            config.shadowEnabled = prefs.getBoolean("shadow_enabled", false);
            config.shadowRadius = prefs.getFloat("shadow_radius", 4f);
            config.shadowColor = 0x80000000;
            config.x = prefs.getFloat("text_position_x", config.x);
            config.y = prefs.getFloat("text_position_y", config.y);
            config.width = prefs.getFloat("text_width", config.width);
            config.height = prefs.getFloat("text_height", config.height);
            config.scale = prefs.getFloat("text_scale", config.scale);
            textWidgetRef.setConfig(config);
            textWidgetRef.post(this::restoreTextWidgetBounds);
        }

        if (stationWidgetRef != null) {
            WidgetConfig stationConfig = stationWidgetRef.getConfig();
            stationConfig.textColor = prefs.getInt("text_color", Color.WHITE);
            stationConfig.backgroundColor = prefs.getInt("bg_color", Color.BLACK);
            stationConfig.backgroundAlpha = Math.round(prefs.getInt("bg_alpha", 50) * 2.55f);
            stationConfig.opacity = prefs.getFloat("widget_opacity", 1.0f);
            stationConfig.textSize = Math.max(20, prefs.getInt("text_size", 18));
            stationWidgetRef.setConfig(stationConfig);
        }

        if (compassWidgetRef != null) {
            WidgetConfig compassConfig = compassWidgetRef.getConfig();
            compassConfig.textColor = prefs.getInt("text_color", Color.WHITE);
            compassConfig.opacity = prefs.getFloat("widget_opacity", 1.0f);
            compassWidgetRef.setConfig(compassConfig);
        }

        updateStationWidget();
        updateDynamicOverlayContent();
        // إجبار كل الـ Widgets على إعادة الرسم فوراً
        if (widgetManager != null) {
            widgetManager.updateAllWidgets();
            widgetManager.syncAllWidgetConfigs();
        }
    }

    private void restoreTextWidgetBounds() {
        if (textWidgetRef == null || binding.widgetOverlayContainer.getWidth() == 0) return;
        WidgetConfig config = textWidgetRef.getConfig();
        if (config == null) return;

        if (!"custom".equals(config.positionPreset)) {
            persistTextWidgetBounds();
            return;
        }

        float savedX = clamp01(prefs.getFloat("text_position_x", config.x));
        float savedY = clamp01(prefs.getFloat("text_position_y", config.y));
        float savedWidth = clampPositive(prefs.getFloat("text_width", config.width), config.width);
        float savedHeight = clampPositive(prefs.getFloat("text_height", config.height), config.height);
        float savedScale = prefs.getFloat("text_scale", config.scale > 0f ? config.scale : 1.0f);

        int containerWidth = Math.max(binding.widgetOverlayContainer.getWidth(), 1);
        int containerHeight = Math.max(binding.widgetOverlayContainer.getHeight(), 1);

        if (savedScale <= 0f) {
            int measuredWidth = Math.max(textWidgetRef.getWidth(), textWidgetRef.getMeasuredWidth());
            int measuredHeight = Math.max(textWidgetRef.getHeight(), textWidgetRef.getMeasuredHeight());
            if (measuredWidth > 0 && measuredHeight > 0) {
                float scaleX = (savedWidth * containerWidth) / measuredWidth;
                float scaleY = (savedHeight * containerHeight) / measuredHeight;
                savedScale = Math.min(scaleX, scaleY);
            } else {
                savedScale = 1f;
            }
        }

        savedScale = Math.max(0.5f, Math.min(savedScale, 5f));
        textWidgetRef.setScaleX(savedScale);
        textWidgetRef.setScaleY(savedScale);
        textWidgetRef.setX(savedX * containerWidth);
        textWidgetRef.setY(savedY * containerHeight);
        widgetManager.syncWidgetConfigWithView(textWidgetRef);
    }

    private void persistTextWidgetBounds() {
        if (textWidgetRef == null || widgetManager == null) return;
        widgetManager.syncWidgetConfigWithView(textWidgetRef);
        WidgetConfig config = textWidgetRef.getConfig();
        prefs.edit()
                .putFloat("text_position_x", clamp01(config.x))
                .putFloat("text_position_y", clamp01(config.y))
                .putFloat("text_width", clampPositive(config.width, 0.3f))
                .putFloat("text_height", clampPositive(config.height, 0.1f))
                .putFloat("text_scale", Math.max(0.5f, Math.min(config.scale, 5f)))
                .apply();
    }

    // ─────────────────────────────────────────────────
    //  ASPECT RATIO
    // ─────────────────────────────────────────────────

    private void refreshGpsLocation() {
        Toast.makeText(this, "جاري تحديث الموقع...", Toast.LENGTH_SHORT).show();
        if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED
                && fusedLocationClient != null) {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener(location -> {
                        if (location != null) {
                            handleLocationUpdate(location);
                            runOnUiThread(() -> Toast.makeText(this,
                                    "✓ تم تحديث الموقع", Toast.LENGTH_SHORT).show());
                        }
                    });
        }
    }

    private void toggleHdr() {
        isHdrEnabled = !isHdrEnabled;
        prefs.edit().putBoolean("hdr_enabled", isHdrEnabled).apply();
        binding.hdrBtn.setAlpha(isHdrEnabled ? 1f : 0.45f);
        startCamera();
        Toast.makeText(this, isHdrEnabled ? "HDR مُفعَّل" : "HDR مُعطَّل",
                Toast.LENGTH_SHORT).show();
    }

    private void cycleAspectRatio() {
        currentAspectRatio = (currentAspectRatio + 1) % 4;
        String[] labels = {"FULL", "16:9", "1:1", "3:4"};
        binding.aspectRatioBtn.setText(labels[currentAspectRatio]);
        binding.aspectRatioBtn.setAlpha(currentAspectRatio != 0 ? 1f : 0.55f);
        prefs.edit().putInt("aspect_ratio_mode", currentAspectRatio).apply();
        startCamera();
    }

    private void updateDynamicOverlayContent() {
        if (textWidgetRef != null) textWidgetRef.updateContent();
    }

    private void updateStationWidget() {
        if (!(stationWidgetRef instanceof StationWidget)) return;
        boolean showStation = enableStationing && activeRouteData != null && nearestRoutePoint != null;
        if (showStation) {
            stationWidgetRef.setVisibility(View.VISIBLE);
            stationWidgetRef.animate().alpha(1f).setDuration(250).start();
            ((StationWidget) stationWidgetRef).setStation(nearestRoutePoint.stationMeters);
        } else {
            stationWidgetRef.animate().alpha(0f).setDuration(200)
                    .withEndAction(() -> stationWidgetRef.setVisibility(View.GONE)).start();
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        applyAllSettings();
    }

    // ─────────────────────────────────────────────────
    //  LIFECYCLE
    // ─────────────────────────────────────────────────

    @Override
    protected void onResume() {
        super.onResume();
        prefs.registerOnSharedPreferenceChangeListener(this);
        registerOrientationSensor();
        if (orientationManager != null) orientationManager.start();
        if (widgetManager != null) widgetManager.onResume();
        applyAllSettings();
        loadActiveRoute();
        if (hasAllRequiredPermissions()) setupLocationUpdates();
        startTimeUpdater();
    }

    @Override
    protected void onPause() {
        super.onPause();
        prefs.unregisterOnSharedPreferenceChangeListener(this);
        sensorManager.unregisterListener(orientationSensorListener);
        if (orientationManager != null) orientationManager.stop();
        if (widgetManager != null) widgetManager.onPause();
        stopLocationUpdates();
        stopTimeUpdater();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) cameraExecutor.shutdownNow();
        if (cameraSound != null) cameraSound.release();
        if (focusModeManager != null) focusModeManager.release();
        if (orientationManager != null) orientationManager.stop();
    }

    private void startTimeUpdater() {
        stopTimeUpdater();
        timeUpdater = new Runnable() {
            @Override
            public void run() {
                updateDynamicOverlayContent();
                timeHandler.postDelayed(this, 1000L);
            }
        };
        timeHandler.post(timeUpdater);
    }

    private void stopTimeUpdater() {
        if (timeUpdater != null) {
            timeHandler.removeCallbacks(timeUpdater);
            timeUpdater = null;
        }
    }

    // ─────────────────────────────────────────────────
    //  HELPERS
    // ─────────────────────────────────────────────────

    private String fontNameFromIndex(int index) {
        String[] fonts = {"sans-serif", "serif", "monospace", "sans-serif-medium", "sans-serif-light"};
        return (index >= 0 && index < fonts.length) ? fonts[index] : "sans-serif";
    }

    private float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private float clampPositive(float value, float fallback) {
        if (value > 0f) return value;
        return fallback > 0f ? fallback : 0.1f;
    }

    private static class LensCandidate {
        final String cameraId;
        final float focalLengthMm;
        final double fieldOfView;
        LensCandidate(String id, float focal, double fov) {
            cameraId = id;
            focalLengthMm = focal;
            fieldOfView = fov;
        }
    }
}
