package com.ex.ex.models;

import android.graphics.Color;

/**
 * نموذج تكوين الويدجت - يحفظ جميع خصائص الويدجت
 */
public class WidgetConfig {
    
    // الخصائص الأساسية
    public String widgetId;
    public String widgetType;
    
    // الموضع والحجم
    public float x;
    public float y;
    public float width;
    public float height;
    public float rotation;
    public float scale;
    
    // النمط والمظهر
    public int textColor;
    public int backgroundColor;
    public int backgroundAlpha;
    public float textSize;
    public String fontFamily;
    public float opacity;
    
    // المحتوى
    public String content;
    public boolean isVisible;
    public int zIndex;
    
    // بيانات إضافية
    public String extraData;
    
    // إعدادات التموضع
    public String positionPreset = "custom";
    public int marginDp = 16;
    
    // إعدادات الوقت والتاريخ
    public boolean showDate = true;
    public boolean showTime = true;
    public String dateFormat = "yyyy/MM/dd";
    public String timeFormat = "HH:mm:ss";
    public boolean showSeconds = true;

    // === نظام Layers الاحترافي ===
    public boolean isLocked = false;

    // === أسلوب النص (Bold / Italic / Shadow) ===
    public boolean textBold = false;
    public boolean textItalic = false;
    public boolean shadowEnabled = false;
    public float shadowRadius = 4f;
    public int shadowColor = 0x80000000; // أسود شفاف جزئياً
    
    // Constructor
    public WidgetConfig(String widgetId, String widgetType) {
        this.widgetId = widgetId;
        this.widgetType = widgetType;
        
        this.x = 0.1f;
        this.y = 0.8f;
        this.width = 0.4f;
        this.height = 0.15f;
        this.rotation = 0f;
        this.scale = 1.0f;
        
        this.textColor = Color.WHITE;
        this.backgroundColor = Color.argb(128, 0, 0, 0);
        this.backgroundAlpha = 128;
        this.textSize = 16f;
        this.fontFamily = "default";
        this.opacity = 1.0f;
        
        this.content = "";
        this.isVisible = true;
        this.zIndex = 0;
        this.extraData = "{}";
        this.isLocked = false;
    }
    
    // Copy constructor
    public WidgetConfig(WidgetConfig other) {
        this.widgetId = other.widgetId;
        this.widgetType = other.widgetType;
        this.x = other.x;
        this.y = other.y;
        this.width = other.width;
        this.height = other.height;
        this.rotation = other.rotation;
        this.scale = other.scale;
        this.textColor = other.textColor;
        this.backgroundColor = other.backgroundColor;
        this.backgroundAlpha = other.backgroundAlpha;
        this.textSize = other.textSize;
        this.fontFamily = other.fontFamily;
        this.opacity = other.opacity;
        this.content = other.content;
        this.isVisible = other.isVisible;
        this.zIndex = other.zIndex;
        this.extraData = other.extraData;
        this.positionPreset = other.positionPreset;
        this.marginDp = other.marginDp;
        this.showDate = other.showDate;
        this.showTime = other.showTime;
        this.dateFormat = other.dateFormat;
        this.timeFormat = other.timeFormat;
        this.showSeconds = other.showSeconds;
        this.isLocked = other.isLocked;
        this.textBold = other.textBold;
        this.textItalic = other.textItalic;
        this.shadowEnabled = other.shadowEnabled;
        this.shadowRadius = other.shadowRadius;
        this.shadowColor = other.shadowColor;
    }
    
    public int getAbsoluteX(int screenWidth) {
        return (int) (x * screenWidth);
    }
    
    public int getAbsoluteY(int screenHeight) {
        return (int) (y * screenHeight);
    }
    
    public int getAbsoluteWidth(int screenWidth) {
        return (int) (width * screenWidth);
    }
    
    public int getAbsoluteHeight(int screenHeight) {
        return (int) (height * screenHeight);
    }
    
    public void setRelativePosition(float x, float y, int screenWidth, int screenHeight) {
        this.x = x / screenWidth;
        this.y = y / screenHeight;
    }
}
