package dev.orikami.cirrus.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;
import android.view.View;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.service.SidebarService;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import dev.orikami.cirrus.BrowsePreview;
import dev.orikami.cirrus.Preview;
import dev.orikami.cirrus.Samples;

/** Explore: the sections in the strip, their videos right under it. */
public class ExploreTest extends BrowsePreview {
    @Test
    public void explore() throws Exception {
        start();
        openFromMenu("Explorer");
        assertEquals(MediaGroup.TYPE_MUSIC, currentSection());
        show(MediaGroup.TYPE_MUSIC, "À la une", -1, Samples.videos(2, 6));
        show(MediaGroup.TYPE_MUSIC, "Nouveautés", -1, Samples.videos(8, 8));
        mFragment.showProgressBar(false);
        Preview.idle(1000);
        assertTrue(focusedCard(), focusedCard().contains("La ville, la nuit"));
        int large = focusedWidth();
        Preview.shoot(mActivity, "explore-0");

        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue("only the first row is large", focusedWidth() < large);
        Preview.shoot(mActivity, "explore-1-down");

        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_UP);
        assertEquals("Musique", focusedName());
        Preview.shoot(mActivity, "explore-2-strip");

        // Down before the focus has rested: the page is the one of the choice
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        String choice = focusedName();
        assertFalse("Musique".equals(choice));
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.idle(500);
        assertEquals(MediaGroup.TYPE_GAMING, currentSection());

        // Explore comes back where it was, for as long as the app is open
        openFromMenu("Accueil");
        openFromMenu("Explorer");
        assertEquals(MediaGroup.TYPE_GAMING, currentSection());
    }

    @Test
    public void shortsAreNeverLarge() throws Exception {
        start();
        openFromMenu("Explorer");
        List<Video> shorts = Samples.videos(0, 6);
        for (Video video : shorts) {
            video.isShorts = true;
        }
        show(currentSection(), "Shorts", -1, shorts);
        mFragment.showProgressBar(false);
        Preview.idle(1000);
        assertFalse(mActivity.getWindow().getDecorView().findFocus() instanceof FeatureCard);
    }

    /** Our order the first time, then the one of the user. */
    @Test
    public void order() {
        start();
        SidebarService sidebar = SidebarService.instance(mActivity);
        List<Integer> ours = order(sidebar);
        assertTrue(ours.indexOf(MediaGroup.TYPE_MUSIC) < ours.indexOf(MediaGroup.TYPE_SHORTS));
        assertTrue(ours.indexOf(MediaGroup.TYPE_SUBSCRIPTIONS) < ours.indexOf(MediaGroup.TYPE_USER_PLAYLISTS));

        sidebar.moveSectionDown(MediaGroup.TYPE_MUSIC);
        List<Integer> moved = order(sidebar);
        assertFalse(ours.equals(moved));
        assertFalse(Sections.arrange(sidebar));
        assertEquals(moved, order(sidebar));
        sidebar.moveSectionUp(MediaGroup.TYPE_MUSIC);
    }

    private static List<Integer> order(SidebarService sidebar) {
        List<Integer> result = new ArrayList<>();
        for (Video item : sidebar.getPinnedItems()) {
            result.add(item.sectionId);
        }
        return result;
    }

    private int focusedWidth() {
        View focused = mActivity.getWindow().getDecorView().findFocus();
        return focused.getWidth();
    }

    private int currentSection() {
        return BrowsePresenter.instance(mActivity).getCurrentSection().getId();
    }
}
