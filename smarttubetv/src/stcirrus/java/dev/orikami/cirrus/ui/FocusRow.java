package dev.orikami.cirrus.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.widget.LinearLayout;

import androidx.recyclerview.widget.RecyclerView;

/** Row of a dialog: lighter with an accent outline when focused, a thin line under it otherwise. */
public class FocusRow extends LinearLayout {
    private static final float RADIUS_DP = 14;
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mBox = new RectF();
    private final int mAccent;

    public FocusRow(Context context) {
        this(context, null);
    }

    public FocusRow(Context context, AttributeSet attrs) {
        super(context, attrs);
        mAccent = Ui.accent(context);
        setWillNotDraw(false);
        Ui.plainFocus(this);
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (isFocused()) {
            float radius = Ui.dpf(getContext(), RADIUS_DP);
            float line = Ui.dpf(getContext(), 2.5f);
            mBox.set(line / 2, line / 2, getWidth() - line / 2, getHeight() - line / 2);
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setColor(Ui.FILL_HIGH);
            canvas.drawRoundRect(mBox, radius, radius, mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(line);
            mPaint.setColor(mAccent);
            canvas.drawRoundRect(mBox, radius, radius, mPaint);
        } else if (!(getBackground() instanceof GradientDrawable) && !isLast()) {
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setColor(Ui.SEPARATOR);
            canvas.drawRect(getPaddingLeft(), getHeight() - 1, getWidth() - getPaddingRight(), getHeight(), mPaint);
        }
    }

    private boolean isLast() {
        if (!(getParent() instanceof RecyclerView)) {
            return true;
        }

        RecyclerView list = (RecyclerView) getParent();
        return list.getAdapter() == null || list.getChildAdapterPosition(this) >= list.getAdapter().getItemCount() - 1;
    }
}
