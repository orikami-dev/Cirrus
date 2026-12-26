package dev.orikami.cirrus.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

/** Its background goes from the color of the page to nothing: it is loaded again when this color changes. */
public class Shade extends View implements Ui.Themed {
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private final int mBackground;

    public Shade(Context context, AttributeSet attrs) {
        super(context, attrs);
        mBackground = attrs.getAttributeResourceValue(ANDROID, "background", 0);
    }

    @Override
    public void onThemeChanged() {
        setBackground(getContext().getDrawable(mBackground));
    }
}
