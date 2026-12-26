package dev.orikami.cirrus.update;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.Application;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Random;

/** The announcement and the APK, from GitHub to the cache of the app. */
@RunWith(RobolectricTestRunner.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(application = Application.class)
public class UpdateClientTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();
    private final FakeGitHub mGitHub = new FakeGitHub();
    private final UpdateClient mClient = new UpdateClient(mGitHub);
    private final byte[] mApk = new byte[300_000];
    private File mFile;
    private UpdateInfo mInfo;

    @Before
    public void setUp() {
        new Random(1).nextBytes(mApk);
        mFile = new File(folder.getRoot(), "update.apk");
        mGitHub.release("9.0", mApk);
        mInfo = UpdateInfo.parse(FakeGitHub.check("9.0", mApk), "armeabi-v7a");
    }

    @Test
    public void readsTheAnnouncement() throws Exception {
        assertEquals(FakeGitHub.check("9.0", mApk), mClient.readCheck());
    }

    @Test
    public void saysNothingAboutTheTv() throws Exception {
        mClient.readCheck();
        assertEquals("Cirrus", mGitHub.lastUserAgent);
    }

    @Test
    public void noAnnouncementYet() throws Exception {
        mGitHub.page(FakeGitHub.CHECK, 404, new byte[0]);
        assertNull(mClient.readCheck());
    }

    @Test
    public void aServerInTroubleIsAnError() {
        mGitHub.page(FakeGitHub.CHECK, 503, new byte[0]);
        assertThrows(IOException.class, mClient::readCheck);
    }

    @Test
    public void refusesAnEndlessAnnouncement() {
        mGitHub.page(FakeGitHub.CHECK, new byte[64 * 1024 + 1]);
        assertThrows(IOException.class, mClient::readCheck);
    }

    @Test
    public void downloadsTheApk() throws Exception {
        long[] last = new long[1];
        mClient.download(mInfo, mFile, done -> {
            assertTrue(done >= last[0]);
            last[0] = done;
            return true;
        });
        assertArrayEquals(mApk, Files.readAllBytes(mFile.toPath()));
        assertEquals(mApk.length, last[0]);
        assertNothingElseLeft();
    }

    @Test
    public void refusesAnApkThatWasChanged() {
        byte[] changed = mApk.clone();
        changed[1000]++;
        mGitHub.page(FakeGitHub.STORAGE, changed);
        assertThrows(UpdateClient.RefusedException.class, this::download);
        assertFalse(mFile.exists());
        assertNothingElseLeft();
    }

    @Test
    public void refusesAnApkOfAnotherSize() {
        mGitHub.page(FakeGitHub.STORAGE, new byte[mApk.length * 2]);
        assertThrows(UpdateClient.RefusedException.class, this::download);
        assertFalse(mFile.exists());
    }

    @Test
    public void refusesToBeSentElsewhere() {
        mGitHub.redirect(FakeGitHub.APK, "https://example.org/apk").page("https://example.org/apk", mApk);
        assertThrows(UpdateClient.RefusedException.class, this::download);
        assertFalse(mGitHub.asked.contains("https://example.org/apk"));
    }

    @Test
    public void neverTurnsInCircles() {
        mGitHub.redirect(FakeGitHub.STORAGE, FakeGitHub.APK);
        assertThrows(IOException.class, this::download);
        assertTrue(mGitHub.asked.size() < 10);
    }

    @Test
    public void aLostConnectionLeavesNothing() {
        mGitHub.cut(FakeGitHub.STORAGE, 100_000);
        IOException error = assertThrows(IOException.class, this::download);
        assertFalse(error instanceof UpdateClient.RefusedException);
        assertFalse(mFile.exists());
        assertNothingElseLeft();
    }

    @Test
    public void stopsWhenItIsCancelled() {
        assertThrows(UpdateClient.CancelledException.class, () -> mClient.download(mInfo, mFile, done -> done < 50_000));
        assertFalse(mFile.exists());
        assertNothingElseLeft();
    }

    @Test
    public void knowsAFileAlreadyDownloaded() throws Exception {
        assertFalse(UpdateClient.isDownloaded(mInfo, mFile));
        download();
        assertTrue(UpdateClient.isDownloaded(mInfo, mFile));
        Files.write(mFile.toPath(), new byte[mApk.length]);
        assertFalse(UpdateClient.isDownloaded(mInfo, mFile));
    }

    private interface Action {
        void run() throws IOException;
    }

    private static <T extends IOException> T assertThrows(Class<T> type, Action action) {
        try {
            action.run();
        } catch (IOException e) {
            assertTrue("Unexpected " + e, type.isInstance(e));
            return type.cast(e);
        }
        fail("No " + type.getSimpleName());
        return null;
    }

    private void download() throws IOException {
        mClient.download(mInfo, mFile, done -> true);
    }

    private void assertNothingElseLeft() {
        for (File file : folder.getRoot().listFiles()) {
            assertEquals(mFile, file);
        }
    }
}
