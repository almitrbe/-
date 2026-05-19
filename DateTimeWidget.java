package com.ex.ex.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DateTimeWidget extends OverlayWidget {
    private Paint textPaint;
    private String dateTimeText = "";
    private SimpleDateFormat sdfDate = new SimpleDateFormat("yyyy/MM/dd", Locale.getDefault());
    private SimpleDateFormat sdfTime = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    public DateTimeWidget(Context context) {
        super(context);
        init();
    }

    public DateTimeWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(14f);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void applyConfig() {
        super.applyConfig();
        if (config != null) {
            textPaint.setColor(config.textColor);
            textPaint.setTextSize(config.textSize);
        }
    }

    public void updateTime() {
        if (config == null) return;
        
        Date now = new Date();
        StringBuilder sb = new StringBuilder();
        
        if (config.showDate) {
            String datePattern = (config.dateFormat != null && !config.dateFormat.isEmpty()) ? config.dateFormat : "yyyy/MM/dd";
            try {
                sdfDate.applyPattern(datePattern);
            } catch (Exception e) {
                sdfDate.applyPattern("yyyy/MM/dd");
            }
            sb.append(sdfDate.format(now));
        }
        
        if (config.showDate && config.showTime) {
            sb.append(" ");
        }
        
        if (config.showTime) {
            String timePattern = (config.timeFormat != null && !config.timeFormat.isEmpty()) ? config.timeFormat : (config.showSeconds ? "HH:mm:ss" : "HH:mm");
            // إذا كان المستخدم قد اختار تنسيقاً معيناً، نستخدمه، وإلا نعتمد على زر إظهار الثواني
            if (config.timeFormat == null || config.timeFormat.isEmpty()) {
                timePattern = config.showSeconds ? "HH:mm:ss" : "HH:mm";
            }
            
            try {
                sdfTime.applyPattern(timePattern);
            } catch (Exception e) {
                sdfTime.applyPattern("HH:mm:ss");
            }
            sb.append(sdfTime.format(now));
        }
        
        dateTimeText = sb.toString();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() == 0 || getHeight() == 0) return;
        updateTime();
        
        // رسم النص مع دعم المحاذاة (افتراضياً بالوسط حالياً داخل الويدجت)
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f - (textPaint.ascent() + textPaint.descent()) / 2;
        canvas.drawText(dateTimeText, cx, cy, textPaint);
    }

    @Override
    public void updateContent() {
        invalidate();
    }

    @Override
    public String getWidgetType() {
        return "DATETIME";
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        String sample = "2000/01/01 00:00:00";
        float width = textPaint.measureText(sample) + 32;
        float height = textPaint.getTextSize() + 24;
        setMeasuredDimension((int) width, (int) height);
    }
}
