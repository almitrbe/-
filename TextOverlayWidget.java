package com.ex.ex.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.ex.ex.models.WidgetConfig;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * ويدجت النص بعد تحسين القياس والتموضع.
 */
public class TextOverlayWidget extends OverlayWidget {

    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private String[] lines = new String[0];
    private float lineHeight;
    private final int horizontalPaddingPx = dpToPx(16);
    private final int verticalPaddingPx = dpToPx(12);

    public TextOverlayWidget(Context context) {
        super(context);
        initTextWidget();
    }

    public TextOverlayWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        initTextWidget();
    }

    private void initTextWidget() {
        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setColor(0xFFFFFFFF);
        textPaint.setTextSize(spToPx(18));
    }

    @Override
    protected void applyConfig() {
        super.applyConfig();
        if (config == null) return;

        textPaint.setColor(config.textColor);
        textPaint.setTextSize(spToPx(config.textSize));
        try {
            if (config.fontFamily != null && !"default".equals(config.fontFamily)) {
                textPaint.setTypeface(Typeface.create(config.fontFamily, Typeface.NORMAL));
            } else {
                textPaint.setTypeface(Typeface.DEFAULT);
            }
        } catch (Exception ignored) {
            textPaint.setTypeface(Typeface.DEFAULT);
        }

        updateContent();
    }

    @Override
    public void updateContent() {
        if (config == null) return;

        StringBuilder fullContent = new StringBuilder(config.content == null ? "" : config.content.trim());
        if (config.showDate || config.showTime) {
            Date now = new Date();
            if (fullContent.length() > 0) fullContent.append("\n");
            if (config.showDate) {
                String datePattern = (config.dateFormat == null || config.dateFormat.trim().isEmpty())
                        ? "yyyy/MM/dd"
                        : config.dateFormat;
                fullContent.append(formatSafely(now, datePattern, "yyyy/MM/dd"));
            }
            if (config.showDate && config.showTime) fullContent.append(" ");
            if (config.showTime) {
                String timePattern = (config.timeFormat == null || config.timeFormat.trim().isEmpty())
                        ? (config.showSeconds ? "HH:mm:ss" : "HH:mm")
                        : config.timeFormat;
                fullContent.append(formatSafely(now, timePattern, config.showSeconds ? "HH:mm:ss" : "HH:mm"));
            }
        }

        String safeText = fullContent.toString().trim();
        if (safeText.isEmpty()) safeText = " ";
        lines = safeText.split("\\n", -1);

        Paint.FontMetrics fontMetrics = textPaint.getFontMetrics();
        lineHeight = fontMetrics.descent - fontMetrics.ascent;

        int desiredWidth = Math.max(dpToPx(80), (int) Math.ceil(getMaxLineWidth() + (horizontalPaddingPx * 2f)));
        int desiredHeight = Math.max(dpToPx(40), (int) Math.ceil((Math.max(lines.length, 1) * lineHeight) + (verticalPaddingPx * 2f)));

        ViewGroup.LayoutParams params = getLayoutParams();
        if (params == null) {
            params = new FrameLayout.LayoutParams(desiredWidth, desiredHeight);
        } else {
            params.width = desiredWidth;
            params.height = desiredHeight;
        }
        setLayoutParams(params);

        applyPositionPresetIfNeeded();
        requestLayout();
        invalidate();
    }

    private void applyPositionPresetIfNeeded() {
        if (config == null || "custom".equals(config.positionPreset)) return;
        post(
                () -> {
                    ViewGroup parent = (ViewGroup) getParent();
                    if (parent == null) return;
                    int parentWidth = Math.max(parent.getWidth(), getReferenceWidth());
                    int parentHeight = Math.max(parent.getHeight(), getReferenceHeight());
                    int myWidth = Math.max(getWidth(), getMeasuredWidth());
                    int myHeight = Math.max(getHeight(), getMeasuredHeight());
                    float margin = config.marginDp * getResources().getDisplayMetrics().density;

                    float newX = getX();
                    float newY = getY();
                    switch (config.positionPreset) {
                        case "top_right":
                            newX = parentWidth - myWidth - margin;
                            newY = margin;
                            break;
                        case "top_left":
                            newX = margin;
                            newY = margin;
                            break;
                        case "bottom_right":
                            newX = parentWidth - myWidth - margin;
                            newY = parentHeight - myHeight - margin;
                            break;
                        case "bottom_left":
                            newX = margin;
                            newY = parentHeight - myHeight - margin;
                            break;
                        case "top":
                            newX = (parentWidth - myWidth) / 2f;
                            newY = margin;
                            break;
                        case "bottom":
                            newX = (parentWidth - myWidth) / 2f;
                            newY = parentHeight - myHeight - margin;
                            break;
                        case "center":
                            newX = (parentWidth - myWidth) / 2f;
                            newY = (parentHeight - myHeight) / 2f;
                            break;
                        case "left":
                            newX = margin;
                            newY = (parentHeight - myHeight) / 2f;
                            break;
                        case "right":
                            newX = parentWidth - myWidth - margin;
                            newY = (parentHeight - myHeight) / 2f;
                            break;
                    }

                    setX(newX);
                    setY(newY);
                    updateConfigFromView();
                });
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (lines.length == 0) return;
        float x = horizontalPaddingPx;
        float y = verticalPaddingPx - textPaint.ascent();
        for (String line : lines) {
            canvas.drawText(line == null ? "" : line, x, y, textPaint);
            y += lineHeight;
        }
    }

    @Override
    public String getWidgetType() {
        return "TEXT";
    }

    public void setText(String text) {
        if (config == null) return;
        config.content = text;
        updateContent();
    }

    public String getText() {
        return config != null ? config.content : "";
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = Math.max(dpToPx(80), (int) Math.ceil(getMaxLineWidth() + (horizontalPaddingPx * 2f)));
        int height = Math.max(dpToPx(40), (int) Math.ceil((Math.max(lines.length, 1) * Math.max(lineHeight, textPaint.getTextSize())) + (verticalPaddingPx * 2f)));
        setMeasuredDimension(width, height);
    }

    private float getMaxLineWidth() {
        float maxWidth = 0f;
        for (String line : lines) {
            float width = textPaint.measureText(line == null ? "" : line);
            if (width > maxWidth) maxWidth = width;
        }
        return maxWidth;
    }

    private String formatSafely(Date date, String pattern, String fallbackPattern) {
        try {
            return new SimpleDateFormat(pattern, Locale.getDefault()).format(date);
        } catch (Exception ignored) {
            return new SimpleDateFormat(fallbackPattern, Locale.getDefault()).format(date);
        }
    }

    private float spToPx(float sp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics());
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }
}
