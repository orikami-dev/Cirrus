package dev.orikami.cirrus.player;

import android.content.Context;
import android.util.AttributeSet;

import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time.DateTimeView;

/** Clock of the player: the time alone, without the date. */
public class ClockView extends DateTimeView {
    public ClockView(Context context, AttributeSet attrs) {
        super(context, attrs);
        showDate(false);
        onTickle(); // the first text was set with the date
    }
}
