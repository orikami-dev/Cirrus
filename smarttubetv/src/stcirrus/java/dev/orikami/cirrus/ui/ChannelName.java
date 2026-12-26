package dev.orikami.cirrus.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;

import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.marqueetextviewcompat.MarqueeTextViewCompat;

/** Name in the list of channels. ChannelCardPresenter colors its background when there are new videos: shown as a dot. */
public class ChannelName extends MarqueeTextViewCompat {
    private final Paint mDot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean mHasNew;

    public ChannelName(Context context, AttributeSet attrs) {
        super(context, attrs);
        mDot.setColor(Ui.accent(context));
    }

    @Override
    public void setBackgroundColor(int color) {
        mHasNew = Color.alpha(color) != 0;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (mHasNew) {
            float radius = Ui.dpf(getContext(), 3.5f);
            canvas.drawCircle(getScrollX() + getWidth() - radius * 1.6f, getHeight() / 2f, radius, mDot);
        }
    }
}
