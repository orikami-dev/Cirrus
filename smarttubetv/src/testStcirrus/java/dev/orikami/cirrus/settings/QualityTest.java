package dev.orikami.cirrus.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem.VideoPreset;
import com.liskovsoft.smartyoutubetv2.common.misc.AppDataSourceManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.util.Arrays;

/** The real list of formats of SmartTube, reduced to definitions. */
@RunWith(RobolectricTestRunner.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(application = Application.class)
public class QualityTest {
    private VideoPreset[] mPresets;

    @Before
    public void setUp() {
        mPresets = AppDataSourceManager.instance().getVideoPresets();
    }

    @Test
    public void theBestDefinitionFirst() {
        assertEquals(Arrays.asList(4320, 2160, 1440, 1080, 720, 480, 360), Quality.getHeights(mPresets, preset -> true));
    }

    @Test
    public void onlyWhatTheDevicePlays() {
        assertEquals(Arrays.asList(1080, 720, 480, 360), Quality.getHeights(mPresets, preset -> preset.getHeight() <= 1080));
    }

    @Test
    public void theLightestCodecAndTheHighestFrameRate() {
        VideoPreset preset = Quality.getPreset(mPresets, Quality.find(mPresets, any -> true, 1080, false));
        assertNotNull(preset);
        assertEquals("1080p    60fps    vp9", preset.name);
    }

    @Test
    public void anotherCodecWhenTheDeviceHasNoVp9() {
        VideoPreset preset = Quality.getPreset(mPresets, Quality.find(mPresets, any -> !any.name.contains("vp9"), 1080, false));
        assertNotNull(preset);
        assertEquals("1080p    60fps    avc", preset.name);
    }

    @Test
    public void hdrOnlyWhenAsked() {
        FormatItem hdr = Quality.find(mPresets, any -> true, 2160, true);
        VideoPreset preset = Quality.getPreset(mPresets, hdr);
        assertNotNull(preset);
        assertTrue(Quality.isHdr(preset.name));
        assertNull(Quality.find(mPresets, any -> true, 480, true));
    }

    @Test
    public void anAutomaticQualityHasNoPreset() {
        assertNull(Quality.getPreset(mPresets, null));
        assertNull(Quality.getPreset(mPresets, FormatItem.VIDEO_AUTO));
    }

    @Test
    public void labels() {
        assertEquals("8K", Quality.getLabel(4320));
        assertEquals("4K", Quality.getLabel(2160));
        assertEquals("1080p", Quality.getLabel(1080));
    }
}
