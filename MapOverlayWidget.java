package com.ex.ex.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.widget.FrameLayout;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.List;

public class MapOverlayWidget extends FrameLayout {

    private MapView mapView;
    private Polyline routePolyline;
    private Marker currentLocationMarker;
    private GeoPoint currentLocation;
    private com.ex.ex.models.WidgetConfig config;
    private boolean stationingEnabled = false;
    private float segmentInterval = 20.0f;
    private Polyline segmentPolyline;

    public MapOverlayWidget(Context context) {
        super(context);
        initMapWidget(context);
    }

    public MapOverlayWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        initMapWidget(context);
    }

    private void initMapWidget(Context context) {
        Configuration.getInstance()
                .load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));

        mapView = new MapView(context);
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(false);
        mapView.setTilesScaledToDpi(true); // لضمان ظهور البيانات بوضوح على الشاشات العالية
        mapView.getController().setZoom(17.0); // تكبير أكثر قليلاً لرؤية أفضل في الخريطة المصغرة

        FrameLayout.LayoutParams params =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT);
        addView(mapView, params);

        setWillNotDraw(false);
    }

    public com.ex.ex.models.WidgetConfig getConfig() {
        return config;
    }

    protected void applyConfig() {
        if (config == null) return;

        // استخدام الأبعاد الحقيقية للحاوية إذا أمكن، وإلا فاستخدام أبعاد الشاشة
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        
        setX(config.x * screenWidth);
        setY(config.y * screenHeight);
        setScaleX(config.scale);
        setScaleY(config.scale);
        setRotation(config.rotation);
        setAlpha(config.opacity);
        
        applyPositionPreset();
        setVisibility(config.isVisible ? VISIBLE : GONE);
    }

    private void applyPositionPreset() {
        if (config == null || "custom".equals(config.positionPreset)) return;
        
        post(() -> {
            android.view.ViewGroup parent = (android.view.ViewGroup) getParent();
            int parentWidth = (parent != null) ? parent.getWidth() : getResources().getDisplayMetrics().widthPixels;
            int parentHeight = (parent != null) ? parent.getHeight() : getResources().getDisplayMetrics().heightPixels;
            
            if (parentWidth == 0) parentWidth = getResources().getDisplayMetrics().widthPixels;
            if (parentHeight == 0) parentHeight = getResources().getDisplayMetrics().heightPixels;

            int myWidth = getWidth();
            int myHeight = getHeight();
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
            }
            
            setX(newX);
            setY(newY);
            config.x = newX / parentWidth;
            config.y = newY / parentHeight;
        });
    }

    public void setRoute(List<GeoPoint> routePoints) {
        if (mapView == null) return;

        if (routePolyline != null) mapView.getOverlays().remove(routePolyline);
        if (segmentPolyline != null) mapView.getOverlays().remove(segmentPolyline);

        routePolyline = new Polyline(mapView);
        routePolyline.setPoints(routePoints);
        routePolyline.getOutlinePaint().setColor(0xFF0000FF);
        routePolyline.getOutlinePaint().setStrokeWidth(5f);
        mapView.getOverlays().add(routePolyline);

        if (stationingEnabled && segmentInterval > 0) {
            drawStationingSegments(routePoints);
        }

        if (routePoints != null && !routePoints.isEmpty()) {
            mapView.getController().setCenter(routePoints.get(0));
        }

        mapView.invalidate();
    }

    public void setCurrentLocation(GeoPoint location) {
        this.currentLocation = location;

        if (mapView == null) return;

        if (currentLocationMarker == null) {
            currentLocationMarker = new Marker(mapView);
            currentLocationMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            currentLocationMarker.setTitle("موقعك الحالي");
            mapView.getOverlays().add(currentLocationMarker);
        }

        currentLocationMarker.setPosition(location);
        mapView.invalidate();
    }

    public void setMapType(String mapType) {
        if (mapView == null) return;

        switch (mapType.toLowerCase()) {
            case "satellite":
                mapView.setTileSource(TileSourceFactory.USGS_SAT);
                break;
            case "terrain":
                mapView.setTileSource(TileSourceFactory.OPEN_SEAMAP);
                break;
            case "streets":
            default:
                mapView.setTileSource(TileSourceFactory.MAPNIK);
                break;
        }
        mapView.invalidate();
    }

    public void updateContent() {
        if (currentLocation != null) setCurrentLocation(currentLocation);
    }

    public String getWidgetType() {
        return "MAP";
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (config != null) {
            int width = config.getAbsoluteWidth(getResources().getDisplayMetrics().widthPixels);
            int height = config.getAbsoluteHeight(getResources().getDisplayMetrics().heightPixels);

            setMeasuredDimension(width, height);
            mapView.measure(
                    MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
        } else {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (mapView != null) {
            int width = getWidth();
            int height = getHeight();
            mapView.layout(0, 0, width, height);
        }
    }

    public void setSelected(boolean selected) {
        if (selected) {
            setAlpha(1.0f);
        } else {
            if (config != null) setAlpha(config.backgroundAlpha / 255f);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
    }

    public void onResume() {
        if (mapView != null) mapView.onResume();
    }

    public void onPause() {
        if (mapView != null) mapView.onPause();
    }

    public void setConfig(com.ex.ex.models.WidgetConfig config) {
        this.config = config;
        applyConfig();
    }

    public void setStationingEnabled(boolean enabled) {
        this.stationingEnabled = enabled;
        if (mapView != null && routePolyline != null) {
            if (enabled) {
                drawStationingSegments(routePolyline.getPoints());
            } else {
                if (segmentPolyline != null) {
                    mapView.getOverlays().remove(segmentPolyline);
                    mapView.invalidate();
                }
            }
        }
    }

    private void drawStationingSegments(List<GeoPoint> routePoints) {
        if (mapView == null
                || routePoints == null
                || routePoints.size() < 2
                || segmentInterval <= 0) return;

        if (segmentPolyline != null) {
            mapView.getOverlays().remove(segmentPolyline);
        }

        segmentPolyline = new Polyline(mapView);
        segmentPolyline.getOutlinePaint().setColor(0xFFFF0000);
        segmentPolyline.getOutlinePaint().setStrokeWidth(3f);

        List<GeoPoint> segmentPoints = new java.util.ArrayList<>();

        for (int i = 0; i < routePoints.size() - 1; i++) {
            GeoPoint p1 = routePoints.get(i);
            GeoPoint p2 = routePoints.get(i + 1);
            double segmentLength = p1.distanceToAsDouble(p2);

            segmentPoints.add(p1);

            double currentSegmentDistance = 0.0;
            while (currentSegmentDistance + segmentInterval < segmentLength) {
                currentSegmentDistance += segmentInterval;
                double ratio = currentSegmentDistance / segmentLength;
                GeoPoint intermediatePoint =
                        new GeoPoint(
                                p1.getLatitude() + ratio * (p2.getLatitude() - p1.getLatitude()),
                                p1.getLongitude()
                                        + ratio * (p2.getLongitude() - p1.getLongitude()));
                segmentPoints.add(intermediatePoint);
            }
            segmentPoints.add(p2);
        }
        segmentPolyline.setPoints(segmentPoints);
        mapView.getOverlays().add(segmentPolyline);
        mapView.invalidate();
    }

    public void setSegmentInterval(float interval) {
        this.segmentInterval = interval;
        if (stationingEnabled && mapView != null && routePolyline != null) {
            drawStationingSegments(routePolyline.getPoints());
        }
    }
}
