package dev.orikami.cirrus;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;

import org.junit.Test;

/** From one page to the other with the remote: the menu, Back, and the way out. */
public class PagesPreviewTest extends BrowsePreview {
    @Test
    public void pages() throws Exception {
        start();
        openFromMenu("Accueil");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Accueil", focusedName());
        Preview.shoot(mActivity, "pages-0-rail");

        openFromMenu("Bibliothèque");
        show(MediaGroup.TYPE_SUBSCRIPTIONS, "Abonnements", -1, Samples.videos(0, 24));
        mFragment.showProgressBar(false);
        Preview.idle(1000);
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("the menu opens on the page", "Bibliothèque", focusedName());
        Preview.shoot(mActivity, "pages-1-rail-library");

        // Right: back to the video
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue(focusedCard(), focusedCard().contains("Traverser"));

        openFromMenu("Paramètres");
        Preview.shoot(mActivity, "pages-2-settings");

        // Back: the menu, the home page, then out
        Preview.press(mActivity, KeyEvent.KEYCODE_BACK);
        assertEquals("Paramètres", focusedName());
        Preview.press(mActivity, KeyEvent.KEYCODE_BACK);
        assertEquals("Accueil", focusedName());
    }

    /** The page is empty until YouTube answers: the remote still goes to the strip and to the menu. */
    @Test
    public void emptyPage() {
        start();
        openFromMenu("Explorer");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_UP);
        assertEquals("Musique", focusedName());
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Explorer", focusedName());
    }
}
