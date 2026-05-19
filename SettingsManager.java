package com.ex.ex.managers;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

public class SettingsManager {

    private static final String PREFS_NAME = "overlay_text_prefs";
    private static SettingsManager instance;
    private final SharedPreferences prefs;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener;
    private OnSettingsChangeListener changeListener;

    public interface OnSettingsChangeListener {
        void onSettingsChanged();
    }

    private SettingsManager(Context context) {
        prefs =
                context.getApplicationContext()
                        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        listener =
                (sharedPreferences, key) -> {
                    if (changeListener != null) changeListener.onSettingsChanged();
                };
        prefs.registerOnSharedPreferenceChangeListener(listener);
    }

    public static synchronized SettingsManager getInstance(Context context) {
        if (instance == null) {
            instance = new SettingsManager(context);
        }
        return instance;
    }

    public void setChangeListener(OnSettingsChangeListener listener) {
        this.changeListener = listener;
    }

    // ========== نص المتراكب ==========
    public String getTextContent() {
        return prefs.getString("text_content", "");
    }

    public void setTextContent(String content) {
        prefs.edit().putString("text_content", content).apply();
    }

    public boolean isShowDateTime() {
        return prefs.getBoolean("show_date_time", false);
    }

    public void setShowDateTime(boolean show) {
        prefs.edit().putBoolean("show_date_time", show).apply();
    }

    public int getTextSize() {
        return prefs.getInt("text_size", 18);
    }

    public void setTextSize(int sizePx) {
        prefs.edit().putInt("text_size", sizePx).apply();
    }

    public int getFontStyleIndex() {
        return prefs.getInt("font_index", 0);
    }

    public void setFontStyleIndex(int index) {
        prefs.edit().putInt("font_index", index).apply();
    }

    public int getTextColor() {
        return prefs.getInt("text_color", Color.WHITE);
    }

    public void setTextColor(int color) {
        prefs.edit().putInt("text_color", color).apply();
    }

    public int getBackgroundColor() {
        return prefs.getInt("bg_color", Color.BLACK);
    }

    public void setBackgroundColor(int color) {
        prefs.edit().putInt("bg_color", color).apply();
    }

    public int getBackgroundAlpha() {
        return prefs.getInt("bg_alpha", 50);
    }

    public void setBackgroundAlpha(int alpha) {
        prefs.edit().putInt("bg_alpha", alpha).apply();
    }

    public float getWidgetOpacity() {
        return prefs.getFloat("widget_opacity", 1.0f);
    }

    public void setWidgetOpacity(float opacity) {
        prefs.edit().putFloat("widget_opacity", opacity).apply();
    }

    // ========== الخريطة ==========
    public boolean isShowMap() {
        return prefs.getBoolean("show_map", true);
    }

    public void setShowMap(boolean show) {
        prefs.edit().putBoolean("show_map", show).apply();
    }

    public int getMapSizeProgress() {
        return prefs.getInt("map_size_progress", 50);
    }

    public void setMapSizeProgress(int progress) {
        prefs.edit().putInt("map_size_progress", progress).apply();
    }

    public int getMapOpacityProgress() {
        return prefs.getInt("map_opacity_progress", 85);
    }

    public void setMapOpacityProgress(int progress) {
        prefs.edit().putInt("map_opacity_progress", progress).apply();
    }

    // ========== المحطات ==========
    public boolean isEnableStationing() {
        return prefs.getBoolean("enable_stationing", false);
    }

    public void setEnableStationing(boolean enable) {
        prefs.edit().putBoolean("enable_stationing", enable).apply();
    }

    public float getSegmentInterval() {
        return prefs.getFloat("segment_interval", 20.0f);
    }

    public void setSegmentInterval(float interval) {
        prefs.edit().putFloat("segment_interval", interval).apply();
    }

    // ========== الكاميرا ==========
    public boolean isShutterSoundEnabled() {
        return prefs.getBoolean("shutter_sound_enabled", true);
    }

    public void setShutterSoundEnabled(boolean enable) {
        prefs.edit().putBoolean("shutter_sound_enabled", enable).apply();
    }

    public boolean isCaptureVibrationEnabled() {
        return prefs.getBoolean("capture_vibration_enabled", true);
    }

    public void setCaptureVibrationEnabled(boolean enable) {
        prefs.edit().putBoolean("capture_vibration_enabled", enable).apply();
    }

    public int getImageQualityIndex() {
        return prefs.getInt("image_quality_index", 0);
    }

    public void setImageQualityIndex(int index) {
        prefs.edit().putInt("image_quality_index", index).apply();
    }

    // إعدادات إضافية (HDR, AI, Grid, Flash – يمكن إضافتها لاحقاً)
    public boolean isHdrEnabled() {
        return prefs.getBoolean("hdr_enabled", false);
    }

    public void setHdrEnabled(boolean enable) {
        prefs.edit().putBoolean("hdr_enabled", enable).apply();
    }

    public boolean isAiEnhanced() {
        return prefs.getBoolean("ai_enhanced", false);
    }

    public void setAiEnhanced(boolean enable) {
        prefs.edit().putBoolean("ai_enhanced", enable).apply();
    }

    public boolean isGridEnabled() {
        return prefs.getBoolean("grid_enabled", false);
    }

    public void setGridEnabled(boolean enable) {
        prefs.edit().putBoolean("grid_enabled", enable).apply();
    }

    public int getFlashMode() {
        return prefs.getInt("flash_mode", 0); // 0=off,1=on,2=auto
    }

    public void setFlashMode(int mode) {
        prefs.edit().putInt("flash_mode", mode).apply();
    }
}
