package dev.orikami.cirrus;

import static org.junit.Assert.assertNotNull;

import android.view.KeyEvent;
import android.view.View;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

import org.junit.After;
import org.junit.Before;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

import java.util.List;

import dev.orikami.cirrus.home.CirrusBrowseActivity;
import dev.orikami.cirrus.home.CirrusBrowseFragment;

/** Shows the real screens as on a 1920x1080 TV, moves with the keys of the remote and saves captures. */
@RunWith(RobolectricTestRunner.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "fr-w960dp-h540dp-land-television-xhdpi-notouch-dpad")
public abstract class BrowsePreview {
    protected CirrusBrowseActivity mActivity;
    protected CirrusBrowseFragment mFragment;
    private ActivityController<CirrusBrowseActivity> mController;

    @Before
    public void setUp() {
        Preview.prepare();
    }

    /** A frame still expected at the end would hold back the messages of the next test. */
    @After
    public void tearDown() {
        if (mController != null) {
            mController.pause().stop().destroy();
            Preview.idle(500);
        }
    }

    protected void start() {
        mController = Robolectric.buildActivity(CirrusBrowseActivity.class).setup();
        mActivity = mController.get();
        Preview.idle(500);
        mFragment = (CirrusBrowseFragment) mActivity.getSupportFragmentManager().getFragments().get(0);
        assertNotNull(mFragment);
    }

    protected BrowseSection section(int id) {
        List<BrowseSection> sections = ReflectionHelpers.getField(mFragment, "mSections");
        for (BrowseSection section : sections) {
            if (section.getId() == id) {
                return section;
            }
        }
        throw new AssertionError("No section " + id);
    }

    /** From the page to a place of the menu, with the remote. */
    protected void openFromMenu(String name) {
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        for (String previous = ""; !previous.equals(focusedName()); ) {
            previous = focusedName();
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_UP);
        }
        goTo(name);
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(1000);
    }

    /** Down to the line with this name. */
    protected void goTo(String name) {
        for (int i = 0; i < 40; i++) {
            if (focusedName().startsWith(name)) {
                return;
            }
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
        }
        throw new AssertionError("No « " + name + " », stopped on « " + focusedName() + " »");
    }

    /** What a screen reader says of the focused view. */
    protected String focusedName() {
        View focused = mActivity.getWindow().getDecorView().findFocus();
        return focused != null && focused.getContentDescription() != null ? focused.getContentDescription().toString() : "";
    }

    /** Opens a section, as a tile of Explorer or of the library does. */
    protected void open(int sectionId) {
        List<BrowseSection> sections = ReflectionHelpers.getField(mFragment, "mSections");
        mFragment.selectSection(sections.indexOf(section(sectionId)), true);
        Preview.idle(500);
    }

    protected void show(int sectionId, String title, int position, List<Video> videos) {
        mFragment.updateSection(Samples.row(title, section(sectionId), position, videos));
    }
}
