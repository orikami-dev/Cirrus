package dev.orikami.cirrus.update;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.widget.ScrollView;

import dev.orikami.cirrus.ui.Ui;

/** What is new. As high as its text, up to a limit: beyond it, takes the focus and scrolls with the remote. */
public class NotesView extends ScrollView {
    private static final int MAX_HEIGHT_DP = 200;
    private static final int BAR_DP = 3;
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public NotesView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setFocusable(false);
        setVerticalFadingEdgeEnabled(true);
        setFadingEdgeLength(Ui.dp(context, 24));
        setVerticalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        Ui.plainFocus(this);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(Ui.dp(getContext(), MAX_HEIGHT_DP), MeasureSpec.AT_MOST));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        setFocusable(getRange() > 0);
    }

    private int getRange() {
        return getChildCount() > 0 ? getChildAt(0).getHeight() - getHeight() : 0;
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        invalidate();
    }

    /** Where we are in the text, in the accent when the remote moves it. */
    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);
        if (getRange() <= 0) {
            return;
        }

        float width = Ui.dpf(getContext(), BAR_DP);
        float height = (float) getHeight() * getHeight() / getChildAt(0).getHeight();
        float top = getScrollY() + (getHeight() - height) * getScrollY() / getRange();
        mPaint.setColor(isFocused() ? Ui.accent() : Ui.glassLine());
        canvas.drawRoundRect(getWidth() - width, top, getWidth(), top + height, width / 2, width / 2, mPaint);
    }
}
