package dev.orikami.cirrus.player;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Picture of the channel, title and clock. While seeking, upstream hides the title: the picture leaves with it. */
public class TitleRow extends LinearLayout {
    public TitleRow(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        ViewGroup title = findViewById(R.id.description_dock);
        boolean isShown = title.getChildCount() > 0 && title.getChildAt(0).getVisibility() == View.VISIBLE;
        findViewById(R.id.image).setAlpha(isShown ? 1 : 0);

        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
}
