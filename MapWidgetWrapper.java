package com.ex.ex.widgets;

import android.content.Context;
import android.graphics.Color;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.osmdroid.util.GeoPoint;

import java.util.List;

/** ويدجت الخريطة المبسط - مع معالجة الأخطاء */
public class MapWidgetWrapper extends OverlayWidget {

    private static final String TAG = "MapWidgetWrapper";
    private MapOverlayWidget mapWidget;

    public MapWidgetWrapper(Context context) {
        super(context);
        init(context);
    }

    public MapWidgetWrapper(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        try {
            // محاولة إنشاء الخريطة
            mapWidget = new MapOverlayWidget(context);

            // إعداد التخطيط
            FrameLayout.LayoutParams params =
                    new FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT);

            // إضافة الخريطة للعرض
            addView(mapWidget, params);

            Log.d(TAG, "Map widget initialized successfully");

        } catch (Exception e) {
            Log.e(TAG, "Error initializing map widget", e);

            // إذا حدث خطأ، قم بإنشاء رسالة خطأ بديلة
            TextView errorText = new TextView(context);
            errorText.setText("الخريطة غير متوفرة");
            errorText.setTextColor(Color.RED);
            errorText.setGravity(Gravity.CENTER);
            errorText.setTextSize(16f); // حجم خط مناسب

            FrameLayout.LayoutParams params =
                    new FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT);

            addView(errorText, params);
        }
    }

    public void setCurrentLocation(GeoPoint location) {
        if (mapWidget != null) {
            mapWidget.setCurrentLocation(location);
        }
    }

    public void setRoute(List<GeoPoint> routePoints) {
        if (mapWidget != null) {
            mapWidget.setRoute(routePoints);
        }
    }

    @Override
    public void updateContent() {
        if (mapWidget != null) {
            mapWidget.updateContent();
        }
    }

    @Override
    public String getWidgetType() {
        return "MAP";
    }

    public void onResume() {
        if (mapWidget != null) {
            mapWidget.onResume();
        }
    }

    public void onPause() {
        if (mapWidget != null) {
            mapWidget.onPause();
        }
    }

    public void setStationingEnabled(boolean enabled) {
        if (mapWidget != null) {
            mapWidget.setStationingEnabled(enabled);
        }
    }

    public void setSegmentInterval(float interval) {
        if (mapWidget != null) {
            mapWidget.setSegmentInterval(interval);
        }
    }
}
