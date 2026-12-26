package dev.orikami.cirrus;

import android.view.KeyEvent;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.channeluploads.ChannelUploadsActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.channeluploads.ChannelUploadsFragment;

import org.junit.Test;
import org.robolectric.Robolectric;

/** The videos of a playlist. */
public class UploadsPreviewTest extends BrowsePreview {
    @Test
    public void uploads() throws Exception {
        ChannelUploadsActivity activity = Robolectric.buildActivity(ChannelUploadsActivity.class).setup().get();
        Preview.idle(300);
        ChannelUploadsFragment fragment =
                (ChannelUploadsFragment) activity.getSupportFragmentManager().findFragmentById(R.id.channel_uploads_fragment);
        fragment.update(Samples.row("À voir ce week-end", null, -1, Samples.videos(1, 12)));
        fragment.showProgressBar(false);
        Preview.idle(800);
        Preview.shoot(activity, "uploads-0");
        Preview.press(activity, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.shoot(activity, "uploads-1-down");
    }
}
