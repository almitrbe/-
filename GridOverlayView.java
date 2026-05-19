package com.ex.ex.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * شبكة تصوير خفيفة فوق المعاينة فقط.
 * لا يتم تضمينها في الصورة المحفوظة لأن الدمج يعتمد فقط على ويدجتات الـ overlay الحقيقية.
 */
public class GridOverlayView extends View {

    public static final int GRID_NONE = 0;
    public static final int GRID_RULE_OF_THIRDS = 1;
    public static final int GRID_GOLDEN = 2;
    public static final int GRID_DIAGONAL = 3;

    private final Paint majorLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint minorLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private boolean gridEnabled = false;
    private int gridMode = GRID_RULE_OF_THIRDS;

    public GridOverlayView(Context context) {
        super(context);
        init();
    }

    public GridOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public GridOverlayView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        majorLinePaint.setColor(0xCCFFFFFF);
        majorLinePaint.setStyle(Paint.Style.STROKE);
        majorLinePaint.setStrokeWidth(dpToPx(1.2f));

        minorLinePaint.setColor(0x88FFFFFF);
        minorLinePaint.setStyle(Paint.Style.STROKE);
        minorLinePaint.setStrokeWidth(dpToPx(0.8f));

        setWillNotDraw(false);
    }

    public void setGridEnabled(boolean enabled) {
        if (gridEnabled == enabled) return;
        gridEnabled = enabled;
        setVisibility(enabled ? VISIBLE : GONE);
        invalidate();
    }

    public void setGridMode(int mode) {
        gridMode = mode;
        invalidate();
    }

    public boolean isGridEnabled() {
        return gridEnabled;
    }

    public int getGridMode() {
        return gridMode;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!gridEnabled || gridMode == GRID_NONE) return;

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        switch (gridMode) {
            case GRID_GOLDEN:
                drawGoldenGrid(canvas, width, height);
                break;
            case GRID_DIAGONAL:
                drawDiagonalGrid(canvas, width, height);
                break;
            case GRID_RULE_OF_THIRDS:
            default:
                drawRuleOfThirds(canvas, width, height);
                break;
        }
    }

    private void drawRuleOfThirds(Canvas canvas, int width, int height) {
        float thirdW = width / 3f;
        float thirdH = height / 3f;

        canvas.drawLine(thirdW, 0, thirdW, height, majorLinePaint);
        canvas.drawLine(thirdW * 2f, 0, thirdW * 2f, height, majorLinePaint);
        canvas.drawLine(0, thirdH, width, thirdH, majorLinePaint);
        canvas.drawLine(0, thirdH * 2f, width, thirdH * 2f, majorLinePaint);
    }

    private void drawGoldenGrid(Canvas canvas, int width, int height) {
        float golden = 0.6180339887f;
        float x1 = width * (1f - golden);
        float x2 = width * golden;
        float y1 = height * (1f - golden);
        float y2 = height * golden;

        canvas.drawLine(x1, 0, x1, height, majorLinePaint);
        canvas.drawLine(x2, 0, x2, height, majorLinePaint);
        canvas.drawLine(0, y1, width, y1, majorLinePaint);
        canvas.drawLine(0, y2, width, y2, majorLinePaint);

        canvas.drawLine(width / 2f, 0, width / 2f, height, minorLinePaint);
        canvas.drawLine(0, height / 2f, width, height / 2f, minorLinePaint);
    }

    private void drawDiagonalGrid(Canvas canvas, int width, int height) {
        canvas.drawLine(0, 0, width, height, majorLinePaint);
        canvas.drawLine(width, 0, 0, height, majorLinePaint);
        canvas.drawLine(width / 2f, 0, width / 2f, height, minorLinePaint);
        canvas.drawLine(0, height / 2f, width, height / 2f, minorLinePaint);
    }

    private float dpToPx(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }
}
