package dev.orikami.cirrus;

import android.content.pm.PackageInfo;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.leanback.widget.PlaybackControlsRow;

import com.bumptech.glide.Glide;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.other.VideoPlayerGlue;

import org.junit.Assert;
import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.util.ReflectionHelpers;

import java.lang.ref.WeakReference;
import java.util.Collections;

/** The player, with a picture in place of the video. */
public class PlayerPreviewTest extends BrowsePreview {
    private PlaybackActivity mPlayer;
    private PlaybackFragment mPlayback;

    @Test
    public void player() throws Exception {
        open();
        Preview.shoot(mPlayer, "player-0-bar");
        Preview.press(mPlayer, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.shoot(mPlayer, "player-1-play");
        Preview.press(mPlayer, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT);
        Preview.shoot(mPlayer, "player-2-save");
        Preview.press(mPlayer, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.idle(800);
        Preview.shoot(mPlayer, "player-3-suggestions");
        Preview.press(mPlayer, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_UP);
        Preview.press(mPlayer, KeyEvent.KEYCODE_DPAD_RIGHT);
        Preview.shoot(mPlayer, "player-4-seek");
        Preview.press(mPlayer, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_DPAD_DOWN);
        for (int i = 0; i < 8; i++) {
            Preview.press(mPlayer, KeyEvent.KEYCODE_DPAD_RIGHT);
        }
        Preview.shoot(mPlayer, "player-5-more");
        PackageInfo breeze = new PackageInfo();
        breeze.packageName = "dev.orikami.breeze";
        Shadows.shadowOf(mPlayer.getPackageManager()).installPackage(breeze);
        Preview.press(mPlayer, KeyEvent.KEYCODE_DPAD_CENTER);
        AppDialogActivity dialog = Robolectric.buildActivity(AppDialogActivity.class).setup().get();
        Preview.idle(1000);
        Preview.shoot(dialog, "player-6-panel", "player-5-more");
        dialog.finish();

        Video video = Samples.videos(4, 1).get(0);
        video.title = "On a traversé l'Islande à pied en plein hiver : 540 km, 32 jours et une tempête que personne n'attendait";
        video.author = "Grand Air";
        mPlayback.setVideo(video);
        Preview.idle(500);
        Preview.shoot(mPlayer, "player-7-long-title");
    }

    private void open() {
        mPlayer = Robolectric.buildActivity(PlaybackActivity.class).setup().get();
        Preview.idle(500);
        mPlayback = (PlaybackFragment) mPlayer.getSupportFragmentManager().findFragmentById(R.id.playback_controls_fragment);

        ImageView picture = new ImageView(mPlayer);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ((ViewGroup) mPlayer.findViewById(R.id.surface_root)).addView(picture, 0,
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Glide.with(mPlayer).load(Samples.thumb("12")).into(picture);

        Video video = Samples.videos(1, 1).get(0);
        video.author = "Cap Large";
        video.commentCount = "1,2 k";
        mPlayback.setVideo(video);
        ReflectionHelpers.setField(PlaybackPresenter.instance(mPlayer), "mVideo", new WeakReference<>(video));
        mPlayback.updateSuggestions(Samples.row("Suggestions", null, 0, Samples.videos(2, 8)));
        mPlayback.updateSuggestions(Samples.row("Autres vidéos de Cap Large", null, 1, Samples.videos(5, 8)));
        mPlayback.showProgressBar(false);

        VideoPlayerGlue glue = ReflectionHelpers.getField(mPlayback, "mPlayerGlue");
        glue.setQualityInfo("2160p60 HDR");
        String line = glue.getSubtitle().toString();
        Assert.assertTrue(line, line.endsWith("1,2\u00A0k\u00A0commentaires"));
        PlaybackControlsRow row = glue.getControlsRow();
        SeekBarSegment segment = new SeekBarSegment();
        segment.startProgress = 0.62f;
        segment.endProgress = 0.67f;
        segment.color = 0xFF34C759;
        glue.setButtonState(R.id.action_thumbs_up, PlayerUI.BUTTON_ON);
        glue.setButtonState(R.id.action_subscribe, PlayerUI.BUTTON_ON);
        mPlayback.showOverlay(true);
        Preview.idle(500);
        glue.setSeekBarSegments(Collections.singletonList(segment));
        row.setDuration((41 * 60 + 7) * 1000);
        row.setCurrentPosition((18 * 60 + 55) * 1000);
        row.setBufferedPosition(23 * 60 * 1000);
        Preview.idle(500);
    }
}
