package dev.orikami.cirrus.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageView;

/** Picture of a video card: round corners, and the focus ring when the card is selected. */
public class CardImageView extends ComplexImageView {
    private final FocusRing mRing;

    public CardImageView(Context context) {
        this(context, null);
    }

    public CardImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mRing = new FocusRing(context, getResources().getDimension(R.dimen.cirrus_card_radius));
        setClipChildren(false);
        setWillNotDraw(false);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        FocusRing.unclipParents(this, 3);
    }

    @Override
    public void dispatchSetSelected(boolean selected) {
        super.dispatchSetSelected(selected);
        invalidate();
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        if (isSelected()) {
            mRing.drawGlow(canvas, getWidth(), getHeight());
        }

        super.dispatchDraw(canvas);

        if (isSelected()) {
            mRing.drawLine(canvas, getWidth(), getHeight());
        }
    }
}
