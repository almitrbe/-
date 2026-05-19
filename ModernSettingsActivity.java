package com.ex.ex;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.ex.ex.managers.SettingsManager;
import com.ex.ex.adapters.SettingsAdapter;
import com.google.android.material.divider.MaterialDividerItemDecoration;
import java.util.ArrayList;
import java.util.List;

public class ModernSettingsActivity extends AppCompatActivity {

    private SettingsManager settingsManager;
    private RecyclerView recyclerView;
    private SettingsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_modern_settings);

        settingsManager = SettingsManager.getInstance(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("الإعدادات المتقدمة");
        }

        recyclerView = findViewById(R.id.recycler_settings);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.addItemDecoration(
                new MaterialDividerItemDecoration(this, LinearLayoutManager.VERTICAL));

        setupSettingsItems();
    }

    private void setupSettingsItems() {
        List<SettingsAdapter.SettingsItem> items = new ArrayList<>();

        // ========== قسم الكاميرا ==========
        items.add(new SettingsAdapter.HeaderItem("الكاميرا"));
        items.add(
                new SettingsAdapter.SwitchItem(
                        "صوت التصوير",
                        settingsManager.isShutterSoundEnabled(),
                        checked -> settingsManager.setShutterSoundEnabled(checked)));
        items.add(
                new SettingsAdapter.SwitchItem(
                        "اهتزاز عند التصوير",
                        settingsManager.isCaptureVibrationEnabled(),
                        checked -> settingsManager.setCaptureVibrationEnabled(checked)));
        items.add(
                new SettingsAdapter.SwitchItem(
                        "تمكين HDR",
                        settingsManager.isHdrEnabled(),
                        checked -> settingsManager.setHdrEnabled(checked)));
        items.add(
                new SettingsAdapter.SwitchItem(
                        "تحسين الذكاء الاصطناعي",
                        settingsManager.isAiEnhanced(),
                        checked -> settingsManager.setAiEnhanced(checked)));
        items.add(
                new SettingsAdapter.SwitchItem(
                        "إظهار شبكة التصوير",
                        settingsManager.isGridEnabled(),
                        checked -> settingsManager.setGridEnabled(checked)));
        items.add(
                new SettingsAdapter.SpinnerItem(
                        "وضع الفلاش",
                        new String[] {"إيقاف", "تشغيل", "تلقائي"},
                        settingsManager.getFlashMode(),
                        position -> settingsManager.setFlashMode(position)));

        // ========== قسم النصوص ==========
        items.add(new SettingsAdapter.HeaderItem("النصوص المتراكبة"));
        items.add(
                new SettingsAdapter.EditTextItem(
                        "النص الثابت",
                        settingsManager.getTextContent(),
                        text -> settingsManager.setTextContent(text)));
        items.add(
                new SettingsAdapter.SwitchItem(
                        "إظهار التاريخ والوقت",
                        settingsManager.isShowDateTime(),
                        checked -> settingsManager.setShowDateTime(checked)));
        items.add(
                new SettingsAdapter.SliderItem(
                        "حجم النص",
                        10,
                        40,
                        settingsManager.getTextSize(),
                        value -> settingsManager.setTextSize(value)));
        items.add(
                new SettingsAdapter.ColorItem(
                        "لون النص",
                        settingsManager.getTextColor(),
                        color -> settingsManager.setTextColor(color)));
        items.add(
                new SettingsAdapter.ColorItem(
                        "لون الخلفية",
                        settingsManager.getBackgroundColor(),
                        color -> settingsManager.setBackgroundColor(color)));
        items.add(
                new SettingsAdapter.SliderItem(
                        "شفافية الخلفية",
                        0,
                        100,
                        settingsManager.getBackgroundAlpha(),
                        value -> settingsManager.setBackgroundAlpha(value)));
        items.add(
                new SettingsAdapter.SliderItem(
                        "شفافية الودجت",
                        0,
                        100,
                        (int) (settingsManager.getWidgetOpacity() * 100),
                        value -> settingsManager.setWidgetOpacity(value / 100f)));
        items.add(
                new SettingsAdapter.SpinnerItem(
                        "نوع الخط",
                        new String[] {"Sans Serif", "Serif", "Monospace", "Semi-bold", "Light"},
                        settingsManager.getFontStyleIndex(),
                        position -> settingsManager.setFontStyleIndex(position)));

        // ========== قسم الخرائط ==========
        items.add(new SettingsAdapter.HeaderItem("الخرائط والمسار"));
        items.add(
                new SettingsAdapter.SwitchItem(
                        "إظهار الخريطة على الكاميرا",
                        settingsManager.isShowMap(),
                        checked -> settingsManager.setShowMap(checked)));
        items.add(
                new SettingsAdapter.SliderItem(
                        "حجم الخريطة",
                        0,
                        100,
                        settingsManager.getMapSizeProgress(),
                        value -> settingsManager.setMapSizeProgress(value)));
        items.add(
                new SettingsAdapter.SliderItem(
                        "شفافية الخريطة",
                        0,
                        100,
                        settingsManager.getMapOpacityProgress(),
                        value -> settingsManager.setMapOpacityProgress(value)));
        items.add(
                new SettingsAdapter.SwitchItem(
                        "تفعيل المحطات الكيلومترية",
                        settingsManager.isEnableStationing(),
                        checked -> settingsManager.setEnableStationing(checked)));
        items.add(
                new SettingsAdapter.EditTextItem(
                        "المسافة بين المحطات (متر)",
                        String.valueOf(settingsManager.getSegmentInterval()),
                        text -> {
                            try {
                                settingsManager.setSegmentInterval(Float.parseFloat(text));
                            } catch (NumberFormatException ignored) {
                            }
                        }));

        // ========== قسم الحفظ ==========
        items.add(new SettingsAdapter.HeaderItem("الحفظ والجودة"));
        items.add(
                new SettingsAdapter.SpinnerItem(
                        "جودة الصورة",
                        new String[] {"أصلية", "4K (3840)", "1080p", "720p"},
                        settingsManager.getImageQualityIndex(),
                        position -> settingsManager.setImageQualityIndex(position)));

        // ========== قسم الودجت (ترتيب العناصر) ==========
        items.add(new SettingsAdapter.HeaderItem("الودجتات"));
        items.add(
                new SettingsAdapter.ButtonItem(
                        "ترتيب العناصر المرئية",
                        () -> {
                            startActivity(new Intent(this, WidgetEditorActivity.class));
                        }));

        adapter = new SettingsAdapter(items);
        recyclerView.setAdapter(adapter);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
