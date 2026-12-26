package dev.orikami.cirrus.settings;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** What comes after a video, under a short name. */
public final class PlaybackModes {
    static final int[][] NAMES = {
            {R.string.cirrus_set_next_auto, PlayerConstants.PLAYBACK_MODE_ALL},
            {R.string.cirrus_set_next_list, PlayerConstants.PLAYBACK_MODE_LIST},
            {R.string.cirrus_set_next_pause, PlayerConstants.PLAYBACK_MODE_PAUSE},
            {R.string.cirrus_set_next_close, PlayerConstants.PLAYBACK_MODE_CLOSE},
            {R.string.cirrus_set_next_repeat, PlayerConstants.PLAYBACK_MODE_ONE},
            {R.string.cirrus_set_next_shuffle, PlayerConstants.PLAYBACK_MODE_SHUFFLE},
            {R.string.cirrus_set_next_reverse, PlayerConstants.PLAYBACK_MODE_REVERSE_LIST}};

    private PlaybackModes() {
    }

    public static int getName(int mode) {
        for (int[] name : NAMES) {
            if (name[1] == mode) {
                return name[0];
            }
        }
        return NAMES[0][0];
    }
}
