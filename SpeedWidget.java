package com.ex.ex.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;

public class SpeedWidget extends OverlayWidget {
    private Paint textPaint;
    private String speedText = "0.0 km/h";
    private float currentSpeed = 0f;

    public SpeedWidget(Context context) {
        super(context);
        init();
    }

    public SpeedWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(18f);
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

    public void setSpeed(float metersPerSecond) {
        currentSpeed = metersPerSecond * 3.6f; // تحويل إلى كم/س
        speedText = String.format("%.1f km/h", currentSpeed);
        if (config != null) config.content = speedText;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() == 0 || getHeight() == 0) return;
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f - (textPaint.ascent() + textPaint.descent()) / 2;
        canvas.drawText(speedText, cx, cy, textPaint);
    }

    @Override
    public void updateContent() {
        invalidate();
    }

    @Override
    public String getWidgetType() {
        return "SPEED";
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float width = textPaint.measureText(speedText) + 32;
        float height = textPaint.getTextSize() + 24;
        setMeasuredDimension((int) width, (int) height);
    }
}
