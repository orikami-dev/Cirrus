package dev.orikami.cirrus;

import android.provider.Settings;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.leanback.widget.PlaybackControlsRow;

import com.bumptech.glide.Glide;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.MainUISettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.other.VideoPlayerGlue;

import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSystemClock;
import org.robolectric.util.ReflectionHelpers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

/** The pictures of the README, in English (docs/screenshots). The videos and the channels are made up. */
@Config(qualifiers = "en-w960dp-h540dp-land-television-xhdpi-notouch-dpad")
public class ReadmeImagesTest extends BrowsePreview {
    private static final String[] CHANNELS = {
            "Open Air", "Wide Sea", "City Walks", "Curious", "North Workshop", "Garden Side", "Rails", "The Pot"};
    private static final String[] PICTURES = {"00", "12", "41", "20", "32", "51", "60", "01"};

    @Override
    public void setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        ShadowSystemClock.advanceBy(Duration.ofMinutes(20 * 60 + 30));
        Settings.System.putString(RuntimeEnvironment.getApplication().getContentResolver(), Settings.System.TIME_12_24, "24");
        super.setUp();
    }

    /** All at once: the pictures are only loaded in the first test of a class. */
    @Test
    public void images() throws Exception {
        home();
        themes();
        mActivity.finishReally();
        explore();
        mActivity.finishReally();
        channels();
        mActivity.finishReally();
        player();
    }

    private void home() throws Exception {
        showHome();
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        Preview.shoot(mActivity, "readme-home");
    }

    private void explore() throws Exception {
        start();
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.shoot(mActivity, "readme-explore");
    }

    private void channels() throws Exception {
        start();
        open(MediaGroup.TYPE_CHANNEL_UPLOADS);
        List<Video> channels = new ArrayList<>();
        for (int i = 0; i < CHANNELS.length; i++) {
            Video channel = new Video();
            channel.id = 5000 + i;
            channel.channelId = "channel" + i;
            channel.title = CHANNELS[i];
            channel.hasNewContent = i < 3;
            channel.cardImageUrl = Samples.thumb(PICTURES[i]);
            channels.add(channel);
        }
        BrowseSection section = section(MediaGroup.TYPE_CHANNEL_UPLOADS);
        mFragment.updateSection(Samples.row("Channels", section, 0, channels));
        Preview.idle(1200); // the first channel takes the focus, then its videos come
        mFragment.updateSection(Samples.row(CHANNELS[0], section, 1, Samples.videos(0, 12)));
        mFragment.showProgressBar(false);
        Preview.idle(1200);
        Preview.shoot(mActivity, "readme-channels");
    }

    /** With the home page behind. */
    private void themes() throws Exception {
        MainUISettingsPresenter.instance(mActivity).show();
        AppDialogActivity dialog = Robolectric.buildActivity(AppDialogActivity.class).setup().get();
        Preview.idle(1000);
        Preview.press(dialog, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(1000);
        Preview.press(dialog, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(1000);
        Preview.shoot(mActivity, "readme-behind");
        Preview.shoot(dialog, "readme-themes", "readme-behind");
        dialog.finish();
        MainUIData data = MainUIData.instance(mActivity);
        data.setColorScheme(data.getColorSchemes().get(0));
    }

    private void player() throws Exception {
        PlaybackActivity player = Robolectric.buildActivity(PlaybackActivity.class).setup().get();
        Preview.idle(500);
        PlaybackFragment playback =
                (PlaybackFragment) player.getSupportFragmentManager().findFragmentById(R.id.playback_controls_fragment);

        ImageView picture = new ImageView(player); // in place of the video
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ((ViewGroup) player.findViewById(R.id.surface_root)).addView(picture, 0,
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Glide.with(player).load(Samples.thumb("12")).into(picture);

        Video video = Samples.videos(1, 1).get(0);
        video.author = "Wide Sea";
        playback.setVideo(video);
        playback.updateSuggestions(Samples.row("Suggestions", null, 0, Samples.videos(2, 8)));
        playback.showProgressBar(false);

        VideoPlayerGlue glue = ReflectionHelpers.getField(playback, "mPlayerGlue");
        glue.setQualityInfo("2160p60 HDR");
        SeekBarSegment segment = new SeekBarSegment();
        segment.startProgress = 0.62f;
        segment.endProgress = 0.67f;
        segment.color = 0xFF34C759;
        glue.setButtonState(R.id.action_thumbs_up, PlayerUI.BUTTON_ON);
        glue.setButtonState(R.id.action_subscribe, PlayerUI.BUTTON_ON);
        playback.showOverlay(true);
        Preview.idle(500);
        glue.setSeekBarSegments(Collections.singletonList(segment));
        PlaybackControlsRow row = glue.getControlsRow();
        row.setDuration((41 * 60 + 7) * 1000);
        row.setCurrentPosition((18 * 60 + 55) * 1000);
        row.setBufferedPosition(23 * 60 * 1000);
        Preview.idle(500);
        Preview.press(player, KeyEvent.KEYCODE_DPAD_DOWN);
        ((TextView) player.findViewById(R.id.date_time)).setText("20:30"); // this one follows the real clock
        Preview.shoot(player, "readme-player");
    }

    private void showHome() {
        start();
        BrowseSection home = section(MediaGroup.TYPE_HOME);
        VideoGroup clear = VideoGroup.from(home);
        clear.setAction(VideoGroup.ACTION_REPLACE);
        mFragment.updateSection(clear);
        List<Video> resume = Samples.videos(0, 6);
        float[] percents = {62, 35, 80, 15, 50, 91};
        for (int i = 0; i < resume.size(); i++) {
            resume.get(i).percentWatched = percents[i];
        }
        show(MediaGroup.TYPE_HOME, "Continue watching", 0, resume);
        show(MediaGroup.TYPE_HOME, "Subscriptions", 1, Samples.videos(4, 8));
        show(MediaGroup.TYPE_HOME, "Recommended", 2, Samples.videos(8, 8));
        mFragment.showProgressBar(false);
        Preview.idle(3000);
    }
}
