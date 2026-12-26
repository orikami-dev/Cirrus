package dev.orikami.cirrus.update;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

/** When to look for a version, and when to talk about it. */
@RunWith(RobolectricTestRunner.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(application = Application.class)
public class UpdateStoreTest {
    private static final String ABI = "armeabi-v7a";
    private static final long HOUR = 3_600_000;
    private static final long NOW = 1_800_000_000_000L;
    private final UpdateInfo mInfo = UpdateInfo.parse(FakeGitHub.check("1.4", new byte[1]), ABI);
    private UpdateStore mStore;

    @Before
    public void setUp() {
        mStore = new UpdateStore(RuntimeEnvironment.getApplication());
    }

    @Test
    public void looksOnceADay() {
        assertTrue(mStore.shouldCheck(NOW));
        mStore.onChecked(NOW, null);
        assertFalse(mStore.shouldCheck(NOW + 23 * HOUR));
        assertTrue(mStore.shouldCheck(NOW + 24 * HOUR));
    }

    @Test
    public void looksAgainInAnHourAfterAFailure() {
        mStore.onFailed(NOW);
        assertFalse(mStore.shouldCheck(NOW + HOUR / 2));
        assertTrue(mStore.shouldCheck(NOW + HOUR));
    }

    @Test
    public void neverLooksByItselfWhenTurnedOff() {
        mStore.onChecked(NOW, mInfo);
        mStore.setAutomatic(false);
        assertFalse(mStore.shouldCheck(NOW + 48 * HOUR));
        assertFalse(mStore.shouldOffer(mInfo, NOW));
    }

    @Test
    public void aWrongClockDoesNotStopTheUpdates() {
        mStore.onChecked(NOW + 9_000 * HOUR, mInfo);
        mStore.later(mInfo, NOW + 9_000 * HOUR);
        assertTrue(mStore.shouldCheck(NOW));
        assertTrue(mStore.shouldOffer(mInfo, NOW));
    }

    @Test
    public void remembersTheVersionThatWaits() {
        assertNull(mStore.getPending(ABI, "1.3"));
        mStore.onChecked(NOW, mInfo);
        UpdateInfo pending = new UpdateStore(RuntimeEnvironment.getApplication()).getPending(ABI, "1.3");
        assertNotNull(pending);
        assertEquals("1.4", pending.version);
    }

    @Test
    public void nothingWaitsOnceItIsInstalled() {
        mStore.onChecked(NOW, mInfo);
        assertNull(mStore.getPending(ABI, "1.4"));
    }

    @Test
    public void aWithdrawnVersionNoLongerWaits() {
        mStore.onChecked(NOW, mInfo);
        mStore.onChecked(NOW + 24 * HOUR, null);
        assertNull(mStore.getPending(ABI, "1.3"));
    }

    @Test
    public void laterIsTomorrow() {
        assertTrue(mStore.shouldOffer(mInfo, NOW));
        mStore.later(mInfo, NOW);
        assertFalse(mStore.shouldOffer(mInfo, NOW + 12 * HOUR));
        assertTrue(mStore.shouldOffer(mInfo, NOW + 24 * HOUR));
        assertFalse(mStore.isIgnored(mInfo));
    }

    @Test
    public void anIgnoredVersionIsNotOfferedAgainButTheNextOneIs() {
        mStore.ignore(mInfo);
        assertTrue(mStore.isIgnored(mInfo));
        assertFalse(mStore.shouldOffer(mInfo, NOW + 1_000 * HOUR));

        UpdateInfo next = UpdateInfo.parse(FakeGitHub.check("1.5", new byte[1]), ABI);
        assertFalse(mStore.isIgnored(next));
        assertTrue(mStore.shouldOffer(next, NOW));
    }
}
