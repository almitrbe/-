package com.ex.ex;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.skydoves.colorpickerview.ColorPickerDialog;
import com.skydoves.colorpickerview.listeners.ColorEnvelopeListener;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * محرر نصوص الكاميرا المتراكبة
 */
public class OverlayTextEditorActivity extends AppCompatActivity {

    // مفاتيح SharedPreferences
    private static final String PREFS_NAME = "overlay_text_prefs";
    private static final String KEY_TEXT_CONTENT = "text_content";
    private static final String KEY_TEXT_COLOR = "text_color";
    private static final String KEY_TEXT_SIZE = "text_size";
    private static final String KEY_FONT_INDEX = "font_index";
    private static final String KEY_BG_COLOR = "bg_color";
    private static final String KEY_BG_ALPHA = "bg_alpha";
    private static final String KEY_OPACITY = "widget_opacity";
    private static final String KEY_SHOW_DATE_TIME = "show_date_time";
    private static final String KEY_TEMPLATES = "templates";

    private FrameLayout previewContainer;
    private TextView previewTextView;  // النص المتراكب القابل للسحب
    private SeekBar seekTextSize;
    private SeekBar seekBgAlpha;
    private SeekBar seekOpacity;
    private Spinner fontSpinner;
    private Button btnTextColor, btnBgColor;
    private Button btnSaveTemplate, btnLoadTemplate;
    private Button btnBack;
    private CheckBox chkDateTime;
    private EditText editTextContent;

    private SharedPreferences prefs;
    private Gson gson = new Gson();
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable dateTimeUpdater;

    // القيم الحالية
    private int currentTextColor = Color.WHITE;
    private int currentBgColor = Color.BLACK;
    private int currentBgAlpha = 50;    // 0-100
    private float currentOpacity = 1.0f; // 0.0-1.0
    private int currentTextSize = 18;   // sp, سيتم تحويله
    private int currentFontIndex = 0;
    private boolean showDateTime = false;
    private String textContent = "";

    // قائمة الخطوط المتاحة
    private final String[] fontNames = {"sans-serif", "serif", "monospace", "sans-serif-medium", "sans-serif-light"};
    private final int[] fontResIds = {
            Typeface.NORMAL,
            Typeface.NORMAL,   // serif
            Typeface.NORMAL,   // monospace
            Typeface.NORMAL,
            Typeface.NORMAL
    };
    // سنستخدم Typeface.create مباشرة
    private final Typeface[] typefaces = {
            Typeface.SANS_SERIF,
            Typeface.SERIF,
            Typeface.MONOSPACE,
            Typeface.create("sans-serif-medium", Typeface.NORMAL),
            Typeface.create("sans-serif-light", Typeface.NORMAL)
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_overlay_text_editor);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        // تهيئة Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setTitle(R.string.overlay_text_editor_title);
            setSupportActionBar(toolbar);
        }

        // ربط العناصر
        previewContainer = findViewById(R.id.preview_container);
        seekTextSize = findViewById(R.id.seekbar_text_size);
        seekBgAlpha = findViewById(R.id.seekbar_background_alpha);
        seekOpacity = findViewById(R.id.seekbar_opacity); // تأكد من وجوده في XML أو أضفه برمجياً
        fontSpinner = findViewById(R.id.spinner_font_style);
        btnTextColor = findViewById(R.id.btn_text_color);
        btnBgColor = findViewById(R.id.btn_background_color);
        btnSaveTemplate = findViewById(R.id.btn_save_template);
        btnLoadTemplate = findViewById(R.id.btn_load_template);
        btnBack = findViewById(R.id.back_btn);
        chkDateTime = findViewById(R.id.checkbox_date_time);
        editTextContent = findViewById(R.id.edit_text_content);

        // إنشاء نص المعاينة القابل للسحب
        createPreviewTextView();

        // إعداد Spinner الخطوط
        ArrayAdapter<String> fontAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, fontNames);
        fontAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        fontSpinner.setAdapter(fontAdapter);

        // تحميل الإعدادات المحفوظة
        loadSettings();

        // تحديث واجهة المستخدم بناءً على القيم المحملة
        updateUIFromSettings();

        // المستمعات
        seekTextSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                currentTextSize = progress + 10; // الحد الأدنى 10sp
                updatePreview();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        seekBgAlpha.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                currentBgAlpha = progress;
                updatePreview();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        if (seekOpacity != null) {
            seekOpacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    currentOpacity = progress / 100f;
                    updatePreview();
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });
        }

        fontSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentFontIndex = position;
                updatePreview();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnTextColor.setOnClickListener(v -> showColorPicker(true));
        btnBgColor.setOnClickListener(v -> showColorPicker(false));

        btnSaveTemplate.setOnClickListener(v -> saveCurrentAsTemplate());
        btnLoadTemplate.setOnClickListener(v -> showLoadTemplateDialog());

        chkDateTime.setOnCheckedChangeListener((buttonView, isChecked) -> {
            showDateTime = isChecked;
            updatePreview();
            startDateTimeTimerIfNeeded();
        });

        if (editTextContent != null) {
            editTextContent.setOnFocusChangeListener((v, hasFocus) -> {
                if (!hasFocus) {
                    textContent = editTextContent.getText().toString();
                    updatePreview();
                }
            });
        }

        btnBack.setOnClickListener(v -> {
            saveSettings();
            finish();
        });

        // بدء تحديث التاريخ والوقت إن كان مفعلاً
        startDateTimeTimerIfNeeded();
    }

    private void createPreviewTextView() {
        previewTextView = new TextView(this);
        previewTextView.setId(View.generateViewId());
        previewTextView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, currentTextSize);
        previewTextView.setTextColor(currentTextColor);
        previewTextView.setBackgroundColor(Color.argb(
                (int)(currentBgAlpha * 2.55f),
                Color.red(currentBgColor),
                Color.green(currentBgColor),
                Color.blue(currentBgColor)));
        previewTextView.setPadding(16, 8, 16, 8);
        previewTextView.setGravity(Gravity.CENTER);

        // جعل النص قابلاً للسحب
        previewTextView.setOnTouchListener(new DragTouchListener());

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        previewContainer.addView(previewTextView, params);
    }

    private void loadSettings() {
        textContent = prefs.getString(KEY_TEXT_CONTENT, "Kilo 0+000 - Road Maintenance");
        currentTextColor = prefs.getInt(KEY_TEXT_COLOR, Color.WHITE);
        currentTextSize = prefs.getInt(KEY_TEXT_SIZE, 18);
        currentFontIndex = prefs.getInt(KEY_FONT_INDEX, 0);
        currentBgColor = prefs.getInt(KEY_BG_COLOR, Color.BLACK);
        currentBgAlpha = prefs.getInt(KEY_BG_ALPHA, 50);
        currentOpacity = prefs.getFloat(KEY_OPACITY, 1.0f);
        showDateTime = prefs.getBoolean(KEY_SHOW_DATE_TIME, false);
    }

    private void saveSettings() {
        prefs.edit()
                .putString(KEY_TEXT_CONTENT, textContent)
                .putInt(KEY_TEXT_COLOR, currentTextColor)
                .putInt(KEY_TEXT_SIZE, currentTextSize)
                .putInt(KEY_FONT_INDEX, currentFontIndex)
                .putInt(KEY_BG_COLOR, currentBgColor)
                .putInt(KEY_BG_ALPHA, currentBgAlpha)
                .putFloat(KEY_OPACITY, currentOpacity)
                .putBoolean(KEY_SHOW_DATE_TIME, showDateTime)
                .apply();
    }

    private void updateUIFromSettings() {
        if (editTextContent != null) {
            editTextContent.setText(textContent);
        }
        seekTextSize.setProgress(currentTextSize - 10);
        seekBgAlpha.setProgress(currentBgAlpha);
        if (seekOpacity != null) seekOpacity.setProgress((int)(currentOpacity * 100));
        fontSpinner.setSelection(currentFontIndex, false);
        chkDateTime.setChecked(showDateTime);
        updatePreview();
    }

    private void updatePreview() {
        if (previewTextView == null) return;

        String finalText = textContent;
        if (showDateTime) {
            String dateTime = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.getDefault()).format(new Date());
            finalText += "\n" + dateTime;
        }
        previewTextView.setText(finalText);
        previewTextView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, currentTextSize);
        previewTextView.setTextColor(currentTextColor);
        previewTextView.setBackgroundColor(Color.argb(
                (int) (currentBgAlpha * 2.55f),
                Color.red(currentBgColor),
                Color.green(currentBgColor),
                Color.blue(currentBgColor)));
        previewTextView.setAlpha(currentOpacity);
        previewTextView.setTypeface(typefaces[currentFontIndex], Typeface.NORMAL);
    }

    private void startDateTimeTimerIfNeeded() {
        if (showDateTime) {
            if (dateTimeUpdater == null) {
                dateTimeUpdater = new Runnable() {
                    @Override
                    public void run() {
                        updatePreview();
                        handler.postDelayed(this, 1000);
                    }
                };
            }
            handler.removeCallbacks(dateTimeUpdater);
            handler.post(dateTimeUpdater);
        } else {
            if (dateTimeUpdater != null) {
                handler.removeCallbacks(dateTimeUpdater);
            }
        }
    }

    private void showColorPicker(final boolean isTextColor) {
        String title = isTextColor ? "اختيار لون النص" : "اختيار لون الخلفية";
        int initialColor = isTextColor ? currentTextColor : currentBgColor;

        new ColorPickerDialog.Builder(this)
                .setTitle(title)
                .setPreferenceName("OverlayColorPicker")
                .setPositiveButton("موافق", (ColorEnvelopeListener) (envelope, fromUser) -> {
                    int color = envelope.getColor();
                    if (isTextColor) {
                        currentTextColor = color;
                    } else {
                        currentBgColor = color;
                    }
                    updatePreview();
                })
                .setNegativeButton("إلغاء", (dialogInterface, i) -> dialogInterface.dismiss())
                .attachAlphaSlideBar(false)
                .attachBrightnessSlideBar(true)
                .setBottomSpace(12)
                .show();
    }

    private void saveCurrentAsTemplate() {
        String templateName = textContent.trim();
        if (TextUtils.isEmpty(templateName)) {
            Toast.makeText(this, "أدخل نصًا أولاً", Toast.LENGTH_SHORT).show();
            return;
        }

        Template template = new Template(
                textContent,
                currentTextColor,
                currentTextSize,
                currentFontIndex,
                currentBgColor,
                currentBgAlpha,
                showDateTime
        );

        List<Template> templates = loadTemplates();
        templates.add(template);
        saveTemplates(templates);
        Toast.makeText(this, "تم حفظ القالب", Toast.LENGTH_SHORT).show();
    }

    private void showLoadTemplateDialog() {
        List<Template> templates = loadTemplates();
        if (templates.isEmpty()) {
            Toast.makeText(this, "لا توجد قوالب محفوظة", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[templates.size()];
        for (int i = 0; i < templates.size(); i++) {
            names[i] = templates.get(i).getContent().substring(0, Math.min(30, templates.get(i).getContent().length()));
        }

        new AlertDialog.Builder(this)
                .setTitle("اختر قالبًا")
                .setItems(names, (dialog, which) -> {
                    Template t = templates.get(which);
                    textContent = t.getContent();
                    currentTextColor = t.getTextColor();
                    currentTextSize = t.getTextSize();
                    currentFontIndex = t.getFontIndex();
                    currentBgColor = t.getBgColor();
                    currentBgAlpha = t.getBgAlpha();
                    showDateTime = t.isShowDateTime();

                    updateUIFromSettings();
                    Toast.makeText(this, "تم تحميل القالب", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private List<Template> loadTemplates() {
        String json = prefs.getString(KEY_TEMPLATES, "[]");
        Type listType = new TypeToken<ArrayList<Template>>() {}.getType();
        List<Template> list = gson.fromJson(json, listType);
        return list != null ? list : new ArrayList<>();
    }

    private void saveTemplates(List<Template> templates) {
        String json = gson.toJson(templates);
        prefs.edit().putString(KEY_TEMPLATES, json).apply();
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveSettings(); // حفظ تلقائي عند المغادرة
        if (dateTimeUpdater != null) {
            handler.removeCallbacks(dateTimeUpdater);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }

    /**
     * مستمع السحب البسيط لتحريك النص
     */
    private class DragTouchListener implements View.OnTouchListener {
        float dX, dY;
        @Override
        public boolean onTouch(View view, android.view.MotionEvent event) {
            switch (event.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    dX = view.getX() - event.getRawX();
                    dY = view.getY() - event.getRawY();
                    break;
                case android.view.MotionEvent.ACTION_MOVE:
                    view.animate()
                            .x(event.getRawX() + dX)
                            .y(event.getRawY() + dY)
                            .setDuration(0)
                            .start();
                    break;
                default:
                    return false;
            }
            return true;
        }
    }
}