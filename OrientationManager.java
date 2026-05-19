package com.ex.ex.managers;

import android.content.Context;
import android.view.OrientationEventListener;
import android.view.Surface;
import android.view.WindowManager;

/**
 * مدير الدوران - يراقب دوران الجهاز ويطبق التغييرات بسلاسة
 */
public class OrientationManager extends OrientationEventListener {
    
    private Context context;
    private int currentOrientation = 0; // 0, 90, 180, 270
    private OnOrientationChangeListener listener;
    
    public interface OnOrientationChangeListener {
        void onOrientationChanged(int orientation);
    }
    
    public OrientationManager(Context context) {
        super(context);
        this.context = context;
    }
    
    @Override
    public void onOrientationChanged(int orientation) {
        if (orientation == ORIENTATION_UNKNOWN) return;
        
        // تحويل الزاوية إلى اتجاه (0, 90, 180, 270)
        int newOrientation;
        if (orientation >= 315 || orientation < 45) {
            newOrientation = 0; // Portrait
        } else if (orientation >= 45 && orientation < 135) {
            newOrientation = 90; // Landscape (left)
        } else if (orientation >= 135 && orientation < 225) {
            newOrientation = 180; // Portrait (upside down)
        } else {
            newOrientation = 270; // Landscape (right)
        }
        
        // إبلاغ المستمع فقط عند التغيير
        if (newOrientation != currentOrientation) {
            currentOrientation = newOrientation;
            
            if (listener != null) {
                listener.onOrientationChanged(newOrientation);
            }
        }
    }
    
    public int getCurrentOrientation() {
        return currentOrientation;
    }
    
    /**
     * الحصول على زاوية الدوران المطلوبة للواجهة
     */
    public float getRotationDegrees() {
        switch (currentOrientation) {
            case 90:
                return -90f;
            case 180:
                return 180f;
            case 270:
                return 90f;
            default:
                return 0f;
        }
    }
    
    /**
     * الحصول على اتجاه الشاشة من WindowManager
     */
    public int getDisplayRotation() {
        WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (wm != null) {
            int rotation = wm.getDefaultDisplay().getRotation();
            switch (rotation) {
                case Surface.ROTATION_90:
                    return 90;
                case Surface.ROTATION_180:
                    return 180;
                case Surface.ROTATION_270:
                    return 270;
                default:
                    return 0;
            }
        }
        return 0;
    }
    
    public void setOnOrientationChangeListener(OnOrientationChangeListener listener) {
        this.listener = listener;
    }
    
    /**
     * بدء المراقبة
     */
    public void start() {
        if (canDetectOrientation()) {
            enable();
        }
    }
    
    /**
     * إيقاف المراقبة
     */
    public void stop() {
        disable();
    }
}
