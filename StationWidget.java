package com.ex.ex.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;

/**
 * ويدجت المحطة الكيلومترية - يعرض الموقع الحالي على المسار
 */
public class StationWidget extends OverlayWidget {
    
    private Paint stationPaint;
    private String stationText = "Sta: 0+000";
    
    public StationWidget(Context context) {
        super(context);
        initStation();
    }
    
    public StationWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        initStation();
    }
    
    private void initStation() {
        stationPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        stationPaint.setTextSize(24f);
        stationPaint.setColor(Color.YELLOW);
        stationPaint.setFakeBoldText(true);
        stationPaint.setTextAlign(Paint.Align.CENTER);
    }
    
    @Override
    protected void applyConfig() {
        super.applyConfig();
        
        if (config != null) {
            stationPaint.setColor(config.textColor);
            stationPaint.setTextSize(config.textSize * 1.5f); // أكبر قليلاً
            
            if (config.content != null && !config.content.isEmpty()) {
                stationText = config.content;
            }
        }
    }
    
    public void setStation(double distanceInMeters) {
        stationText = "Sta: " + com.ex.ex.RoadStationingCalculator.formatStation(distanceInMeters);
        
        if (config != null) {
            config.content = stationText;
        }
        
        invalidate();
    }
    
    public void setStationText(String text) {
        this.stationText = text;
        if (config != null) {
            config.content = text;
        }
        invalidate();
    }
    
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        
        int width = getWidth();
        int height = getHeight();
        
        if (width == 0 || height == 0) return;
        
        float centerX = width / 2f;
        float centerY = height / 2f - stationPaint.ascent() / 2;
        
        canvas.drawText(stationText, centerX, centerY, stationPaint);
    }
    
    @Override
    public void updateContent() {
        invalidate();
    }
    
    @Override
    public String getWidgetType() {
        return "STATION";
    }
    
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float textWidth = stationPaint.measureText(stationText);
        int width = (int) (textWidth + 40);
        int height = (int) (stationPaint.getTextSize() + 30);
        
        setMeasuredDimension(width, height);
    }
}
