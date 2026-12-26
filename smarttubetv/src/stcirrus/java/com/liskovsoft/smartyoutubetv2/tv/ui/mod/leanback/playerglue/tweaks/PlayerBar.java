package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.content.Context;
import android.util.AttributeSet;

import dev.orikami.cirrus.player.RoundButton;
import dev.orikami.cirrus.ui.Ui;

/** Row of buttons of Cirrus. In this package because ControlBar is not public. */
public class PlayerBar extends ControlBar {
    private final int mGap;
    private final int mGroupGap;

    public PlayerBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        mGap = Ui.dp(context, 8);
        mGroupGap = Ui.dp(context, 16);
    }

    /** The next opening of the controls starts again from play. */
    public void forgetFocus() {
        resetFocus();
    }

    /** The buttons don't have the same size: the gap is between them, not between their centers. */
    @Override
    public void setChildMarginFromCenter(int marginFromCenter) {
    }

    /** There is only one row. */
    @Override
    void setSharedFocusEnabled(boolean enabled) {
        super.setSharedFocusEnabled(false);
    }

    @Override
    int getDefaultFocusIndex() {
        for (int i = 0; i < getChildCount(); i++) {
            if (((RoundButton) getChildAt(i)).isPlay()) {
                return i;
            }
        }

        return 0;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        for (int i = 1; i < getChildCount(); i++) {
            boolean isNewGroup = ((RoundButton) getChildAt(i - 1)).isTransport() && !((RoundButton) getChildAt(i)).isTransport();
            ((LayoutParams) getChildAt(i).getLayoutParams()).leftMargin = isNewGroup ? mGroupGap : mGap;
        }

        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
}
