package dev.orikami.cirrus.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.marqueetextviewcompat.MarqueeTextViewCompat;

/**
 * Title and subtitle of a card. Upstream reserves the full number of lines in each text, which leaves a hole under
 * the short titles. Here the texts take the lines they need and the area below the picture keeps the height, so
 * the subtitle always follows the title and all the cards of a row are equal.
 */
public class CardText extends MarqueeTextViewCompat {
    private int mReservedLines = 1;

    public CardText(Context context) {
        super(context);
    }

    public CardText(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public CardText(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    public void setLines(int lines) {
        mReservedLines = lines;
        setMaxLines(lines);

        if (getParent() instanceof ViewGroup) {
            ViewGroup area = (ViewGroup) getParent();
            area.setMinimumHeight(area.getPaddingTop() + area.getPaddingBottom()
                    + reserved(area.findViewById(R.id.title_text)) + reserved(area.findViewById(R.id.content_text)));
        }
    }

    private static int reserved(View view) {
        if (!(view instanceof CardText) || view.getVisibility() == GONE) {
            return 0;
        }

        CardText text = (CardText) view;
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) text.getLayoutParams();
        return text.mReservedLines * text.getLineHeight() + params.topMargin + params.bottomMargin;
    }
}
