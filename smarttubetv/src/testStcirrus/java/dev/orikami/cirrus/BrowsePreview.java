package dev.orikami.cirrus;

import static org.junit.Assert.assertNotNull;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

import org.junit.Before;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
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

    @Before
    public void setUp() {
        Preview.prepare();
    }

    protected void start() {
        mActivity = Robolectric.buildActivity(CirrusBrowseActivity.class).setup().get();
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
