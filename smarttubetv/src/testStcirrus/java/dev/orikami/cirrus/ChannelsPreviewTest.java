package dev.orikami.cirrus;

import android.view.KeyEvent;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** The channels on the left, their videos on the right. */
public class ChannelsPreviewTest extends BrowsePreview {
    private static final String[] CHANNELS = {
            "Grand Air", "Cap Large", "Rues du monde", "Curieux", "Atelier Nord", "Côté Jardin", "Rails", "La Cocotte"};

    @Test
    public void channels() throws Exception {
        start();
        open(MediaGroup.TYPE_CHANNEL_UPLOADS);
        List<Video> channels = new ArrayList<>();
        for (int i = 0; i < CHANNELS.length; i++) {
            Video channel = new Video();
            channel.id = 5000 + i;
            channel.channelId = "channel" + i;
            channel.title = CHANNELS[i];
            channel.hasNewContent = i < 3;
            channel.cardImageUrl = Samples.thumb(new String[]{"00", "12", "41", "20", "32", "51", "60", "01"}[i]);
            channels.add(channel);
        }
        BrowseSection section = section(MediaGroup.TYPE_CHANNEL_UPLOADS);
        mFragment.updateSection(Samples.row("Chaînes", section, 0, channels));
        Preview.idle(1200); // the first channel takes the focus, then its videos come
        mFragment.updateSection(Samples.row("Grand Air", section, 1, Samples.videos(0, 12)));
        mFragment.showProgressBar(false);
        Preview.idle(1200);
        Preview.shoot(mActivity, "channels-0");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.idle(1200);
        mFragment.updateSection(Samples.row("Cap Large", section, 1, Samples.videos(3, 12)));
        mFragment.showProgressBar(false);
        Preview.idle(1200);
        Preview.shoot(mActivity, "channels-1-down");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        Preview.shoot(mActivity, "channels-2-videos");
    }
}
