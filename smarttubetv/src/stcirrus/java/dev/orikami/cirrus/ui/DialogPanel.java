package dev.orikami.cirrus.ui;

import android.content.Context;
import android.graphics.Outline;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Rounded panel on the right that holds the options of the dialogs. */
public class DialogPanel extends FrameLayout {
    private final ViewOutlineProvider mRound = new ViewOutlineProvider() {
        @Override
        public void getOutline(View view, Outline outline) {
            outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), getResources().getDimension(R.dimen.cirrus_panel_radius));
        }
    };

    public DialogPanel(Context context) {
        this(context, null);
    }

    public DialogPanel(Context context, AttributeSet attrs) {
        super(context, attrs);

        setBackgroundResource(R.drawable.cirrus_panel_bg);
        super.setOutlineProvider(mRound);
        setClipToOutline(true);
    }

    /** ViewUtil.enableTransparentDialog calls it for the dialogs without a panel, such as those over the video. */
    @Override
    public void setOutlineProvider(ViewOutlineProvider provider) {
        if (provider == ViewOutlineProvider.BACKGROUND) {
            setBackground(null);
            setClipToOutline(false);
        }

        super.setOutlineProvider(provider);
    }
}
