package dev.orikami.cirrus.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

/** White outline and accent halo of the focused card, drawn around a view. */
public final class FocusRing {
    private final Glow mGlow;
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mBox = new RectF();
    private final float mRadius;
    private final float mStroke;
    private final float mBlur;

    public FocusRing(Context context, float radius) {
        mRadius = radius;
        mStroke = Ui.dpf(context, 3);
        mBlur = Ui.dpf(context, 14);
        mGlow = new Glow();
        mLine.setStyle(Paint.Style.STROKE);
        mLine.setStrokeWidth(mStroke);
        mLine.setColor(Ui.WHITE);
    }

    /** Call it before the content of the view. */
    public void drawGlow(Canvas canvas, float width, float height) {
        mBox.set(0, 0, width, height);
        mGlow.setColor(Ui.alpha(Ui.accent(), 0xC0));
        mGlow.draw(canvas, mBox, mRadius, mBlur);
    }

    /** Call it after the content of the view. */
    public void drawLine(Canvas canvas, float width, float height) {
        // Half a pixel of overlap, so that nothing shows between the picture and its outline
        float inset = 1 - mStroke / 2;
        mBox.set(inset, inset, width - inset, height - inset);
        canvas.drawRoundRect(mBox, mRadius - inset, mRadius - inset, mLine);
    }

    /** The ring is drawn outside of the view: the closest parents must not cut it. */
    public static void unclipParents(View view, int levels) {
        ViewParent parent = view.getParent();
        for (int i = 0; i < levels && parent instanceof ViewGroup; i++) {
            ((ViewGroup) parent).setClipChildren(false);
            parent = parent.getParent();
        }
    }
}
