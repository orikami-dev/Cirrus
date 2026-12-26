package dev.orikami.cirrus.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.embedplayer.EmbedPlayerView;

import org.junit.Test;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

import dev.orikami.cirrus.BrowsePreview;
import dev.orikami.cirrus.Preview;
import dev.orikami.cirrus.Samples;

/** On the home page, the preview of a video plays in the showcase, never in its card. */
@Config(sdk = 30) // the version of the TV
public class HeroPreviewTest extends BrowsePreview {
    private final List<Video> mVideos = Samples.videos(0, 6);

    @Test
    public void playsInTheShowcase() {
        openHome(MainUIData.CARD_PREVIEW_MUTED);
        Preview.idle(1000);
        assertNull("too early", player(hero()));

        Preview.idle(2000);
        assertNotNull(player(hero()));
        assertEquals(mVideos.get(0).videoId, player(hero()).getVideo().videoId);
        assertTrue(player(hero()).isEmbedMuted());
        assertNull("in the card", player(page()));
    }

    @Test
    public void followsTheFocus() {
        openHome(MainUIData.CARD_PREVIEW_FULL);
        Preview.idle(3000);
        EmbedPlayerView first = player(hero());
        assertNotNull(first);

        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("the picture is back at once", 0, first.getAlpha(), 0);
        Preview.idle(600);
        assertNull("the player of the video before is released", player(hero()));

        Preview.idle(2500);
        assertEquals(mVideos.get(1).videoId, player(hero()).getVideo().videoId);
        assertNull("in the card", player(page()));
    }

    /** There and back before the showcase has changed: its video plays again. */
    @Test
    public void backToTheSameVideo() {
        openHome(MainUIData.CARD_PREVIEW_MUTED);
        Preview.idle(3000);
        hero().onVideoSelected(mVideos.get(1), "Reprendre");
        Preview.idle(100); // less than the showcase waits
        hero().onVideoSelected(mVideos.get(0), "Reprendre");
        Preview.idle(3000);
        assertNotNull(player(hero()));
        assertEquals(mVideos.get(0).videoId, player(hero()).getVideo().videoId);
    }

    @Test
    public void stopsWithThePage() {
        openHome(MainUIData.CARD_PREVIEW_MUTED);
        Preview.idle(3000);
        assertNotNull(player(hero()));

        open(MediaGroup.TYPE_SUBSCRIPTIONS);
        Preview.idle(600);
        assertNull(player(hero()));
    }

    /** The large player needs the decoder of the TV: it must be free at once. */
    @Test
    public void stopsBeforeAVideoOpens() {
        openHome(MainUIData.CARD_PREVIEW_MUTED);
        Preview.idle(3000);
        assertNotNull(player(hero()));

        mActivity.getWindow().getDecorView().findFocus().performClick();
        assertNull(player(hero()));
    }

    @Test
    public void nothingWhenOff() {
        openHome(MainUIData.CARD_PREVIEW_DISABLED);
        Preview.idle(4000);
        assertNull(player(hero()));
        assertNull(player(page()));
    }

    private void openHome(int preview) {
        MainUIData.instance(RuntimeEnvironment.getApplication()).setCardPreviewType(preview);
        start();
        open(MediaGroup.TYPE_HOME); // the presenter remembers the page of the test before
        show(MediaGroup.TYPE_HOME, "Reprendre", 0, mVideos);
        show(MediaGroup.TYPE_HOME, "Abonnements", 1, Samples.videos(4, 8));
        mFragment.showProgressBar(false);
        Preview.idle(400);
        assertTrue(focusedCard(), focusedCard().contains("Traverser les Alpes"));
    }

    private HeroView hero() {
        return mActivity.findViewById(R.id.cirrus_hero);
    }

    private View page() {
        return mActivity.findViewById(R.id.cirrus_page);
    }

    private static EmbedPlayerView player(View view) {
        if (view instanceof EmbedPlayerView) {
            return (EmbedPlayerView) view;
        }
        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                EmbedPlayerView player = player(((ViewGroup) view).getChildAt(i));
                if (player != null) {
                    return player;
                }
            }
        }
        return null;
    }
}
