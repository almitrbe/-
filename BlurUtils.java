package com.ex.ex.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
import android.renderscript.Allocation;
import android.renderscript.Element;
import android.renderscript.RenderScript;
import android.renderscript.ScriptIntrinsicBlur;
import android.view.View;

/**
 * أداة Blur احترافية بدون مكتبات خارجية.
 * تعمل على API 21+ بثلاث طرق:
 *  - API 23+: RenderScript blur
 *  - API 21-22: Bitmap downscale blur (fast approximation)
 * تُستخدم لإعطاء تأثير Blur خلف القوائم والـ Panels.
 */
public class BlurUtils {

    private static final float DOWNSCALE_FACTOR = 8f;
    private static final float MAX_RADIUS_RS = 25f;

    /**
     * يلتقط Bitmap من View ويطبق عليه Blur
     * @param source  الـ View المراد التقاط خلفيته
     * @param radius  شدة الـ Blur (1..25)
     * @return Bitmap مع Blur، أو null عند الفشل
     */
    public static Bitmap blurView(View source, float radius) {
        if (source == null || source.getWidth() <= 0 || source.getHeight() <= 0) return null;
        try {
            int w = source.getWidth();
            int h = source.getHeight();

            Bitmap rawBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas rawCanvas = new Canvas(rawBitmap);
            source.draw(rawCanvas);

            return fastBlur(source.getContext(), rawBitmap, radius);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * يطبق Blur على Bitmap موجود
     */
    public static Bitmap fastBlur(Context context, Bitmap input, float radius) {
        if (input == null || input.isRecycled()) return null;
        radius = Math.max(1f, Math.min(radius, MAX_RADIUS_RS));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return renderScriptBlur(context, input, radius);
        } else {
            return downscaleBlur(input, radius);
        }
    }

    /**
     * Blur باستخدام RenderScript (API 23+) - أسرع وأفضل جودة
     */
    @SuppressWarnings("deprecation")
    private static Bitmap renderScriptBlur(Context context, Bitmap input, float radius) {
        RenderScript rs = null;
        try {
            int scaledW = Math.max(1, (int) (input.getWidth() / DOWNSCALE_FACTOR));
            int scaledH = Math.max(1, (int) (input.getHeight() / DOWNSCALE_FACTOR));

            Bitmap scaled = Bitmap.createScaledBitmap(input, scaledW, scaledH, true);
            Bitmap blurred = scaled.copy(Bitmap.Config.ARGB_8888, true);

            rs = RenderScript.create(context);
            Allocation inputAlloc = Allocation.createFromBitmap(rs, blurred);
            Allocation outputAlloc = Allocation.createTyped(rs, inputAlloc.getType());
            ScriptIntrinsicBlur blurScript = ScriptIntrinsicBlur.create(rs, Element.U8_4(rs));

            blurScript.setRadius(Math.min(25f, radius));
            blurScript.setInput(inputAlloc);
            blurScript.forEach(outputAlloc);
            outputAlloc.copyTo(blurred);

            // Scale back to original size
            Bitmap result = Bitmap.createScaledBitmap(blurred, input.getWidth(), input.getHeight(), true);

            if (!scaled.isRecycled()) scaled.recycle();
            if (!blurred.isRecycled() && blurred != result) blurred.recycle();

            return result;
        } catch (Exception e) {
            return downscaleBlur(input, radius);
        } finally {
            if (rs != null) rs.destroy();
        }
    }

    /**
     * Blur باستخدام Downscale فقط (API 21-22) - سريع وكافٍ بصرياً
     */
    private static Bitmap downscaleBlur(Bitmap input, float radius) {
        try {
            float scale = Math.max(0.05f, 1f / (radius / 4f));
            int scaledW = Math.max(1, (int) (input.getWidth() * scale));
            int scaledH = Math.max(1, (int) (input.getHeight() * scale));

            Bitmap small = Bitmap.createScaledBitmap(input, scaledW, scaledH, true);
            Bitmap result = Bitmap.createScaledBitmap(small, input.getWidth(), input.getHeight(), true);

            if (!small.isRecycled()) small.recycle();
            return result;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * يتحقق هل الجهاز يدعم Blur بكفاءة
     */
    public static boolean isBlurSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.M;
    }

    /**
     * يرسم تراكب غامق شفاف (Fallback للأجهزة الضعيفة)
     */
    public static Bitmap createDimOverlay(int width, int height, int color) {
        try {
            Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            Paint paint = new Paint();
            paint.setColor(color);
            canvas.drawRect(0, 0, width, height, paint);
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }
}
