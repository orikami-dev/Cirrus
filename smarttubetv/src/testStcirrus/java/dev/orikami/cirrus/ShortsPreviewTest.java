package dev.orikami.cirrus;

import android.view.KeyEvent;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;

import org.junit.Test;

/** The tall cards of the shorts. */
public class ShortsPreviewTest extends BrowsePreview {
    @Test
    public void shorts() throws Exception {
        start();
        open(MediaGroup.TYPE_SHORTS);
        show(MediaGroup.TYPE_SHORTS, "Shorts", -1, Samples.videos(0, 18));
        mFragment.showProgressBar(false);
        Preview.idle(1200);
        Preview.shoot(mActivity, "shorts-0");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.shoot(mActivity, "shorts-1-down");
    }
}
