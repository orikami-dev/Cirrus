package dev.orikami.cirrus.ui;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.utils.ClickbaitRemover;

/** The picture of a video when it is shown larger than a card. */
public final class Pictures {
    private Pictures() {
    }

    /** The largest one of YouTube, unless the user prefers a frame of the video or the pictures of DeArrow. */
    public static String getLarge(Video video, int thumbQuality) {
        boolean isReplaced = thumbQuality != ClickbaitRemover.THUMB_QUALITY_DEFAULT || video.altCardImageUrl != null;
        return isReplaced || video.bgImageUrl == null ? ClickbaitRemover.updateThumbnail(video, thumbQuality) : video.bgImageUrl;
    }
}
