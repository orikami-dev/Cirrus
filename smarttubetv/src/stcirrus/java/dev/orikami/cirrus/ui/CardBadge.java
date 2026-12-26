package dev.orikami.cirrus.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.widget.TextView;

/** Duration of a video, or « live »: a dark pill on the picture. */
public class CardBadge extends TextView {
    private static final int BLACK = 0xFF000000;
    private static final int LIVE = 0xFFE5343D;

    public CardBadge(Context context) {
        super(context);
    }

    public CardBadge(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public void setBackgroundColor(int color) {
        GradientDrawable pill = Ui.shape(color == BLACK ? Ui.alpha(Ui.bg(), 0xCC) : LIVE, Ui.dpf(getContext(), 6));
        setBackground(pill);
    }
}
