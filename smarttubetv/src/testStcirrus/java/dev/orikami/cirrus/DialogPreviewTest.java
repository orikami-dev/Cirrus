package dev.orikami.cirrus;

import android.view.KeyEvent;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.PlayerSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.SponsorBlockSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogActivity;

import org.junit.Test;
import org.robolectric.Robolectric;

/** The options, in the panel on the right. */
public class DialogPreviewTest extends BrowsePreview {
    @Test
    public void settings() throws Exception {
        start();
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        for (int i = 0; i < 6; i++) {
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
        }
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN);
        mFragment.showProgressBar(false);
        Preview.idle(500);
        Preview.shoot(mActivity, "dialog-0-settings");

        PlayerSettingsPresenter.instance(mActivity).show();
        AppDialogActivity dialog = Robolectric.buildActivity(AppDialogActivity.class).setup().get();
        Preview.idle(1000);
        Preview.shoot(dialog, "dialog-1-player", "dialog-0-settings");
        Preview.press(dialog, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.shoot(dialog, "dialog-2-player-down", "dialog-0-settings");
        Preview.press(dialog, KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(1000);
        Preview.shoot(dialog, "dialog-3-player-list", "dialog-0-settings");
        dialog.finish();
        Preview.idle(500);

        SponsorBlockSettingsPresenter.instance(mActivity).show();
        dialog = Robolectric.buildActivity(AppDialogActivity.class).setup().get();
        Preview.idle(1000);
        Preview.shoot(dialog, "dialog-4-sponsorblock", "dialog-0-settings");
    }
}
