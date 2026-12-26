package dev.orikami.cirrus;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;

import org.junit.Test;

/** The tall cards of the shorts. */
public class ShortsPreviewTest extends BrowsePreview {
    @Test
    public void shorts() throws Exception {
        start();
        open(MediaGroup.TYPE_SHORTS);
        assertTrue("no ring while the page loads", mFragment.isProgressBarShowing());
        show(MediaGroup.TYPE_SHORTS, "Shorts", -1, Samples.videos(0, 18));
        Preview.idle(1200); // near the end of the list, more shorts are asked for
        assertFalse("ring over the videos", mFragment.isProgressBarShowing());
        Preview.shoot(mActivity, "shorts-0");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.shoot(mActivity, "shorts-1-down");
    }
}
