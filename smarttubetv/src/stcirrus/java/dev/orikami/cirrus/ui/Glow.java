package dev.orikami.cirrus.ui;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.LruCache;

/**
 * Soft halo around the focused element. Computed once per size at a quarter of the resolution, in a single
 * channel image, then only copied with the accent color: nothing is blurred while the user moves.
 */
public final class Glow {
    private static final int SCALE = 4;
    private static final LruCache<String, Bitmap> sCache = new LruCache<>(12);

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF mTarget = new RectF();
    private final Rect mSource = new Rect();

    /** @param color accent with the opacity of the halo */
    public Glow(int color) {
        mPaint.setColor(color);
    }

    public void setColor(int color) {
        mPaint.setColor(color);
    }

    public void draw(Canvas canvas, RectF box, float radius, float blur) {
        int width = Math.round(box.width());
        int height = Math.round(box.height());

        if (width <= 0 || height <= 0) {
            return;
        }

        Bitmap bitmap = get(width, height, radius, blur);
        mSource.set(0, 0, bitmap.getWidth(), bitmap.getHeight());
        mTarget.set(box);
        mTarget.inset(-blur * 2, -blur * 2);
        canvas.drawBitmap(bitmap, mSource, mTarget, mPaint);
    }

    private static Bitmap get(int width, int height, float radius, float blur) {
        String key = width + ":" + height + ":" + radius + ":" + blur;
        Bitmap bitmap = sCache.get(key);

        if (bitmap != null) {
            return bitmap;
        }

        float margin = blur * 2 / SCALE;
        bitmap = Bitmap.createBitmap(
                Math.round((width + blur * 4) / SCALE), Math.round((height + blur * 4) / SCALE), Bitmap.Config.ALPHA_8);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0xFF000000);
        paint.setMaskFilter(new BlurMaskFilter(blur / SCALE, BlurMaskFilter.Blur.NORMAL));
        new Canvas(bitmap).drawRoundRect(
                new RectF(margin, margin, bitmap.getWidth() - margin, bitmap.getHeight() - margin),
                radius / SCALE, radius / SCALE, paint);
        sCache.put(key, bitmap);

        return bitmap;
    }
}
