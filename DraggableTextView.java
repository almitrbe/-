package com.ex.ex;

import android.content.Context;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import androidx.appcompat.widget.AppCompatTextView;

/**
 * DraggableTextView - نص قابل للسحب والتكبير (متوافق مع activity_main.xml الحالي)
 */
public class DraggableTextView extends AppCompatTextView implements View.OnTouchListener {

    private float dX, dY;
    private ScaleGestureDetector scaleGestureDetector;
    private GestureDetector gestureDetector;
    private float scaleFactor = 1.0f;
    private int currentBackgroundColor = Color.argb(128, 0, 0, 0);

    public DraggableTextView(Context context) {
        super(context);
        init(context);
    }

    public DraggableTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public DraggableTextView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        setOnTouchListener(this);
        scaleGestureDetector = new ScaleGestureDetector(context, new ScaleListener());
        gestureDetector = new GestureDetector(context, new GestureListener());
        
        // تطبيق خلفية افتراضية
        setBackgroundColor(currentBackgroundColor);
        setPadding(16, 8, 16, 8);
    }

    @Override
    public boolean onTouch(View view, MotionEvent event) {
        scaleGestureDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);
        
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                dX = view.getX() - event.getRawX();
                dY = view.getY() - event.getRawY();
                break;

            case MotionEvent.ACTION_MOVE:
                if (event.getPointerCount() == 1) {
                    // Single touch = drag
                    view.animate()
                            .x(event.getRawX() + dX)
                            .y(event.getRawY() + dY)
                            .setDuration(0)
                            .start();
                }
                break;
                
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                return true;
        }
        return true;
    }

    public void setBackgroundAlpha(int alpha) {
        int red = Color.red(currentBackgroundColor);
        int green = Color.green(currentBackgroundColor);
        int blue = Color.blue(currentBackgroundColor);
        currentBackgroundColor = Color.argb(alpha, red, green, blue);
        setBackgroundColor(currentBackgroundColor);
    }

    @Override
    public void setBackgroundColor(int color) {
        currentBackgroundColor = color;
        super.setBackgroundColor(color);
    }

    // Scale gesture listener
    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            scaleFactor *= detector.getScaleFactor();
            scaleFactor = Math.max(0.5f, Math.min(scaleFactor, 5.0f));
            setScaleX(scaleFactor);
            setScaleY(scaleFactor);
            return true;
        }
    }

    // Gesture listener for double tap
    private class GestureListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDoubleTap(MotionEvent e) {
            // يمكن إضافة وظيفة للنقر المزدوج هنا
            return true;
        }
    }
    
    public float getScaleFactor() {
        return scaleFactor;
    }
}
