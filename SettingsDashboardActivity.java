package com.ex.ex;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.ex.ex.models.ImportedRouteData;
import com.ex.ex.utils.GpxParser;
import com.ex.ex.utils.RouteStorage;
import com.ex.ex.widgets.GridOverlayView;
import com.skydoves.colorpickerview.ColorPickerDialog;
import com.skydoves.colorpickerview.listeners.ColorEnvelopeListener;

import java.util.Locale;

/**
 * لوحة الإعدادات الاحترافية — بدون عناصر التموضع القديمة
 * التموضع يُدار الآن حصرياً من لوحة الطبقات (LayersPanelView)
 */
public class SettingsDashboardActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "overlay_text_prefs";

    private SharedPreferences prefs;
    private ActivityResultLauncher<Intent> gpxPickerLauncher;

    // ── حقول العناصر ──────────────────────────────────
    private EditText editTextContentDashboard;
    private EditText editSegmentInterval;

    private CheckBox checkboxShowDate;
    private CheckBox checkboxShowTime;
    private CheckBox checkboxShowSeconds;
    private CheckBox checkboxEnableStationing;
    private CheckBox checkboxShutterSound;
    private CheckBox checkboxCaptureVibration;
    private CheckBox checkboxShowGrid;
    private CheckBox checkboxTextBold;
    private CheckBox checkboxTextItalic;
    private CheckBox checkboxShadowEnabled;

    private Spinner spinnerDateFormat;
    private Spinner spinnerTimeFormat;
    private Spinner spinnerFontStyleDashboard;
    private Spinner spinnerImageQuality;
    private Spinner spinnerGridType;

    private SeekBar seekbarTextSizeDashboard;
    private SeekBar seekbarBackgroundAlphaDashboard;
    private SeekBar seekbarOpacityDashboard;
    private SeekBar seekbarShadowRadius;

    private Button btnTextColorDashboard;
    private Button btnBgColorDashboard;
    private TextView textRouteStatus;

    // ── الحالة الحالية ────────────────────────────────
    private String currentTextContent = "";
    private boolean currentShowDate               = true;
    private boolean currentShowTime               = true;
    private boolean currentShowSeconds            = true;
    private boolean currentEnableStationing       = false;
    private boolean currentShutterSoundEnabled    = true;
    private boolean currentCaptureVibrationEnabled = true;
    private boolean currentShowGrid               = false;
    private boolean currentTextBold               = false;
    private boolean currentTextItalic             = false;
    private boolean currentShadowEnabled          = false;

    private String currentDateFormat  = "yyyy/MM/dd";
    private String currentTimeFormat  = "HH:mm:ss";

    private int   currentTextSize          = 18;
    private int   currentFontStyleIndex    = 0;
    private int   currentTextColor         = Color.WHITE;
    private int   currentBgColor           = Color.BLACK;
    private int   currentBgAlpha           = 50;
    private int   currentImageQualityIndex = 0;
    private int   currentGridType          = GridOverlayView.GRID_RULE_OF_THIRDS;
    private int   currentShadowRadius      = 4;

    private float currentWidgetOpacity  = 1.0f;
    private float currentSegmentInterval = 20.0f;

    private final String[] fontNames = {
        "sans-serif", "serif", "monospace", "sans-serif-medium", "sans-serif-light"
    };

    // ── دورة الحياة ──────────────────────────────────
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings_dashboard);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        initGpxPicker();
        setupToolbar();
        bindViews();
        loadSettings();
        setupListeners();
        updateUiFromSettings();
        refreshRouteStatus();
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("إعدادات CameraEx الاحترافية");
        }
    }

    private void initGpxPicker() {
        gpxPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        handleImportedGpx(result.getData().getData());
                    }
                });
    }

    private void bindViews() {
        editTextContentDashboard = findViewById(R.id.edit_text_content_dashboard);
        editSegmentInterval      = findViewById(R.id.edit_segment_interval);

        checkboxShowDate          = findViewById(R.id.checkbox_show_date);
        checkboxShowTime          = findViewById(R.id.checkbox_show_time);
        checkboxShowSeconds       = findViewById(R.id.checkbox_show_seconds);
        checkboxEnableStationing  = findViewById(R.id.checkbox_enable_stationing);
        checkboxShutterSound      = findViewById(R.id.checkbox_shutter_sound);
        checkboxCaptureVibration  = findViewById(R.id.checkbox_vibration_capture);
        checkboxShowGrid          = findViewById(R.id.checkbox_show_grid);
        checkboxTextBold          = findViewById(R.id.checkbox_text_bold);
        checkboxTextItalic        = findViewById(R.id.checkbox_text_italic);
        checkboxShadowEnabled     = findViewById(R.id.checkbox_shadow_enabled);

        spinnerDateFormat        = findViewById(R.id.spinner_date_format);
        spinnerTimeFormat        = findViewById(R.id.spinner_time_format);
        spinnerFontStyleDashboard = findViewById(R.id.spinner_font_style_dashboard);
        spinnerImageQuality      = findViewById(R.id.spinner_image_quality);
        spinnerGridType          = findViewById(R.id.spinner_grid_type);

        seekbarTextSizeDashboard       = findViewById(R.id.seekbar_text_size_dashboard);
        seekbarBackgroundAlphaDashboard = findViewById(R.id.seekbar_background_alpha_dashboard);
        seekbarOpacityDashboard        = findViewById(R.id.seekbar_opacity_dashboard);
        seekbarShadowRadius            = findViewById(R.id.seekbar_shadow_radius);

        btnTextColorDashboard = findViewById(R.id.btn_text_color_dashboard);
        btnBgColorDashboard   = findViewById(R.id.btn_bg_color_dashboard);
        textRouteStatus       = findViewById(R.id.text_route_status);

        findViewById(R.id.btn_route_manager)
                .setOnClickListener(v -> startActivity(new Intent(this, RouteMapManagerActivity.class)));
        findViewById(R.id.btn_import_gpx).setOnClickListener(v -> openGpxPicker());
        findViewById(R.id.btn_clear_active_route).setOnClickListener(v -> {
            RouteStorage.clearActiveRoute(this);
            currentEnableStationing = false;
            saveSettings();
            updateUiFromSettings();
            refreshRouteStatus();
        });
    }

    private void setupListeners() {
        editTextContentDashboard.addTextChangedListener(new SimpleTextWatcher(s -> {
            currentTextContent = s;
            saveSettings();
        }));
        editSegmentInterval.addTextChangedListener(new SimpleTextWatcher(s -> {
            currentSegmentInterval = parseFloatOrFallback(s, currentSegmentInterval, 0.1f, 1000.0f);
            saveSettings();
        }));

        checkboxShowDate.setOnCheckedChangeListener((b, c)  -> { currentShowDate               = c; saveSettings(); });
        checkboxShowTime.setOnCheckedChangeListener((b, c)  -> { currentShowTime               = c; saveSettings(); });
        checkboxShowSeconds.setOnCheckedChangeListener((b, c) -> { currentShowSeconds           = c; saveSettings(); });
        checkboxEnableStationing.setOnCheckedChangeListener((b, c) -> { currentEnableStationing = c; saveSettings(); });
        checkboxShutterSound.setOnCheckedChangeListener((b, c) -> { currentShutterSoundEnabled  = c; saveSettings(); });
        checkboxCaptureVibration.setOnCheckedChangeListener((b, c) -> { currentCaptureVibrationEnabled = c; saveSettings(); });
        checkboxShowGrid.setOnCheckedChangeListener((b, c) -> { currentShowGrid                 = c; saveSettings(); });
        checkboxTextBold.setOnCheckedChangeListener((b, c) -> { currentTextBold                 = c; saveSettings(); });
        checkboxTextItalic.setOnCheckedChangeListener((b, c) -> { currentTextItalic             = c; saveSettings(); });
        checkboxShadowEnabled.setOnCheckedChangeListener((b, c) -> {
            currentShadowEnabled = c;
            seekbarShadowRadius.setAlpha(c ? 1f : 0.4f);
            saveSettings();
        });

        spinnerDateFormat.setOnItemSelectedListener(new SimpleSpinnerListener(pos -> {
            String[] v = {"yyyy/MM/dd", "dd/MM/yyyy", "MM/dd/yyyy", "EEEE, MMM dd", "yyyy-MM-dd"};
            currentDateFormat = v[Math.max(0, Math.min(pos, v.length - 1))];
            saveSettings();
        }));
        spinnerTimeFormat.setOnItemSelectedListener(new SimpleSpinnerListener(pos -> {
            String[] v = {"HH:mm:ss", "hh:mm:ss a", "HH:mm", "hh:mm a"};
            currentTimeFormat = v[Math.max(0, Math.min(pos, v.length - 1))];
            saveSettings();
        }));
        spinnerFontStyleDashboard.setOnItemSelectedListener(new SimpleSpinnerListener(pos -> {
            currentFontStyleIndex = pos;
            saveSettings();
        }));
        spinnerImageQuality.setOnItemSelectedListener(new SimpleSpinnerListener(pos -> {
            currentImageQualityIndex = pos;
            saveSettings();
        }));
        spinnerGridType.setOnItemSelectedListener(new SimpleSpinnerListener(pos -> {
            int[] vals = {
                GridOverlayView.GRID_RULE_OF_THIRDS,
                GridOverlayView.GRID_GOLDEN,
                GridOverlayView.GRID_DIAGONAL
            };
            currentGridType = vals[Math.max(0, Math.min(pos, vals.length - 1))];
            saveSettings();
        }));

        seekbarTextSizeDashboard.setOnSeekBarChangeListener(new SimpleSeekBarListener(p -> {
            currentTextSize = p + 10;
            saveSettings();
        }));
        seekbarBackgroundAlphaDashboard.setOnSeekBarChangeListener(new SimpleSeekBarListener(p -> {
            currentBgAlpha = p;
            saveSettings();
        }));
        seekbarOpacityDashboard.setOnSeekBarChangeListener(new SimpleSeekBarListener(p -> {
            currentWidgetOpacity = Math.max(0.1f, p / 100f);
            saveSettings();
        }));
        seekbarShadowRadius.setOnSeekBarChangeListener(new SimpleSeekBarListener(p -> {
            currentShadowRadius = p;
            saveSettings();
        }));

        btnTextColorDashboard.setOnClickListener(v -> showColorPicker(true));
        btnBgColorDashboard.setOnClickListener(v -> showColorPicker(false));
    }

    private void loadSettings() {
        currentTextContent              = prefs.getString("text_content", "");
        currentShowDate                 = prefs.getBoolean("show_date", true);
        currentShowTime                 = prefs.getBoolean("show_time", true);
        currentShowSeconds              = prefs.getBoolean("show_seconds", true);
        currentEnableStationing         = prefs.getBoolean("enable_stationing", false);
        currentShutterSoundEnabled      = prefs.getBoolean("shutter_sound_enabled", true);
        currentCaptureVibrationEnabled  = prefs.getBoolean("capture_vibration_enabled", true);
        currentShowGrid                 = prefs.getBoolean("show_grid", false);
        currentTextBold                 = prefs.getBoolean("text_bold", false);
        currentTextItalic               = prefs.getBoolean("text_italic", false);
        currentShadowEnabled            = prefs.getBoolean("shadow_enabled", false);
        currentShadowRadius             = (int) prefs.getFloat("shadow_radius", 4f);

        currentDateFormat       = prefs.getString("date_format", "yyyy/MM/dd");
        currentTimeFormat       = prefs.getString("time_format", "HH:mm:ss");

        currentTextSize          = prefs.getInt("text_size", 18);
        currentFontStyleIndex    = prefs.getInt("font_index", 0);
        currentTextColor         = prefs.getInt("text_color", Color.WHITE);
        currentBgColor           = prefs.getInt("bg_color", Color.BLACK);
        currentBgAlpha           = prefs.getInt("bg_alpha", 50);
        currentImageQualityIndex = prefs.getInt("image_quality_index", 0);
        currentGridType          = prefs.getInt("grid_type", GridOverlayView.GRID_RULE_OF_THIRDS);

        currentWidgetOpacity   = prefs.getFloat("widget_opacity", 1.0f);
        currentSegmentInterval = prefs.getFloat("segment_interval", 20.0f);
    }

    private void saveSettings() {
        prefs.edit()
                .putString("text_content",              currentTextContent)
                .putBoolean("show_date",                currentShowDate)
                .putBoolean("show_time",                currentShowTime)
                .putBoolean("show_seconds",             currentShowSeconds)
                .putBoolean("enable_stationing",        currentEnableStationing)
                .putBoolean("shutter_sound_enabled",    currentShutterSoundEnabled)
                .putBoolean("capture_vibration_enabled",currentCaptureVibrationEnabled)
                .putBoolean("show_grid",                currentShowGrid)
                .putBoolean("text_bold",                currentTextBold)
                .putBoolean("text_italic",              currentTextItalic)
                .putBoolean("shadow_enabled",           currentShadowEnabled)
                .putFloat("shadow_radius",              currentShadowRadius)
                .putString("date_format",               currentDateFormat)
                .putString("time_format",               currentTimeFormat)
                .putInt("text_size",                    currentTextSize)
                .putInt("font_index",                   currentFontStyleIndex)
                .putInt("text_color",                   currentTextColor)
                .putInt("bg_color",                     currentBgColor)
                .putInt("bg_alpha",                     currentBgAlpha)
                .putInt("image_quality_index",          currentImageQualityIndex)
                .putInt("grid_type",                    currentGridType)
                .putFloat("widget_opacity",             currentWidgetOpacity)
                .putFloat("segment_interval",           currentSegmentInterval)
                .apply();
    }

    private void updateUiFromSettings() {
        editTextContentDashboard.setText(currentTextContent);
        editSegmentInterval.setText(String.format(Locale.US, "%.1f", currentSegmentInterval));

        checkboxShowDate.setChecked(currentShowDate);
        checkboxShowTime.setChecked(currentShowTime);
        checkboxShowSeconds.setChecked(currentShowSeconds);
        checkboxEnableStationing.setChecked(currentEnableStationing);
        checkboxShutterSound.setChecked(currentShutterSoundEnabled);
        checkboxCaptureVibration.setChecked(currentCaptureVibrationEnabled);
        checkboxShowGrid.setChecked(currentShowGrid);
        checkboxTextBold.setChecked(currentTextBold);
        checkboxTextItalic.setChecked(currentTextItalic);
        checkboxShadowEnabled.setChecked(currentShadowEnabled);

        seekbarTextSizeDashboard.setProgress(currentTextSize - 10);
        seekbarBackgroundAlphaDashboard.setProgress(currentBgAlpha);
        seekbarOpacityDashboard.setProgress((int) (currentWidgetOpacity * 100));
        seekbarShadowRadius.setProgress(currentShadowRadius);
        seekbarShadowRadius.setAlpha(currentShadowEnabled ? 1f : 0.4f);

        btnTextColorDashboard.setBackgroundColor(currentTextColor);
        btnBgColorDashboard.setBackgroundColor(currentBgColor);

        setupSpinner(spinnerDateFormat,
                new String[]{"2026/05/16", "16/05/2026", "05/16/2026", "Friday, May 16", "2026-05-16"},
                dateFormatIndex(currentDateFormat));
        setupSpinner(spinnerTimeFormat,
                new String[]{"24 ساعة مع ثواني", "12 ساعة مع ثواني", "24 ساعة بدون ثواني", "12 ساعة بدون ثواني"},
                timeFormatIndex(currentTimeFormat));
        setupSpinner(spinnerFontStyleDashboard, fontNames, currentFontStyleIndex);
        setupSpinner(spinnerImageQuality,
                new String[]{"الأصلية", "4K", "1080p", "720p"},
                currentImageQualityIndex);
        setupSpinner(spinnerGridType,
                new String[]{"قاعدة الثلث", "المربع الذهبي", "القطرية"},
                gridTypeIndex(currentGridType));
    }

    private void setupSpinner(Spinner spinner, String[] options, int selection) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(Math.max(0, Math.min(selection, options.length - 1)));
    }

    private int dateFormatIndex(String value) {
        if ("dd/MM/yyyy".equals(value))    return 1;
        if ("MM/dd/yyyy".equals(value))    return 2;
        if ("EEEE, MMM dd".equals(value))  return 3;
        if ("yyyy-MM-dd".equals(value))    return 4;
        return 0;
    }

    private int timeFormatIndex(String value) {
        if ("hh:mm:ss a".equals(value)) return 1;
        if ("HH:mm".equals(value))      return 2;
        if ("hh:mm a".equals(value))    return 3;
        return 0;
    }

    private int gridTypeIndex(int gridType) {
        if (gridType == GridOverlayView.GRID_GOLDEN)   return 1;
        if (gridType == GridOverlayView.GRID_DIAGONAL) return 2;
        return 0;
    }

    private void openGpxPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        gpxPickerLauncher.launch(intent);
    }

    private void handleImportedGpx(Uri uri) {
        try {
            ImportedRouteData routeData = GpxParser.parse(this, uri);
            RouteStorage.saveActiveRoute(this, routeData);
            currentEnableStationing = true;
            saveSettings();
            updateUiFromSettings();
            refreshRouteStatus();
            Toast.makeText(this, "تم استيراد المسار وتفعيله", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "فشل استيراد ملف GPX", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshRouteStatus() {
        ImportedRouteData routeData = RouteStorage.loadActiveRoute(this);
        if (routeData == null) {
            textRouteStatus.setText("لا يوجد مسار نشط حالياً");
            return;
        }
        int points = routeData.points == null ? 0 : routeData.points.size();
        textRouteStatus.setText(String.format(Locale.getDefault(),
                "المسار النشط: %s\nعدد النقاط: %d\nفاصل التقسيم: %.1f متر",
                routeData.name, points, currentSegmentInterval));
    }

    private void showColorPicker(boolean textColor) {
        new ColorPickerDialog.Builder(this)
                .setPositiveButton("اختيار",
                        (ColorEnvelopeListener) (envelope, fromUser) -> {
                            if (textColor) currentTextColor = envelope.getColor();
                            else            currentBgColor  = envelope.getColor();
                            saveSettings();
                            updateUiFromSettings();
                        })
                .show();
    }

    private float parseFloatOrFallback(String raw, float current, float min, float max) {
        try {
            float parsed = Float.parseFloat(raw.trim());
            return clamp(parsed, min, max);
        } catch (Exception ignored) {
            return current;
        }
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }

    // ── Inner helpers ────────────────────────────────

    private interface TextCallback { void onChanged(String value); }

    private static class SimpleTextWatcher implements TextWatcher {
        private final TextCallback cb;
        SimpleTextWatcher(TextCallback cb) { this.cb = cb; }
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { cb.onChanged(s.toString()); }
        @Override public void afterTextChanged(Editable s) {}
    }

    private interface SeekCallback { void onProgress(int progress); }

    private static class SimpleSeekBarListener implements SeekBar.OnSeekBarChangeListener {
        private final SeekCallback cb;
        SimpleSeekBarListener(SeekCallback cb) { this.cb = cb; }
        @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { cb.onProgress(progress); }
        @Override public void onStartTrackingTouch(SeekBar seekBar) {}
        @Override public void onStopTrackingTouch(SeekBar seekBar) {}
    }

    private interface SpinnerCallback { void onItemSelected(int position); }

    private static class SimpleSpinnerListener implements AdapterView.OnItemSelectedListener {
        private final SpinnerCallback cb;
        SimpleSpinnerListener(SpinnerCallback cb) { this.cb = cb; }
        @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { cb.onItemSelected(position); }
        @Override public void onNothingSelected(AdapterView<?> parent) {}
    }
}
