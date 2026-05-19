package com.ex.ex.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;

public class AltitudeWidget extends OverlayWidget {
    private Paint textPaint;
    private String altitudeText = "Alt: 0 m";

    public AltitudeWidget(Context context) {
        super(context);
        init();
    }

    public AltitudeWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(16f);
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

    public void setAltitude(double meters) {
        altitudeText = String.format("Alt: %.0f m", meters);
        if (config != null) config.content = altitudeText;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() == 0 || getHeight() == 0) return;
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f - (textPaint.ascent() + textPaint.descent()) / 2;
        canvas.drawText(altitudeText, cx, cy, textPaint);
    }

    @Override
    public void updateContent() {
        invalidate();
    }

    @Override
    public String getWidgetType() {
        return "ALTITUDE";
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float width = textPaint.measureText(altitudeText) + 32;
        float height = textPaint.getTextSize() + 24;
        setMeasuredDimension((int) width, (int) height);
    }
}
