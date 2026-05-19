package com.ex.ex.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.ex.ex.managers.WidgetManager;
import com.ex.ex.models.WidgetConfig;

/**
 * لوحة تحكم Layers الاحترافية — التصميم المحدَّث
 *
 * <p>المحتوى: • شريط العنوان + زر الإغلاق • شريط الشفافية • شبكة مواضع ثابتة 2×3 (أعلى/أسفل ×
 * يسار/وسط/يمين) • صف أزرار الإجراءات: حذف / إخفاء / قفل / نسخ / جديدة
 */
public class LayersPanelView extends FrameLayout {

    // ─────────────────────────────────────────────────
    //  INTERFACE
    // ─────────────────────────────────────────────────

    public interface OnLayerActionListener {
        void onLayerLockToggled(String widgetId, boolean locked);

        void onLayerVisibilityToggled(String widgetId, boolean visible);

        void onLayerOpacityChanged(String widgetId, float opacity);

        void onLayerDeleted(String widgetId);

        void onLayerDuplicated(String widgetId);

        void onNewLayerRequested(String currentWidgetId);

        void onPositionPresetSelected(String widgetId, int preset);
    }

    // preset indices
    public static final int PRESET_TOP_LEFT = 0;
    public static final int PRESET_TOP_CENTER = 1;
    public static final int PRESET_TOP_RIGHT = 2;
    public static final int PRESET_BOTTOM_LEFT = 3;
    public static final int PRESET_BOTTOM_CENTER = 4;
    public static final int PRESET_BOTTOM_RIGHT = 5;

    // ─────────────────────────────────────────────────
    //  STATE
    // ─────────────────────────────────────────────────

    private WidgetManager widgetManager;
    private OnLayerActionListener actionListener;
    private String currentWidgetId;
    private boolean isShowing = false;

    // UI refs
    private TextView titleText;
    private SeekBar opacitySeekBar;
    private TextView txtLockIcon, txtVisibilityIcon;
    private LinearLayout btnLock, btnVisibility, btnDelete, btnDuplicate, btnNewLayer;
    private final LinearLayout[] presetBtns = new LinearLayout[6];

    // ─────────────────────────────────────────────────
    //  CONSTRUCTORS
    // ─────────────────────────────────────────────────

    public LayersPanelView(Context context) {
        super(context);
        build(context);
    }

    public LayersPanelView(Context context, AttributeSet attrs) {
        super(context, attrs);
        build(context);
    }

    // ─────────────────────────────────────────────────
    //  BUILD
    // ─────────────────────────────────────────────────

    private void build(Context ctx) {
        float d = ctx.getResources().getDisplayMetrics().density;

        // Panel background (rounded top corners)
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF0101010);
        bg.setCornerRadii(new float[] {22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
        bg.setStroke(1, 0x25FFFFFF);
        setBackground(bg);
        setElevation(10 * d);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        addView(
                root,
                new FrameLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(
                buildHandle(ctx, d),
                row(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(
                buildTitleRow(ctx, d),
                row(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(divider(ctx), row(android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1));
        root.addView(
                buildOpacityRow(ctx, d),
                row(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(divider(ctx), row(android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1));
        root.addView(
                buildPresetsSection(ctx, d),
                row(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(divider(ctx), row(android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1));
        root.addView(
                buildActionsRow(ctx, d),
                row(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));

        // Start hidden below screen
        setVisibility(INVISIBLE);
        setAlpha(0f);
        setTranslationY(400f);
    }

    // ── Drag Handle ──────────────────────────────────
    private View buildHandle(Context ctx, float d) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setGravity(Gravity.CENTER);
        ll.setPadding(0, (int) (10 * d), 0, (int) (4 * d));
        View handle = new View(ctx);
        GradientDrawable hbg = new GradientDrawable();
        hbg.setColor(0x35FFFFFF);
        hbg.setCornerRadius(3 * d);
        handle.setBackground(hbg);
        ll.addView(handle, new LinearLayout.LayoutParams((int) (36 * d), (int) (4 * d)));
        return ll;
    }

    // ── Title Row ────────────────────────────────────
    private LinearLayout buildTitleRow(Context ctx, float d) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding((int) (14 * d), (int) (4 * d), (int) (12 * d), (int) (10 * d));

        titleText = new TextView(ctx);
        titleText.setText("طبقة");
        titleText.setTextColor(Color.WHITE);
        titleText.setTextSize(14f);
        titleText.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        row.addView(
                titleText,
                new LinearLayout.LayoutParams(
                        0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView close = new TextView(ctx);
        close.setText("✕");
        close.setTextColor(0x70FFFFFF);
        close.setTextSize(17f);
        close.setPadding((int) (10 * d), (int) (4 * d), (int) (6 * d), (int) (4 * d));
        close.setOnClickListener(v -> hidePanel());
        row.addView(close);
        return row;
    }

    // ── Opacity Row ──────────────────────────────────
    private LinearLayout buildOpacityRow(Context ctx, float d) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding((int) (16 * d), (int) (8 * d), (int) (16 * d), (int) (8 * d));

        TextView lbl = new TextView(ctx);
        lbl.setText("الشفافية");
        lbl.setTextColor(0x80FFFFFF);
        lbl.setTextSize(12f);
        row.addView(
                lbl,
                new LinearLayout.LayoutParams(
                        (int) (60 * d), android.view.ViewGroup.LayoutParams.WRAP_CONTENT));

        opacitySeekBar = new SeekBar(ctx);
        opacitySeekBar.setMax(100);
        opacitySeekBar.setProgress(100);
        LinearLayout.LayoutParams sp =
                new LinearLayout.LayoutParams(
                        0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sp.leftMargin = (int) (8 * d);
        opacitySeekBar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar s, int p, boolean user) {
                        if (!user || currentWidgetId == null || widgetManager == null) return;
                        float op = Math.max(0.05f, p / 100f);
                        widgetManager.setWidgetOpacity(currentWidgetId, op);
                        if (actionListener != null)
                            actionListener.onLayerOpacityChanged(currentWidgetId, op);
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar s) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar s) {}
                });
        row.addView(opacitySeekBar, sp);
        return row;
    }

    // ── Position Presets Section ──────────────────────
    private LinearLayout buildPresetsSection(Context ctx, float d) {
        LinearLayout section = new LinearLayout(ctx);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));

        // Header
        TextView hdr = new TextView(ctx);
        hdr.setText("مواضع ثابتة");
        hdr.setTextColor(0x60FFFFFF);
        hdr.setTextSize(11f);
        hdr.setGravity(Gravity.END);
        hdr.setPadding(0, 0, (int) (4 * d), (int) (8 * d));
        section.addView(
                hdr,
                row(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));

        // Row 1 (top presets)
        LinearLayout row1 = new LinearLayout(ctx);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.CENTER);

        // Row 2 (bottom presets)
        LinearLayout row2 = new LinearLayout(ctx);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams row2Params =
                row(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        row2Params.topMargin = (int) (8 * d);

        String[] labels = {
            "أعلى يسار", "أعلى وسط", "أعلى يمين", "أسفل يسار", "أسفل وسط", "أسفل يمين"
        };
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(0, (int) (72 * d), 1f);
        btnParams.setMargins((int) (4 * d), 0, (int) (4 * d), 0);

        for (int i = 0; i < 6; i++) {
            presetBtns[i] = makePresetBtn(ctx, d, i, labels[i]);
            if (i < 3) row1.addView(presetBtns[i], btnParams);
            else row2.addView(presetBtns[i], new LinearLayout.LayoutParams(btnParams));
        }

        section.addView(
                row1,
                row(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        section.addView(row2, row2Params);
        return section;
    }

    private LinearLayout makePresetBtn(Context ctx, float d, int preset, String label) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setGravity(Gravity.CENTER);
        ll.setClickable(true);
        ll.setFocusable(true);
        ll.setPadding((int) (4 * d), (int) (6 * d), (int) (4 * d), (int) (6 * d));

        GradientDrawable pbg = new GradientDrawable();
        pbg.setColor(0x18FFFFFF);
        pbg.setCornerRadius(10 * d);
        pbg.setStroke(1, 0x20FFFFFF);
        ll.setBackground(pbg);

        // Mini visual indicator
        PositionIndicatorView indicator = new PositionIndicatorView(ctx, preset);
        ll.addView(indicator, new LinearLayout.LayoutParams((int) (48 * d), (int) (34 * d)));

        // Label
        TextView lbl = new TextView(ctx);
        lbl.setText(label);
        lbl.setTextColor(0x75FFFFFF);
        lbl.setTextSize(9f);
        lbl.setGravity(Gravity.CENTER);
        lbl.setClickable(false);
        LinearLayout.LayoutParams lblParams =
                new LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        lblParams.topMargin = (int) (4 * d);
        ll.addView(lbl, lblParams);

        ll.setOnClickListener(v -> onPresetClick(preset, ll));
        return ll;
    }

    // ── Actions Row ──────────────────────────────────
    private LinearLayout buildActionsRow(Context ctx, float d) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (22 * d));

        btnDelete = makeActionBtn(ctx, d, "🗑", "حذف");
        btnVisibility = makeActionBtn(ctx, d, "👁", "إخفاء");
        btnLock = makeActionBtn(ctx, d, "🔒", "قفل");
        btnDuplicate = makeActionBtn(ctx, d, "📋", "نسخ");
        btnNewLayer = makeActionBtn(ctx, d, "➕", "جديدة");

        txtLockIcon = (TextView) btnLock.getChildAt(0);
        txtVisibilityIcon = (TextView) btnVisibility.getChildAt(0);

        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, (int) (62 * d), 1f);
        bp.setMargins((int) (3 * d), 0, (int) (3 * d), 0);

        row.addView(btnDelete, bp);
        row.addView(btnVisibility, new LinearLayout.LayoutParams(bp));
        row.addView(btnLock, new LinearLayout.LayoutParams(bp));
        row.addView(btnDuplicate, new LinearLayout.LayoutParams(bp));
        row.addView(btnNewLayer, new LinearLayout.LayoutParams(bp));

        btnDelete.setOnClickListener(v -> onDeleteClick());
        btnVisibility.setOnClickListener(v -> onVisibilityClick());
        btnLock.setOnClickListener(v -> onLockClick());
        btnDuplicate.setOnClickListener(v -> onDuplicateClick());
        btnNewLayer.setOnClickListener(v -> onNewLayerClick());

        return row;
    }

    private LinearLayout makeActionBtn(Context ctx, float d, String icon, String label) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setGravity(Gravity.CENTER);
        ll.setClickable(true);
        ll.setFocusable(true);
        ll.setPadding((int) (2 * d), (int) (6 * d), (int) (2 * d), (int) (6 * d));

        GradientDrawable abg = new GradientDrawable();
        abg.setColor(0x18FFFFFF);
        abg.setCornerRadius(10 * d);
        ll.setBackground(abg);

        TextView iconTv = new TextView(ctx);
        iconTv.setText(icon);
        iconTv.setTextSize(20f);
        iconTv.setGravity(Gravity.CENTER);
        iconTv.setClickable(false);
        iconTv.setFocusable(false);
        ll.addView(
                iconTv,
                new LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView lblTv = new TextView(ctx);
        lblTv.setText(label);
        lblTv.setTextColor(0x70FFFFFF);
        lblTv.setTextSize(9f);
        lblTv.setGravity(Gravity.CENTER);
        lblTv.setClickable(false);
        lblTv.setFocusable(false);
        ll.addView(
                lblTv,
                new LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));

        return ll;
    }

    // ─────────────────────────────────────────────────
    //  CLICK HANDLERS
    // ─────────────────────────────────────────────────

    private void onPresetClick(int preset, LinearLayout btn) {
        if (currentWidgetId == null) return;
        // Highlight selected preset
        for (LinearLayout b : presetBtns) {
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0x18FFFFFF);
            bg.setCornerRadius(10f * getResources().getDisplayMetrics().density);
            bg.setStroke(1, 0x20FFFFFF);
            b.setBackground(bg);
        }
        GradientDrawable selBg = new GradientDrawable();
        selBg.setColor(0x30186AE4);
        selBg.setCornerRadius(10f * getResources().getDisplayMetrics().density);
        selBg.setStroke(2, 0xFF186AE4);
        btn.setBackground(selBg);

        tapFeedback(btn);
        if (widgetManager != null) widgetManager.applyPositionPreset(currentWidgetId, preset);
        if (actionListener != null)
            actionListener.onPositionPresetSelected(currentWidgetId, preset);
    }

    private void onLockClick() {
        if (currentWidgetId == null || widgetManager == null) return;
        boolean nowLocked = !widgetManager.isWidgetLocked(currentWidgetId);
        widgetManager.setWidgetLocked(currentWidgetId, nowLocked);
        updateLockState(nowLocked);
        tapFeedback(btnLock);
        if (actionListener != null) actionListener.onLayerLockToggled(currentWidgetId, nowLocked);
    }

    private void onVisibilityClick() {
        if (currentWidgetId == null || widgetManager == null) return;
        OverlayWidget w = widgetManager.getWidgetById(currentWidgetId);
        boolean nowHidden = w != null && !w.isLayerHidden();
        widgetManager.setWidgetVisible(currentWidgetId, !nowHidden);
        updateVisibilityState(!nowHidden);
        tapFeedback(btnVisibility);
        if (actionListener != null)
            actionListener.onLayerVisibilityToggled(currentWidgetId, !nowHidden);
    }

    private void onDeleteClick() {
        if (currentWidgetId == null) return;
        tapFeedback(btnDelete);
        String id = currentWidgetId;
        hidePanel();
        postDelayed(
                () -> {
                    if (widgetManager != null) widgetManager.removeWidget(id);
                    if (actionListener != null) actionListener.onLayerDeleted(id);
                },
                260L);
    }

    private void onDuplicateClick() {
        if (currentWidgetId == null || widgetManager == null) return;
        tapFeedback(btnDuplicate);
        if (actionListener != null) actionListener.onLayerDuplicated(currentWidgetId);
    }

    private void onNewLayerClick() {
        tapFeedback(btnNewLayer);
        if (actionListener != null) actionListener.onNewLayerRequested(currentWidgetId);
    }

    // ─────────────────────────────────────────────────
    //  STATE UPDATES
    // ─────────────────────────────────────────────────

    private void updateLockState(boolean locked) {
        if (txtLockIcon == null) return;
        txtLockIcon.setText(locked ? "🔐" : "🔒");
        btnLock.setAlpha(locked ? 1f : 0.65f);
    }

    private void updateVisibilityState(boolean visible) {
        if (txtVisibilityIcon == null) return;
        txtVisibilityIcon.setText(visible ? "👁" : "🙈");
        btnVisibility.setAlpha(visible ? 1f : 0.5f);
    }

    private void tapFeedback(View v) {
        if (v == null) return;
        v.animate()
                .scaleX(0.82f)
                .scaleY(0.82f)
                .setDuration(65)
                .withEndAction(
                        () ->
                                v.animate()
                                        .scaleX(1f)
                                        .scaleY(1f)
                                        .setDuration(220)
                                        .setInterpolator(new OvershootInterpolator(2f))
                                        .start())
                .start();
    }

    // ─────────────────────────────────────────────────
    //  SHOW / HIDE
    // ─────────────────────────────────────────────────

    public void showForWidget(String widgetId, WidgetManager manager) {
        if (widgetId == null || manager == null) {
            hidePanel();
            return;
        }
        this.currentWidgetId = widgetId;
        this.widgetManager = manager;

        OverlayWidget widget = manager.getWidgetById(widgetId);
        if (widget == null) {
            hidePanel();
            return;
        }

        WidgetConfig cfg = widget.getConfig();
        if (cfg != null) {
            titleText.setText(widgetDisplayName(cfg.widgetType));
            opacitySeekBar.setProgress(Math.round(cfg.opacity * 100f));
        }
        updateLockState(widget.isLayerLocked());
        updateVisibilityState(!widget.isLayerHidden());

        // Reset preset highlights
        float d = getResources().getDisplayMetrics().density;
        for (LinearLayout b : presetBtns) {
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0x18FFFFFF);
            bg.setCornerRadius(10 * d);
            bg.setStroke(1, 0x20FFFFFF);
            b.setBackground(bg);
        }

        if (!isShowing) {
            isShowing = true;
            setVisibility(VISIBLE);
            setAlpha(0f);
            setTranslationY(getHeight() > 0 ? getHeight() + 40f : 400f);
            animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(320)
                    .setInterpolator(new DecelerateInterpolator(2.2f))
                    .start();
        }
    }

    public void hidePanel() {
        if (!isShowing) return;
        isShowing = false;
        float downY = getHeight() > 0 ? getHeight() + 40f : 400f;
        animate()
                .alpha(0f)
                .translationY(downY)
                .setDuration(260)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(
                        () -> {
                            setVisibility(INVISIBLE);
                            currentWidgetId = null;
                        })
                .start();
    }

    public boolean isPanelShowing() {
        return isShowing;
    }

    public String getCurrentWidgetId() {
        return currentWidgetId;
    }

    private String widgetDisplayName(String type) {
        if (type == null) return "طبقة";
        switch (type) {
            case "TEXT":
                return "📝 نص";
            case "COMPASS":
                return "🧭 البوصلة";
            case "STATION":
                return "📍 المحطة";
            case "DATETIME":
                return "🕐 التاريخ";
            default:
                return "🔲 طبقة";
        }
    }

    public void setOnLayerActionListener(OnLayerActionListener l) {
        this.actionListener = l;
    }

    // ─────────────────────────────────────────────────
    //  HELPERS
    // ─────────────────────────────────────────────────

    private LinearLayout.LayoutParams row(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    private View divider(Context ctx) {
        View v = new View(ctx);
        v.setBackgroundColor(0x12FFFFFF);
        return v;
    }

    // ─────────────────────────────────────────────────
    //  MINI POSITION INDICATOR VIEW
    // ─────────────────────────────────────────────────

    /** مؤشر مرئي صغير يُظهر مكان الـ Widget على الشاشة */
    private static class PositionIndicatorView extends View {
        private final int preset;
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint blockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF screenRect = new RectF();
        private final RectF blockRect = new RectF();

        PositionIndicatorView(Context ctx, int preset) {
            super(ctx);
            this.preset = preset;
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(1.5f);
            borderPaint.setColor(0x50FFFFFF);
            blockPaint.setStyle(Paint.Style.FILL);
            blockPaint.setColor(0xFF2196F3);
            setClickable(false);
            setFocusable(false);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            float m = 2f;
            screenRect.set(m, m, w - m, h - m);
            canvas.drawRoundRect(screenRect, 4f, 4f, borderPaint);

            float bw = (w - 2 * m) * 0.40f;
            float bh = (h - 2 * m) * 0.44f;
            float in = m + 4f;

            float bx, by;
            switch (preset) {
                case 0:
                    bx = in;
                    by = in;
                    break; // TL
                case 1:
                    bx = (w - bw) / 2f;
                    by = in;
                    break; // TC
                case 2:
                    bx = w - in - bw;
                    by = in;
                    break; // TR
                case 3:
                    bx = in;
                    by = h - in - bh;
                    break; // BL
                case 4:
                    bx = (w - bw) / 2f;
                    by = h - in - bh;
                    break; // BC
                case 5:
                    bx = w - in - bw;
                    by = h - in - bh;
                    break; // BR
                default:
                    return;
            }
            blockRect.set(bx, by, bx + bw, by + bh);
            canvas.drawRoundRect(blockRect, 2f, 2f, blockPaint);
        }
    }
}
