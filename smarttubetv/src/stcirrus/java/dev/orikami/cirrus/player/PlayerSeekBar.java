package dev.orikami.cirrus.player;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.SeekBar;

import java.util.List;

import dev.orikami.cirrus.ui.Ui;

/** Progress bar of Breeze: thin and white, thicker with a white border and the accent when focused, no knob. */
public class PlayerSeekBar extends SeekBar {
    private static final int HEIGHT_DP = 6;
    private static final int FOCUSED_HEIGHT_DP = 12;
    private static final int LINE_DP = 2;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mBox = new RectF();
    private final Path mShape = new Path();
    private final int mAccent;
    private List<SeekBarSegment> mSegments;

    public PlayerSeekBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        mAccent = Ui.accent(context);
        mLine.setStyle(Paint.Style.STROKE);
        mLine.setStrokeWidth(Ui.dpf(context, LINE_DP));
        mLine.setColor(Ui.WHITE);
        Ui.plainFocus(this);
    }

    @Override
    public void setSegments(List<SeekBarSegment> segments) {
        super.setSegments(segments);
        mSegments = segments;
        invalidate();
    }

    /** Draws everything itself. */
    @Override
    protected void onDraw(Canvas canvas) {
        boolean isFocused = isFocused();
        float height = Ui.dpf(getContext(), isFocused ? FOCUSED_HEIGHT_DP : HEIGHT_DP);
        float top = (getHeight() - height) / 2;
        mBox.set(0, top, getWidth(), top + height);
        mShape.rewind();
        mShape.addRoundRect(mBox, height / 2, height / 2, Path.Direction.CW);

        canvas.save();
        canvas.clipPath(mShape);
        fill(canvas, 0, 1, Ui.alpha(Ui.WHITE, 0x38));

        if (getMax() > 0) {
            float position = getProgress() / (float) getMax();
            fill(canvas, position, getSecondProgress() / (float) getMax(), Ui.alpha(Ui.WHITE, 0x33));
            fill(canvas, 0, position, isFocused ? mAccent : Ui.WHITE);
        }

        if (mSegments != null) {
            for (SeekBarSegment segment : mSegments) {
                fill(canvas, segment.startProgress, segment.endProgress, segment.color);
            }
        }

        canvas.restore();

        if (isFocused) {
            float inset = mLine.getStrokeWidth() / 2;
            mBox.inset(inset, inset);
            canvas.drawRoundRect(mBox, height / 2 - inset, height / 2 - inset, mLine);
        }
    }

    private void fill(Canvas canvas, float start, float end, int color) {
        if (start >= 0 && end > start) {
            mPaint.setColor(color);
            // A bookmark has no length
            float right = Math.max(end * getWidth(), start * getWidth() + mLine.getStrokeWidth());
            canvas.drawRect(start * getWidth(), mBox.top, right, mBox.bottom, mPaint);
        }
    }
}
