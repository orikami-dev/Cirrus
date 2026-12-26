package dev.orikami.cirrus.ui;

import android.content.Context;
import android.graphics.Outline;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Cuts its content to the round corners of the cards. The clip is done by the GPU, without extra bitmaps. */
public class RoundedFrame extends FrameLayout {
    public RoundedFrame(Context context) {
        this(context, null);
    }

    public RoundedFrame(Context context, AttributeSet attrs) {
        super(context, attrs);

        float radius = getResources().getDimension(R.dimen.cirrus_card_radius);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        setClipToOutline(true);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        invalidateOutline();
    }
}
