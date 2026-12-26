package dev.orikami.cirrus.home;

import android.os.Bundle;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;

/** Home screen of Cirrus. Replaces BrowseActivity in the ViewManager. */
public class CirrusBrowseActivity extends LeanbackActivity {
    private static final String FRAGMENT_TAG = "cirrus_browse";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.cirrus_activity_browse);
    }

    @Override
    protected void initTheme() {
        int browseThemeResId = MainUIData.instance(this).getColorScheme().browseThemeResId;
        if (browseThemeResId > 0) {
            setTheme(browseThemeResId);
        }
        // Keep the place of the rail in the rows and in the grids
        getTheme().applyStyle(R.style.Cirrus_WithRail, true);
    }

    @Override
    public void onBackPressed() {
        CirrusBrowseFragment fragment = (CirrusBrowseFragment) getSupportFragmentManager().findFragmentByTag(FRAGMENT_TAG);

        if (fragment == null || !fragment.onBackPressed()) {
            super.onBackPressed();
        }
    }
}
