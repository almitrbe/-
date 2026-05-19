package com.ex.ex.managers;

import android.content.Context;
import android.graphics.Rect;
import android.util.Log;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;

import com.ex.ex.models.WidgetConfig;
import com.ex.ex.widgets.CompassWidget;
import com.ex.ex.widgets.DateTimeWidget;
import com.ex.ex.widgets.OverlayWidget;
import com.ex.ex.widgets.SnapGuideOverlay;
import com.ex.ex.widgets.StationWidget;
import com.ex.ex.widgets.TextOverlayWidget;

import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * مدير الويدجتات الاحترافي
 * يدعم: TEXT / COMPASS / STATION / DATETIME
 * نظام Layers كامل: قفل، إخفاء، ترتيب Z، شفافية
 * نظام Snap احترافي
 */
public class WidgetManager {

    private static final String TAG = "WidgetManager";

    private final Context context;
    private final ViewGroup containerView;
    private final Map<String, OverlayWidget> widgets = new HashMap<>();
    private OverlayWidget selectedWidget;
    private OnWidgetChangeListener changeListener;
    private int nextZIndex = 1;
    private SnapGuideOverlay snapGuideOverlay;

    public interface OnWidgetChangeListener {
        void onWidgetAdded(OverlayWidget widget);
        void onWidgetRemoved(OverlayWidget widget);
        void onWidgetUpdated(OverlayWidget widget);
        void onWidgetSelected(OverlayWidget widget);
    }

    public WidgetManager(Context context, ViewGroup containerView) {
        this.context = context;
        this.containerView = containerView;
    }

    public OverlayWidget addWidget(WidgetConfig config) {
        OverlayWidget widget = createWidget(config);
        if (widget == null) return null;

        if (config.zIndex == 0) {
            config.zIndex = nextZIndex++;
        }

        widgets.put(config.widgetId, widget);
        containerView.addView(widget);
        widget.setConfig(config);
        widget.bringToFront();

        // Apply initial layer state
        if (config.isLocked) widget.setLayerLocked(true);
        if (!config.isVisible) widget.setLayerHidden(true);

        // Attach snap guide overlay for visual alignment feedback
        if (snapGuideOverlay != null) {
            widget.setSnapGuideOverlay(snapGuideOverlay);
        }

        widget.setOnWidgetInteractionListener(
                new OverlayWidget.OnWidgetInteractionListener() {
                    @Override
                    public void onWidgetMoved(OverlayWidget w) {
                        syncWidgetConfigWithView(w);
                        if (changeListener != null) changeListener.onWidgetUpdated(w);
                    }

                    @Override
                    public void onWidgetScaled(OverlayWidget w) {
                        syncWidgetConfigWithView(w);
                        if (changeListener != null) changeListener.onWidgetUpdated(w);
                    }

                    @Override
                    public void onWidgetRotated(OverlayWidget w) {
                        syncWidgetConfigWithView(w);
                        if (changeListener != null) changeListener.onWidgetUpdated(w);
                    }

                    @Override
                    public void onWidgetDoubleTap(OverlayWidget w) {}

                    @Override
                    public void onWidgetSelected(OverlayWidget w) {
                        selectWidget(w);
                    }
                });

        if (changeListener != null) changeListener.onWidgetAdded(widget);
        return widget;
    }

    private OverlayWidget createWidget(WidgetConfig config) {
        try {
            switch (config.widgetType) {
                case "TEXT":
                    return new TextOverlayWidget(context);
                case "COMPASS":
                    return new CompassWidget(context);
                case "STATION":
                    return new StationWidget(context);
                case "DATETIME":
                    return new DateTimeWidget(context);
                default:
                    Log.w(TAG, "Unsupported widget type: " + config.widgetType);
                    config.widgetType = "TEXT";
                    return new TextOverlayWidget(context);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error creating widget of type: " + config.widgetType, e);
            config.widgetType = "TEXT";
            return new TextOverlayWidget(context);
        }
    }

    // ─────────────────────────────────────────────────
    //  LAYER SYSTEM
    // ─────────────────────────────────────────────────

    /**
     * قفل / فتح طبقة - Widget مقفول لا يمكن تحريكه
     */
    public void setWidgetLocked(String widgetId, boolean locked) {
        OverlayWidget widget = widgets.get(widgetId);
        if (widget == null) return;
        widget.setLayerLocked(locked);
        WidgetConfig config = widget.getConfig();
        if (config != null) config.isLocked = locked;
        if (changeListener != null) changeListener.onWidgetUpdated(widget);
    }

    public boolean isWidgetLocked(String widgetId) {
        OverlayWidget widget = widgets.get(widgetId);
        return widget != null && widget.isLayerLocked();
    }

    /**
     * إخفاء / إظهار طبقة
     */
    public void setWidgetVisible(String widgetId, boolean visible) {
        OverlayWidget widget = widgets.get(widgetId);
        if (widget == null) return;
        widget.setLayerHidden(!visible);
        WidgetConfig config = widget.getConfig();
        if (config != null) config.isVisible = visible;
        if (changeListener != null) changeListener.onWidgetUpdated(widget);
    }

    /**
     * تغيير شفافية الطبقة
     */
    public void setWidgetOpacity(String widgetId, float opacity) {
        OverlayWidget widget = widgets.get(widgetId);
        if (widget == null) return;
        widget.setLayerOpacity(opacity);
        WidgetConfig config = widget.getConfig();
        if (config != null) config.opacity = opacity;
        if (changeListener != null) changeListener.onWidgetUpdated(widget);
    }

    /**
     * إرسال الطبقة إلى الأمام
     */
    public void bringWidgetToFront(String widgetId) {
        OverlayWidget widget = widgets.get(widgetId);
        if (widget == null) return;
        widget.bringLayerToFront();
        // Update zIndex of all widgets
        recomputeZIndices();
        if (changeListener != null) changeListener.onWidgetUpdated(widget);
    }

    /**
     * إرسال الطبقة إلى الخلف
     */
    public void sendWidgetToBack(String widgetId) {
        OverlayWidget widget = widgets.get(widgetId);
        if (widget == null) return;
        widget.sendLayerToBack();
        recomputeZIndices();
        if (changeListener != null) changeListener.onWidgetUpdated(widget);
    }

    /**
     * إعادة ترقيم Z-Index بناءً على ترتيب الـ Views
     */
    private void recomputeZIndices() {
        int count = containerView.getChildCount();
        for (int i = 0; i < count; i++) {
            android.view.View child = containerView.getChildAt(i);
            if (child instanceof OverlayWidget) {
                OverlayWidget w = (OverlayWidget) child;
                if (w.getConfig() != null) w.getConfig().zIndex = i;
            }
        }
    }

    // ─────────────────────────────────────────────────
    //  SELECTION
    // ─────────────────────────────────────────────────

    public void selectWidget(OverlayWidget widget) {
        if (selectedWidget != null) selectedWidget.setSelected(false);
        selectedWidget = widget;
        if (selectedWidget != null) {
            selectedWidget.setSelected(true);
            if (!selectedWidget.isLayerLocked()) {
                selectedWidget.bringToFront();
            }
        }
        if (changeListener != null) changeListener.onWidgetSelected(widget);
    }

    public void deselectAll() {
        selectWidget(null);
    }

    public OverlayWidget getSelectedWidget() {
        return selectedWidget;
    }

    // ─────────────────────────────────────────────────
    //  SYNC
    // ─────────────────────────────────────────────────

    public void syncAllWidgetConfigs() {
        for (OverlayWidget widget : widgets.values()) {
            syncWidgetConfigWithView(widget);
        }
    }

    public void syncWidgetConfigWithView(OverlayWidget widget) {
        if (widget == null || widget.getConfig() == null) return;
        int containerWidth = Math.max(containerView.getWidth(), 1);
        int containerHeight = Math.max(containerView.getHeight(), 1);

        WidgetConfig config = widget.getConfig();
        config.x = clamp01(widget.getX() / containerWidth);
        config.y = clamp01(widget.getY() / containerHeight);
        config.width = clampPositive((widget.getWidth() * widget.getScaleX()) / containerWidth, config.width);
        config.height = clampPositive((widget.getHeight() * widget.getScaleY()) / containerHeight, config.height);
        config.scale = widget.getScaleX();
        config.rotation = widget.getRotation();
    }

    // ─────────────────────────────────────────────────
    //  QUERIES
    // ─────────────────────────────────────────────────

    public Map<String, Rect> getWidgetBounds() {
        Map<String, Rect> bounds = new HashMap<>();
        for (OverlayWidget widget : widgets.values()) {
            if (widget.getWidth() > 0 && widget.getHeight() > 0) {
                bounds.put(
                        widget.getConfig().widgetId,
                        new Rect(widget.getLeft(), widget.getTop(), widget.getRight(), widget.getBottom()));
            }
        }
        return bounds;
    }

    public OverlayWidget getWidgetById(String widgetId) {
        return widgets.get(widgetId);
    }

    public List<OverlayWidget> getAllWidgets() {
        return new ArrayList<>(widgets.values());
    }

    public List<OverlayWidget> getSortedWidgets() {
        List<OverlayWidget> list = new ArrayList<>(widgets.values());
        Collections.sort(list, Comparator.comparingInt(w -> w.getConfig().zIndex));
        return list;
    }

    // ─────────────────────────────────────────────────
    //  CONTENT UPDATE
    // ─────────────────────────────────────────────────

    public void updateAllWidgets() {
        for (OverlayWidget widget : widgets.values()) {
            widget.updateContent();
            syncWidgetConfigWithView(widget);
        }
    }

    public void updateMapLocation(GeoPoint location) {
        // الخريطة غير مفعّلة في الواجهة الأساسية
    }

    public void updateRoute(List<GeoPoint> routePoints) {
        // مسار الطريق يُعالج خارجياً
    }

    public void updateCompassHeading(float heading) {
        for (OverlayWidget widget : widgets.values()) {
            if (widget instanceof CompassWidget) {
                ((CompassWidget) widget).setHeading(heading);
            }
        }
    }

    public void updateStation(double distanceInMeters) {
        for (OverlayWidget widget : widgets.values()) {
            if (widget instanceof StationWidget) {
                ((StationWidget) widget).setStation(distanceInMeters);
            }
        }
    }

    public void setWidgetsVisible(boolean visible) {
        for (OverlayWidget widget : widgets.values()) {
            widget.getConfig().isVisible = visible;
            widget.setVisibility(visible ? OverlayWidget.VISIBLE : OverlayWidget.GONE);
        }
    }

    // ─────────────────────────────────────────────────
    //  PERSISTENCE
    // ─────────────────────────────────────────────────

    public List<WidgetConfig> saveConfigs() {
        syncAllWidgetConfigs();
        List<WidgetConfig> configs = new ArrayList<>();
        for (OverlayWidget widget : widgets.values()) {
            configs.add(new WidgetConfig(widget.getConfig()));
        }
        return configs;
    }

    public void loadConfigs(List<WidgetConfig> configs) {
        clearAll();
        if (configs == null) return;
        for (WidgetConfig config : configs) {
            addWidget(config);
        }
    }

    public void clearAll() {
        List<String> ids = new ArrayList<>(widgets.keySet());
        for (String id : ids) {
            removeWidget(id);
        }
    }

    public void removeWidget(String widgetId) {
        OverlayWidget widget = widgets.get(widgetId);
        if (widget == null) return;
        containerView.removeView(widget);
        widgets.remove(widgetId);
        if (widget == selectedWidget) selectedWidget = null;
        if (changeListener != null) changeListener.onWidgetRemoved(widget);
    }

    public void setOnWidgetChangeListener(OnWidgetChangeListener listener) {
        this.changeListener = listener;
    }

    // ─────────────────────────────────────────────────
    //  POSITION PRESETS
    // ─────────────────────────────────────────────────

    /**
     * يُطبّق موضعاً ثابتاً على الـ Widget مع أنيميشن سلس.
     * preset: 0=أعلى يسار، 1=أعلى وسط، 2=أعلى يمين،
     *         3=أسفل يسار، 4=أسفل وسط، 5=أسفل يمين
     */
    public void applyPositionPreset(String widgetId, int preset) {
        OverlayWidget widget = widgets.get(widgetId);
        if (widget == null || widget.getConfig() == null) return;

        syncWidgetConfigWithView(widget);
        WidgetConfig cfg = widget.getConfig();

        int cW = Math.max(containerView.getWidth(), 1);
        int cH = Math.max(containerView.getHeight(), 1);

        // Actual widget size in pixels (considering scale)
        float wPx = Math.max(widget.getWidth(), 1) * widget.getScaleX();
        float hPx = Math.max(widget.getHeight(), 1) * widget.getScaleY();
        // Normalized size
        float normW = wPx / cW;
        float normH = hPx / cH;

        float margin = 0.02f;
        float bottomY = 1f - normH - 0.14f; // فوق شريط التحكم السفلي

        float x, y;
        switch (preset) {
            case 0:  x = margin;               y = margin;  break; // TL
            case 1:  x = (1f - normW) / 2f;   y = margin;  break; // TC
            case 2:  x = 1f - normW - margin;  y = margin;  break; // TR
            case 3:  x = margin;               y = bottomY; break; // BL
            case 4:  x = (1f - normW) / 2f;   y = bottomY; break; // BC
            case 5:  x = 1f - normW - margin;  y = bottomY; break; // BR
            default: return;
        }

        cfg.x = clamp01(x);
        cfg.y = clamp01(y);
        cfg.positionPreset = presetName(preset);

        float finalX = cfg.x * cW;
        float finalY = cfg.y * cH;

        widget.animate()
                .x(finalX).y(finalY)
                .setDuration(380)
                .setInterpolator(new OvershootInterpolator(1.8f))
                .start();

        if (changeListener != null) changeListener.onWidgetUpdated(widget);
    }

    private String presetName(int preset) {
        switch (preset) {
            case 0: return "top_left";
            case 1: return "top_center";
            case 2: return "top_right";
            case 3: return "bottom_left";
            case 4: return "bottom_center";
            case 5: return "bottom_right";
            default: return "custom";
        }
    }

    // ─────────────────────────────────────────────────
    //  DUPLICATE
    // ─────────────────────────────────────────────────

    /**
     * ينسخ الـ Widget بإزاحة بسيطة
     */
    public OverlayWidget duplicateWidget(String widgetId) {
        OverlayWidget original = widgets.get(widgetId);
        if (original == null || original.getConfig() == null) return null;

        syncWidgetConfigWithView(original);
        WidgetConfig orig = original.getConfig();

        WidgetConfig newCfg = new WidgetConfig(
                orig.widgetId + "_copy_" + System.currentTimeMillis(),
                orig.widgetType);
        newCfg.x             = clamp01(orig.x + 0.04f);
        newCfg.y             = clamp01(orig.y + 0.04f);
        newCfg.width         = orig.width;
        newCfg.height        = orig.height;
        newCfg.scale         = orig.scale;
        newCfg.rotation      = orig.rotation;
        newCfg.opacity       = orig.opacity;
        newCfg.textColor     = orig.textColor;
        newCfg.backgroundColor  = orig.backgroundColor;
        newCfg.backgroundAlpha  = orig.backgroundAlpha;
        newCfg.textSize      = orig.textSize;
        newCfg.content       = orig.content;
        newCfg.showDate      = orig.showDate;
        newCfg.showTime      = orig.showTime;
        newCfg.showSeconds   = orig.showSeconds;
        newCfg.dateFormat    = orig.dateFormat;
        newCfg.timeFormat    = orig.timeFormat;
        newCfg.fontFamily    = orig.fontFamily;
        newCfg.isVisible     = true;
        newCfg.isLocked      = false;
        newCfg.zIndex        = nextZIndex++;
        newCfg.positionPreset = "custom";

        return addWidget(newCfg);
    }

    /**
     * يُضيف طبقة نص جديدة في وسط الشاشة
     */
    public OverlayWidget addNewTextLayer() {
        WidgetConfig cfg = new WidgetConfig("text_new_" + System.currentTimeMillis(), "TEXT");
        cfg.x       = 0.3f;
        cfg.y       = 0.45f;
        cfg.width   = 0.4f;
        cfg.height  = 0.1f;
        cfg.scale   = 1f;
        cfg.opacity = 1f;
        cfg.zIndex  = nextZIndex++;
        cfg.content = "نص جديد";
        cfg.isVisible = true;
        return addWidget(cfg);
    }

    public void setSnapGuideOverlay(SnapGuideOverlay overlay) {
        this.snapGuideOverlay = overlay;
        for (OverlayWidget widget : widgets.values()) {
            widget.setSnapGuideOverlay(overlay);
        }
    }

    public int getContainerWidth() {
        return containerView.getWidth();
    }

    public int getContainerHeight() {
        return containerView.getHeight();
    }

    public void onResume() {
        // لا يوجد حالياً ويدجتات تحتاج onResume
    }

    public void onPause() {
        // لا يوجد حالياً ويدجتات تحتاج onPause
    }

    // ─────────────────────────────────────────────────
    //  HELPERS
    // ─────────────────────────────────────────────────

    private float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private float clampPositive(float value, float fallback) {
        if (value > 0f) return value;
        return fallback > 0f ? fallback : 0.1f;
    }
}
