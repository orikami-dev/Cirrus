package dev.orikami.cirrus;

import android.view.KeyEvent;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.channel.ChannelActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.channel.ChannelFragment;

import org.junit.Test;
import org.robolectric.Robolectric;

/** The page of a channel. */
public class ChannelPreviewTest extends BrowsePreview {
    @Test
    public void channel() throws Exception {
        ChannelActivity activity = Robolectric.buildActivity(ChannelActivity.class).setup().get();
        Preview.idle(300);
        ChannelFragment fragment =
                (ChannelFragment) activity.getSupportFragmentManager().findFragmentById(R.id.channel_fragment);
        fragment.clear(); // as the presenter does: adds the search field
        fragment.update(Samples.row("Dernières vidéos", null, -1, Samples.videos(1, 8)));
        fragment.update(Samples.row("Les plus regardées", null, -1, Samples.videos(4, 8)));
        fragment.showProgressBar(false);
        Preview.idle(800);
        Preview.shoot(activity, "channel-0");
        Preview.press(activity, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.shoot(activity, "channel-1-down");
        Preview.press(activity, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_UP);
        Preview.shoot(activity, "channel-2-search");
    }
}
