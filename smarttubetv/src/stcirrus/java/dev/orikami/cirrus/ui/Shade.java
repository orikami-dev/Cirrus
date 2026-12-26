package dev.orikami.cirrus.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Hides what is under its left part with the color of the page, then fades to nothing. Not a gradient of the resources:
 * before Android 12, their colors can't follow the theme and turn to magenta.
 */
public class Shade extends View implements Ui.Themed {
    private final Paint mPaint = new Paint(Paint.DITHER_FLAG);
    private final int mSolidWidth;
    private final int mSolidAlpha;

    public Shade(Context context, AttributeSet attrs) {
        super(context, attrs);
        TypedArray array = context.obtainStyledAttributes(attrs, R.styleable.Shade);
        mSolidWidth = array.getDimensionPixelSize(R.styleable.Shade_solidWidth, 0);
        mSolidAlpha = Math.round(array.getFloat(R.styleable.Shade_solidAlpha, 1) * 255);
        array.recycle();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        updateColors();
    }

    @Override
    public void onThemeChanged() {
        updateColors();
    }

    private void updateColors() {
        mPaint.setShader(new LinearGradient(mSolidWidth, 0, Math.max(getWidth(), mSolidWidth + 1), 0,
                Ui.alpha(Ui.bg(), mSolidAlpha), Ui.alpha(Ui.bg(), 0), Shader.TileMode.CLAMP));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawRect(0, 0, getWidth(), getHeight(), mPaint);
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }
}
