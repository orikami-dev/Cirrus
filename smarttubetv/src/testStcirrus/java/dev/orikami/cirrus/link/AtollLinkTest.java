package dev.orikami.cirrus.link;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService.State;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** Which video the home screen offers to resume. */
public class AtollLinkTest {
    private static final long MINUTE = 60_000;
    private final List<State> mStates = new ArrayList<>();

    @Test
    public void nothingWatched() {
        assertNull(find());
    }

    @Test
    public void lastOneIsOffered() {
        add("first", 5 * MINUTE, 20 * MINUTE);
        add("last", 7 * MINUTE, 20 * MINUTE);
        assertEquals("last", find());
    }

    @Test
    public void olderSessionsAreIgnored() {
        add("old", 5 * MINUTE, 20 * MINUTE);
        assertNull(AtollLink.findLast(mStates, Long.MAX_VALUE));
    }

    @Test
    public void clipsPrivateLiveAndShortVideosAreSkipped() {
        add("film", 5 * MINUTE, 20 * MINUTE);
        add("clip", MINUTE, 4 * MINUTE).finishOnEnded = true;
        add("private", MINUTE, 4 * MINUTE).isWatchedIncognito = true;
        add("live", MINUTE, 40 * MINUTE).isLive = true;
        add("short", 20_000, 10 * MINUTE).isShorts = true;
        assertEquals("film", find());
    }

    @Test
    public void finishedOrBarelyStartedIsNotResumed() {
        assertTrue(AtollLink.isUnfinished(new State(new Video(), 5 * MINUTE, 20 * MINUTE)));
        assertFalse(AtollLink.isUnfinished(new State(new Video(), 2_000, 20 * MINUTE)));
        assertFalse(AtollLink.isUnfinished(new State(new Video(), 20 * MINUTE - 5_000, 20 * MINUTE)));
        assertFalse(AtollLink.isUnfinished(new State(new Video(), 20 * MINUTE, 20 * MINUTE)));
        assertFalse(AtollLink.isUnfinished(new State(new Video(), 5 * MINUTE, -1)));
    }

    private String find() {
        State state = AtollLink.findLast(mStates, 0);
        return state != null ? state.video.videoId : null;
    }

    private Video add(String id, long positionMs, long durationMs) {
        Video video = new Video();
        video.videoId = id;
        video.title = id;
        mStates.add(new State(video, positionMs, durationMs));
        return video;
    }
}
