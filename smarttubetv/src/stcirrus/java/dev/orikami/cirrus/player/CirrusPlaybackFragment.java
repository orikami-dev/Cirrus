package dev.orikami.cirrus.player;

import android.content.Context;

import androidx.leanback.media.PlayerAdapter;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.PlayerBar;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.other.VideoPlayerGlue;

/** Player of SmartTube with the controls of Breeze. Named in fragment_playback.xml. */
public class CirrusPlaybackFragment extends PlaybackFragment {
    @Override
    protected VideoPlayerGlue createPlayerGlue(Context context, PlayerAdapter playerAdapter,
                                               VideoPlayerGlue.OnActionClickedListener listener) {
        return new CirrusPlayerGlue(context, playerAdapter, listener);
    }

    @Override
    public void hideControlsOverlay(boolean runAnimation) {
        super.hideControlsOverlay(runAnimation);

        PlayerBar bar = getView() != null ? getView().findViewById(R.id.control_bar) : null;
        if (bar != null) {
            bar.forgetFocus();
        }
    }
}
