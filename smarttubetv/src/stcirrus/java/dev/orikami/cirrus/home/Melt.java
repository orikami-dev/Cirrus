package dev.orikami.cirrus.home;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;

import dev.orikami.cirrus.ui.Ui;

/** The color of the page over the edges of the showcase: on the left, at the bottom and a little at the top, under the clock. */
final class Melt {
    private final Paint[] mPaints = new Paint[3];
    private final int mWidth;
    private final int mHeight;

    /** @param page color of the page */
    Melt(int width, int height, int page) {
        mWidth = width;
        mHeight = height;
        int clear = Ui.alpha(page, 0);
        mPaints[0] = paint(new LinearGradient(0, 0, width * 0.62f, 0,
                new int[]{page, Ui.alpha(page, 0xD0), Ui.alpha(page, 0x60), clear}, new float[]{0, 0.3f, 0.65f, 1}, Shader.TileMode.CLAMP));
        mPaints[1] = paint(new LinearGradient(0, height * 0.35f, 0, height,
                new int[]{clear, Ui.alpha(page, 0x90), page}, new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP));
        mPaints[2] = paint(new LinearGradient(0, 0, 0, height * 0.3f, Ui.alpha(page, 0x70), clear, Shader.TileMode.CLAMP));
    }

    private static Paint paint(Shader shader) {
        Paint paint = new Paint();
        paint.setShader(shader);
        return paint;
    }

    void draw(Canvas canvas) {
        for (Paint paint : mPaints) {
            canvas.drawRect(0, 0, mWidth, mHeight, paint);
        }
    }
}
