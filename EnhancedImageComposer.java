package com.ex.ex.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.view.View;

import androidx.exifinterface.media.ExifInterface;

import com.ex.ex.managers.WidgetManager;
import com.ex.ex.models.WidgetConfig;
import com.ex.ex.widgets.OverlayWidget;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * دمج الصورة مع التراكبات + دعم نسبة الأبعاد.
 *
 * aspectRatioMode:
 *   0 = FULL (بدون قص)
 *   1 = 16:9  → نسبة العرض/الارتفاع = 16/9  (أفقي) أو 9/16 (عمودي حسب الصورة)
 *   2 = 1:1   → مربع
 *   3 = 4:3   → 4:3 أفقي / 3:4 عمودي
 */
public class EnhancedImageComposer {

    private static final String TAG = "EnhancedImageComposer";
    private static final int ABSOLUTE_MAX_OUTPUT = 3840;

    /** بيانات Widget مُنسوخة بأمان على Main Thread */
    private static class WidgetSnapshot {
        final float normX, normY, normW, normH, rotation, alpha;
        final Bitmap bitmap;

        WidgetSnapshot(float nx, float ny, float nw, float nh,
                       float rot, float a, Bitmap bmp) {
            normX = nx; normY = ny; normW = nw; normH = nh;
            rotation = rot; alpha = a; bitmap = bmp;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  PUBLIC API
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * يدمج الـ Widgets مع الصورة.
     * يُستدعى على Main Thread — ينسخ بيانات الـ Widgets ثم يدمجها في Thread خلفية.
     */
    public static void composeImage(
            Context context,
            Uri imageUri,
            WidgetManager widgetManager,
            int targetMaxSize,
            boolean isFrontCamera,
            int aspectRatioMode,
            OnComposeListener listener) {

        if (widgetManager == null) {
            notifyError(listener, "WidgetManager غير متاح");
            return;
        }

        // ── نسخ بيانات الـ Widgets على Main Thread ─────────────────────────
        final List<WidgetSnapshot> snapshots = snapshotWidgets(widgetManager);

        // ── الدمج في Thread خلفية (لا UI ops هنا) ──────────────────────────
        new Thread(() -> {
            Bitmap decoded  = null;
            Bitmap oriented = null;
            Bitmap composed = null;
            Bitmap cropped  = null;
            try {
                logMemory("before_decode");
                int safeTarget = targetMaxSize <= 0 ? 0 : Math.min(targetMaxSize, ABSOLUTE_MAX_OUTPUT);
                decoded = loadBitmapSafely(context, imageUri, safeTarget);
                if (decoded == null) { notifyError(listener, "فشل تحميل الصورة الأصلية"); return; }

                int exifOrient = getExifOrientation(context, imageUri);
                oriented = applyExifTransform(decoded, exifOrient);
                if (oriented != decoded) recycleSafely(decoded);
                decoded = null;

                composed = oriented.copy(Bitmap.Config.ARGB_8888, true);
                Canvas canvas = new Canvas(composed);
                drawSnapshots(canvas, snapshots, composed.getWidth(), composed.getHeight());

                // ── تطبيق نسبة الأبعاد ─────────────────────────────────────
                cropped = cropToRatio(composed, aspectRatioMode);
                if (cropped == null) cropped = composed;

                saveImage(context.getContentResolver(), imageUri, cropped);
                resetExifOrientation(context, imageUri);

                logMemory("after_compose");
                notifySuccess(listener);
            } catch (Exception e) {
                Log.e(TAG, "composeImage failed", e);
                notifyError(listener, e.getMessage() == null ? "خطأ غير معروف" : e.getMessage());
            } finally {
                recycleSafely(decoded);
                recycleSafely(oriented);
                if (composed != cropped) recycleSafely(composed);
                recycleSafely(cropped);
                for (WidgetSnapshot s : snapshots) recycleSafely(s.bitmap);
                logMemory("after_cleanup");
            }
        }).start();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  SNAPSHOT — Main Thread
    // ─────────────────────────────────────────────────────────────────────────

    private static List<WidgetSnapshot> snapshotWidgets(WidgetManager widgetManager) {
        List<WidgetSnapshot> list = new ArrayList<>();
        int containerW = Math.max(widgetManager.getContainerWidth(), 1);
        int containerH = Math.max(widgetManager.getContainerHeight(), 1);

        for (OverlayWidget widget : widgetManager.getSortedWidgets()) {
            if (widget == null || widget.getConfig() == null
                    || widget.getVisibility() != View.VISIBLE
                    || !widget.getConfig().isVisible) continue;

            WidgetConfig cfg = widget.getConfig();
            int srcW = Math.max(widget.getWidth(), widget.getMeasuredWidth());
            int srcH = Math.max(widget.getHeight(), widget.getMeasuredHeight());

            if (srcW <= 0 || srcH <= 0) {
                widget.measure(
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                widget.layout(0, 0, widget.getMeasuredWidth(), widget.getMeasuredHeight());
                srcW = widget.getMeasuredWidth();
                srcH = widget.getMeasuredHeight();
            }
            if (srcW <= 0 || srcH <= 0) continue;

            Bitmap bmp = null;
            try {
                bmp = Bitmap.createBitmap(srcW, srcH, Bitmap.Config.ARGB_8888);
                widget.draw(new Canvas(bmp));
            } catch (Exception e) {
                recycleSafely(bmp);
                Log.w(TAG, "Snapshot failed for widget: " + cfg.widgetId, e);
                continue;
            }

            float normW = (srcW * widget.getScaleX()) / containerW;
            float normH = (srcH * widget.getScaleY()) / containerH;
            list.add(new WidgetSnapshot(cfg.x, cfg.y, normW, normH,
                    widget.getRotation(), widget.getAlpha(), bmp));
        }
        return list;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  DRAW — Background Thread (No UI ops)
    // ─────────────────────────────────────────────────────────────────────────

    private static void drawSnapshots(Canvas canvas, List<WidgetSnapshot> snapshots,
                                      int imageWidth, int imageHeight) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        for (WidgetSnapshot s : snapshots) {
            if (s.bitmap == null || s.bitmap.isRecycled()) continue;
            int fL = Math.round(s.normX * imageWidth);
            int fT = Math.round(s.normY * imageHeight);
            int fW = Math.round(s.normW * imageWidth);
            int fH = Math.round(s.normH * imageHeight);
            if (fW <= 0 || fH <= 0) continue;

            int alpha = Math.max(0, Math.min(255, Math.round(s.alpha * 255f)));
            canvas.save();
            canvas.translate(fL, fT);
            if (s.rotation != 0f) canvas.rotate(s.rotation, fW / 2f, fH / 2f);
            canvas.saveLayerAlpha(0f, 0f, fW, fH, alpha);
            canvas.drawBitmap(s.bitmap, null, new Rect(0, 0, fW, fH), paint);
            canvas.restore();
            canvas.restore();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  ASPECT RATIO CROP
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * يقص الصورة لتناسب النسبة المطلوبة من المركز.
     * يحترم اتجاه الصورة (عمودي / أفقي).
     */
    private static Bitmap cropToRatio(Bitmap src, int mode) {
        if (mode == 0 || src == null) return src;

        int w = src.getWidth(), h = src.getHeight();
        boolean portrait = h >= w;

        // Target ratio (width/height) — يتكيف مع اتجاه الصورة
        float targetRatio;
        switch (mode) {
            case 1: targetRatio = portrait ? 9f / 16f : 16f / 9f; break;  // 9:16 or 16:9
            case 2: targetRatio = 1f;                               break;  // 1:1
            case 3: targetRatio = portrait ? 3f / 4f  : 4f / 3f;  break;  // 3:4 or 4:3
            default: return src;
        }

        float currentRatio = (float) w / h;
        if (Math.abs(currentRatio - targetRatio) < 0.01f) return src;

        int newW, newH;
        if (currentRatio > targetRatio) {
            newH = h;
            newW = Math.round(h * targetRatio);
        } else {
            newW = w;
            newH = Math.round(w / targetRatio);
        }

        if (newW <= 0 || newH <= 0 || newW > w || newH > h) return src;

        int sx = (w - newW) / 2;
        int sy = (h - newH) / 2;
        try {
            return Bitmap.createBitmap(src, sx, sy, newW, newH);
        } catch (Exception e) {
            Log.w(TAG, "Crop failed", e);
            return src;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  BITMAP HELPERS
    // ─────────────────────────────────────────────────────────────────────────

    private static Bitmap loadBitmapSafely(Context ctx, Uri uri, int maxSize) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inPreferredConfig = Bitmap.Config.RGB_565;
        opts.inDither = true;
        opts.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSize);
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            return BitmapFactory.decodeStream(in, null, opts);
        }
    }

    private static int sampleSize(int w, int h, int max) {
        if (max <= 0) return 1;
        int largest = Math.max(w, h), s = 1;
        while (largest / s > max) s *= 2;
        return Math.max(1, s);
    }

    private static int getExifOrientation(Context ctx, Uri uri) {
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return ExifInterface.ORIENTATION_NORMAL;
            return new ExifInterface(in)
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException e) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    private static Bitmap applyExifTransform(Bitmap bmp, int orientation) {
        if (bmp == null) return null;
        Matrix m = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: m.setScale(-1, 1); break;
            case ExifInterface.ORIENTATION_ROTATE_180:      m.setRotate(180); break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:   m.setRotate(180); m.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_TRANSPOSE:       m.setRotate(90);  m.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_ROTATE_90:       m.setRotate(90);  break;
            case ExifInterface.ORIENTATION_TRANSVERSE:      m.setRotate(-90); m.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_ROTATE_270:      m.setRotate(270); break;
            default: return bmp;
        }
        try {
            Bitmap t = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
            return t == null ? bmp : t;
        } catch (OutOfMemoryError e) {
            Log.e(TAG, "OOM applying EXIF transform", e);
            return bmp;
        }
    }

    private static void saveImage(ContentResolver cr, Uri uri, Bitmap bmp) throws IOException {
        try (OutputStream out = cr.openOutputStream(uri, "w")) {
            if (out == null) throw new IOException("تعذر فتح الملف للكتابة");
            if (!bmp.compress(Bitmap.CompressFormat.JPEG, 96, out))
                throw new IOException("فشل ضغط الصورة");
        }
    }

    private static void resetExifOrientation(Context ctx, Uri uri) {
        try (ParcelFileDescriptor pfd = ctx.getContentResolver().openFileDescriptor(uri, "rw")) {
            if (pfd == null) return;
            ExifInterface exif = new ExifInterface(pfd.getFileDescriptor());
            exif.setAttribute(ExifInterface.TAG_ORIENTATION,
                    String.valueOf(ExifInterface.ORIENTATION_NORMAL));
            exif.saveAttributes();
        } catch (Exception ignored) {}
    }

    private static void logMemory(String stage) {
        Runtime rt = Runtime.getRuntime();
        Log.d(TAG, stage + " memMB=" + ((rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)));
    }

    private static void recycleSafely(Bitmap b) {
        if (b != null && !b.isRecycled()) b.recycle();
    }

    private static void notifySuccess(OnComposeListener l) {
        if (l != null) new Handler(Looper.getMainLooper()).post(l::onSuccess);
    }

    private static void notifyError(OnComposeListener l, String msg) {
        if (l != null) new Handler(Looper.getMainLooper()).post(() -> l.onError(msg));
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  LISTENER
    // ─────────────────────────────────────────────────────────────────────────

    public interface OnComposeListener {
        void onSuccess();
        void onError(String message);
    }
}
