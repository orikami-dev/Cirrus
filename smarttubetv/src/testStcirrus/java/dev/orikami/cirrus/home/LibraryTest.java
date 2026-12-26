package dev.orikami.cirrus.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;

import org.junit.Test;

import java.util.List;

import dev.orikami.cirrus.BrowsePreview;
import dev.orikami.cirrus.Preview;
import dev.orikami.cirrus.Samples;

/** The library: one page, its strip and the videos under it, with the remote. */
public class LibraryTest extends BrowsePreview {
    /** The menu has one line less, and the history is right under the library. */
    @Test
    public void menu() {
        start();
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        for (int i = 0; i < 6; i++) { // the presenter remembers the page of the test before
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_UP);
        }
        StringBuilder names = new StringBuilder(focusedName());
        for (int i = 0; i < 6; i++) {
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
            names.append(", ").append(focusedName());
        }
        assertEquals("Accueil, Explorer, Bibliothèque, Historique, Recherche, Comptes, Paramètres", names.toString());
    }

    @Test
    public void opensOnTheSubscriptions() throws Exception {
        openLibrary();
        assertEquals(MediaGroup.TYPE_SUBSCRIPTIONS, currentSection());
        assertTrue(focusedCard(), focusedCard().contains("Traverser les Alpes"));
        Preview.shoot(mActivity, "library-0");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.shoot(mActivity, "library-1-down");

        // Back: the top of the page, then the menu
        Preview.press(mActivity, KeyEvent.KEYCODE_BACK);
        assertEquals("Abonnements", focusedName());
        Preview.shoot(mActivity, "library-2-strip");
        Preview.press(mActivity, KeyEvent.KEYCODE_BACK);
        assertEquals("Bibliothèque", focusedName());
    }

    @Test
    public void stripChangesThePage() throws Exception {
        openLibrary();
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_UP);
        assertEquals("Abonnements", focusedName());

        // The page only changes once the focus rests
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("Playlists", focusedName());
        Preview.idle(500);
        assertEquals(MediaGroup.TYPE_USER_PLAYLISTS, currentSection());
        assertEquals("the focus stays in the strip", "Playlists", focusedName());

        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("Mes vidéos", focusedName());

        // The first channel, right after the sections
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("Grand Air", focusedName());
        Preview.idle(500);
        assertEquals(MediaGroup.TYPE_CHANNEL_UPLOADS, currentSection());
        mFragment.updateSection(Samples.row("Grand Air", section(MediaGroup.TYPE_CHANNEL_UPLOADS), 1, Samples.videos(3, 12)));
        mFragment.showProgressBar(false);
        Preview.idle(800);
        Preview.shoot(mActivity, "library-3-channel");

        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue(focusedCard(), focusedCard().contains("Bivouac"));
        Preview.shoot(mActivity, "library-4-channel-videos");

        // From a channel, Back goes to the start of the strip before the menu
        Preview.press(mActivity, KeyEvent.KEYCODE_BACK);
        assertEquals("Grand Air", focusedName());
        Preview.press(mActivity, KeyEvent.KEYCODE_BACK);
        assertEquals("Abonnements", focusedName());
        Preview.press(mActivity, KeyEvent.KEYCODE_BACK);
        assertEquals("Bibliothèque", focusedName());
    }

    /** A late answer for the page that was left never lands in the next one. */
    @Test
    public void lateAnswerIsIgnored() {
        openLibrary();
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT);
        Preview.idle(500);
        assertEquals(MediaGroup.TYPE_MY_VIDEOS, currentSection());
        mFragment.updateSection(Samples.row("Abonnements", section(MediaGroup.TYPE_SUBSCRIPTIONS), -1, Samples.videos(0, 12)));
        Preview.idle(500);
        assertTrue(mFragment.isEmpty());
    }

    @Test
    public void unsubscribedChannelLeavesTheStrip() {
        openLibrary();
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("Grand Air", focusedName());
        Preview.idle(500);
        Video channel = channels().get(0);
        mFragment.updateSection(Samples.removed(channel));
        Preview.idle(500);
        assertFalse("Grand Air".equals(focusedName()));
    }

    @Test
    public void historyIsOneClickAway() throws Exception {
        start();
        openFromMenu("Historique");
        assertEquals(MediaGroup.TYPE_HISTORY, currentSection());
        show(MediaGroup.TYPE_HISTORY, "Historique", -1, Samples.videos(0, 16));
        mFragment.showProgressBar(false);
        Preview.idle(800);
        Preview.shoot(mActivity, "history-0");
        Preview.press(mActivity, KeyEvent.KEYCODE_BACK);
        assertEquals("Historique", focusedName());
    }

    private void openLibrary() {
        start();
        openFromMenu("Bibliothèque");
        mFragment.showChannels(channels());
        show(MediaGroup.TYPE_SUBSCRIPTIONS, "Abonnements", -1, Samples.videos(0, 24));
        mFragment.showProgressBar(false);
        Preview.idle(1000);
    }

    private List<Video> channels() {
        return Samples.channels(section(MediaGroup.TYPE_CHANNEL_UPLOADS));
    }

    private int currentSection() {
        return BrowsePresenter.instance(mActivity).getCurrentSection().getId();
    }
}
