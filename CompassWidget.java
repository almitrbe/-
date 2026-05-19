package com.ex.ex.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.util.TypedValue;

/**
 * بوصلة خفيفة بدون إنشاء كائنات جديدة داخل onDraw.
 */
public class CompassWidget extends OverlayWidget {

    private final Paint compassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path needlePath = new Path();

    private float currentHeading = 0f;

    public CompassWidget(Context context) {
        super(context);
        initCompass();
    }

    public CompassWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        initCompass();
    }

    private void initCompass() {
        compassPaint.setStyle(Paint.Style.STROKE);
        compassPaint.setStrokeWidth(dpToPx(2f));
        compassPaint.setColor(Color.WHITE);

        needlePaint.setStyle(Paint.Style.FILL);
        needlePaint.setColor(Color.RED);

        textPaint.setTextSize(spToPx(13f));
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    @Override
    protected void applyConfig() {
        super.applyConfig();
        if (config != null) {
            compassPaint.setColor(config.textColor);
            textPaint.setColor(config.textColor);
        }
    }

    public void setHeading(float heading) {
        currentHeading = heading;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        float centerX = width / 2f;
        float centerY = height / 2f;
        float radius = Math.max(10f, Math.min(centerX, centerY) - dpToPx(18f));

        canvas.drawCircle(centerX, centerY, radius, compassPaint);

        canvas.save();
        canvas.rotate(-currentHeading, centerX, centerY);
        canvas.drawText("N", centerX, centerY - radius + dpToPx(18f), textPaint);
        canvas.drawText("S", centerX, centerY + radius - dpToPx(6f), textPaint);
        canvas.drawText("E", centerX + radius - dpToPx(10f), centerY + dpToPx(4f), textPaint);
        canvas.drawText("W", centerX - radius + dpToPx(10f), centerY + dpToPx(4f), textPaint);

        needlePath.reset();
        needlePath.moveTo(centerX, centerY - radius + dpToPx(24f));
        needlePath.lineTo(centerX - dpToPx(8f), centerY + dpToPx(4f));
        needlePath.lineTo(centerX + dpToPx(8f), centerY + dpToPx(4f));
        needlePath.close();
        canvas.drawPath(needlePath, needlePaint);
        canvas.restore();

        canvas.drawText(String.format("%.0f°", currentHeading), centerX, centerY + radius + dpToPx(20f), textPaint);
    }

    @Override
    public void updateContent() {
        invalidate();
    }

    @Override
    public String getWidgetType() {
        return "COMPASS";
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = dpToPx(120f);
        setMeasuredDimension(size, size);
    }

    private int dpToPx(float dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private float spToPx(float sp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics());
    }
}
