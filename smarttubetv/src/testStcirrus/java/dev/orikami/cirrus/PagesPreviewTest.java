package dev.orikami.cirrus;

import android.view.KeyEvent;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;

import org.junit.Test;

public class PagesPreviewTest extends BrowsePreview {
    @Test
    public void pages() throws Exception {
        start();
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        Preview.shoot(mActivity, "pages-0-rail");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.shoot(mActivity, "pages-1-rail-explore");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.shoot(mActivity, "pages-2-explore");
        Preview.press(mActivity, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.shoot(mActivity, "pages-3-library");
        Preview.press(mActivity, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_CENTER);
        show(MediaGroup.TYPE_SUBSCRIPTIONS, "Abonnements", -1, Samples.videos(0, 24));
        mFragment.showProgressBar(false);
        Preview.idle(1500);
        Preview.shoot(mActivity, "pages-4-subscriptions");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.shoot(mActivity, "pages-5-subscriptions-down");
        Preview.press(mActivity, KeyEvent.KEYCODE_BACK);
        Preview.shoot(mActivity, "pages-6-back");
        for (int i = 0; i < 6; i++) {
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
        }
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(1000);
        Preview.shoot(mActivity, "pages-7-settings");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT);
        Preview.shoot(mActivity, "pages-8-settings-panel");
    }
}
