package com.ex.ex;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.skydoves.colorpickerview.ColorPickerDialog;
import com.skydoves.colorpickerview.listeners.ColorEnvelopeListener;

public class UnifiedSettingsActivity extends AppCompatActivity {
    private SharedPreferences prefs;
    private EditText editTextContent;
    private CheckBox chkDateTime;
    private SeekBar textSizeSeek, bgAlphaSeek, opacitySeek;
    private Spinner fontSpinner;
    private Button btnTextColor, btnBgColor;
    private SeekBar mapSizeSeek, mapOpacitySeek;
    private CheckBox chkStationing;
    private EditText editSegmentInterval;
    private Button btnImportGpx, btnSave;
    private int currentTextColor, currentBgColor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_unified_settings);

        prefs = getSharedPreferences("overlay_text_prefs", MODE_PRIVATE);

        editTextContent = findViewById(R.id.edit_text_content);
        chkDateTime = findViewById(R.id.checkbox_date_time);
        textSizeSeek = findViewById(R.id.seekbar_text_size);
        bgAlphaSeek = findViewById(R.id.seekbar_background_alpha);
        opacitySeek = findViewById(R.id.seekbar_opacity);
        fontSpinner = findViewById(R.id.spinner_font_style);
        btnTextColor = findViewById(R.id.btn_text_color);
        btnBgColor = findViewById(R.id.btn_bg_color);
        mapSizeSeek = findViewById(R.id.seekbar_map_size);
        mapOpacitySeek = findViewById(R.id.seekbar_map_opacity);
        chkStationing = findViewById(R.id.checkbox_enable_stationing);
        editSegmentInterval = findViewById(R.id.edit_segment_interval);
        btnImportGpx = findViewById(R.id.btn_import_gpx);
        btnSave = findViewById(R.id.btn_save);

        loadValues();
        setupListeners();

        btnSave.setOnClickListener(
                v -> {
                    saveSettings();
                    finish();
                });
        btnImportGpx.setOnClickListener(
                v -> startActivity(new Intent(this, RouteImportActivity.class)));
    }

    private void loadValues() {
        editTextContent.setText(prefs.getString("text_content", "Kilo 0+000 - Road Maintenance"));
        chkDateTime.setChecked(prefs.getBoolean("show_date_time", false));
        textSizeSeek.setProgress(prefs.getInt("text_size", 18) - 10);
        bgAlphaSeek.setProgress(prefs.getInt("bg_alpha", 50));
        opacitySeek.setProgress((int) (prefs.getFloat("widget_opacity", 1.0f) * 100));
        currentTextColor = prefs.getInt("text_color", Color.WHITE);
        currentBgColor = prefs.getInt("bg_color", Color.BLACK);
        btnTextColor.setBackgroundColor(currentTextColor);
        btnBgColor.setBackgroundColor(currentBgColor);

        String[] fonts = {
            "sans-serif", "serif", "monospace", "sans-serif-medium", "sans-serif-light"
        };
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, fonts);
        fontSpinner.setAdapter(adapter);
        fontSpinner.setSelection(prefs.getInt("font_index", 0));

        mapSizeSeek.setProgress(prefs.getInt("map_size_progress", 50));
        mapOpacitySeek.setProgress(prefs.getInt("map_opacity_progress", 85));
        chkStationing.setChecked(prefs.getBoolean("enable_stationing", false));
        editSegmentInterval.setText(String.valueOf(prefs.getFloat("segment_interval", 20.0f)));
    }

    private void setupListeners() {
        editTextContent.setOnFocusChangeListener(
                (v, hasFocus) -> {
                    if (!hasFocus) saveSettings();
                });
        chkDateTime.setOnCheckedChangeListener((btn, isChecked) -> saveSettings());

        SeekBar.OnSeekBarChangeListener listener =
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        if (fromUser) saveSettings();
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {}
                };
        textSizeSeek.setOnSeekBarChangeListener(listener);
        bgAlphaSeek.setOnSeekBarChangeListener(listener);
        opacitySeek.setOnSeekBarChangeListener(listener);
        mapSizeSeek.setOnSeekBarChangeListener(listener);
        mapOpacitySeek.setOnSeekBarChangeListener(listener);

        fontSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                        saveSettings();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });

        chkStationing.setOnCheckedChangeListener((btn, isChecked) -> saveSettings());
        editSegmentInterval.setOnFocusChangeListener(
                (v, hasFocus) -> {
                    if (!hasFocus) saveSettings();
                });

        btnTextColor.setOnClickListener(v -> showColorPicker(true));
        btnBgColor.setOnClickListener(v -> showColorPicker(false));
    }

    private void saveSettings() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("text_content", editTextContent.getText().toString());
        editor.putBoolean("show_date_time", chkDateTime.isChecked());
        editor.putInt("text_size", textSizeSeek.getProgress() + 10);
        editor.putInt("bg_alpha", bgAlphaSeek.getProgress());
        editor.putFloat("widget_opacity", opacitySeek.getProgress() / 100f);
        editor.putInt("text_color", currentTextColor);
        editor.putInt("bg_color", currentBgColor);
        editor.putInt("font_index", fontSpinner.getSelectedItemPosition());
        editor.putInt("map_size_progress", mapSizeSeek.getProgress());
        editor.putInt("map_opacity_progress", mapOpacitySeek.getProgress());
        editor.putBoolean("enable_stationing", chkStationing.isChecked());
        try {
            editor.putFloat(
                    "segment_interval", Float.parseFloat(editSegmentInterval.getText().toString()));
        } catch (NumberFormatException e) {
        }
        editor.apply();
        Toast.makeText(this, "تم حفظ الإعدادات", Toast.LENGTH_SHORT).show();
    }

    private void showColorPicker(final boolean isTextColor) {
        int initialColor = isTextColor ? currentTextColor : currentBgColor;
        new ColorPickerDialog.Builder(this)
                .setTitle(isTextColor ? "اختر لون النص" : "اختر لون الخلفية")
                .setPositiveButton(
                        "اختيار",
                        (ColorEnvelopeListener)
                                (envelope, fromUser) -> {
                                    int color = envelope.getColor();
                                    if (isTextColor) {
                                        currentTextColor = color;
                                        btnTextColor.setBackgroundColor(color);
                                    } else {
                                        currentBgColor = color;
                                        btnBgColor.setBackgroundColor(color);
                                    }
                                    saveSettings();
                                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
