package dev.orikami.cirrus.ui;

import android.content.Context;
import android.graphics.Outline;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Rounded panel on the right that holds the options of the dialogs. */
public class DialogPanel extends FrameLayout implements Ui.Themed {
    private final ViewOutlineProvider mRound = new ViewOutlineProvider() {
        @Override
        public void getOutline(View view, Outline outline) {
            outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), getResources().getDimension(R.dimen.cirrus_panel_radius));
        }
    };

    private boolean mHasPanel = true;

    public DialogPanel(Context context) {
        this(context, null);
    }

    public DialogPanel(Context context, AttributeSet attrs) {
        super(context, attrs);

        onThemeChanged();
        super.setOutlineProvider(mRound);
        setClipToOutline(true);
    }

    @Override
    public void onThemeChanged() {
        if (mHasPanel) {
            setBackground(getContext().getDrawable(R.drawable.cirrus_panel_bg));
        }
    }

    /** ViewUtil.enableTransparentDialog calls it for the dialogs without a panel, such as those over the video. */
    @Override
    public void setOutlineProvider(ViewOutlineProvider provider) {
        if (provider == ViewOutlineProvider.BACKGROUND) {
            mHasPanel = false;
            setBackground(null);
            setClipToOutline(false);
        }

        super.setOutlineProvider(provider);
    }
}
