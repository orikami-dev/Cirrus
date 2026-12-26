package dev.orikami.cirrus.ui;

import android.content.Context;
import android.util.AttributeSet;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.styled.CardProgressBar;

/** The part of a video already watched, at the bottom of its card, in the accent of the theme. */
public class WatchedBar extends CardProgressBar implements Ui.Accented {
    private int mAccent = Ui.accent();

    public WatchedBar(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public void onAccentChanged() {
        if (mAccent != Ui.accent()) {
            mAccent = Ui.accent();
            setProgressDrawable(getContext().getDrawable(R.drawable.cirrus_card_progress)); // reads the accent when it is loaded
        }
    }

    /** The card was waiting for its next video, out of the screen, when the theme changed. */
    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        onAccentChanged();
    }
}
