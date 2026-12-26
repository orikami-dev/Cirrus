package dev.orikami.cirrus.update;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.view.KeyEvent;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AppUpdatePresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogActivity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowToast;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;

import dev.orikami.cirrus.BrowsePreview;
import dev.orikami.cirrus.Preview;
import dev.orikami.cirrus.home.CirrusBrowseActivity;
import dev.orikami.cirrus.home.CirrusBrowseFragment;

/** « A new version is available »: from the announcement to the installer, with the remote. */
public class UpdatePreviewTest extends BrowsePreview {
    private static final long DAY_MS = 24 * 3_600_000;
    private final Application mContext = RuntimeEnvironment.getApplication();
    private final FakeGitHub mGitHub = new FakeGitHub();
    private final ExecutorService mNetwork = Executors.newCachedThreadPool();
    private final byte[] mApk = new byte[400_000];
    private Updates mUpdates;
    private ActivityController<CirrusBrowseActivity> mHome;
    private long mNow = 1_800_000_000_000L;

    @Before
    public void setUpUpdates() {
        new Random(1).nextBytes(mApk);
        mGitHub.release("9.0", mApk);
        mUpdates = Updates.instance(mContext);
        mUpdates.mClient = new UpdateClient(mGitHub);
        mUpdates.mBackground = Runnable::run; // the answer is already there
        mUpdates.mClock = () -> mNow;
        mUpdates.mAbi = "armeabi-v7a";
    }

    /** The next test has its own application, and must not wait for the last frame of this one. */
    @After
    public void close() {
        mHome.pause().stop().destroy();
        Preview.idle(500);
        ReflectionHelpers.setStaticField(Updates.class, "sInstance", null);
    }

    @Test
    public void offersTheNewVersionOnTheHomeScreen() throws Exception {
        openHome();
        Preview.shoot(mActivity, "update-0-home");

        assertEquals("Cirrus 9.0 est disponible", text(R.id.cirrus_update_title));
        assertTrue(text(R.id.cirrus_update_details), text(R.id.cirrus_update_details).endsWith("5 janv. 2027"));
        assertEquals("Mettre à jour", focusedText());
        shoot("update-1-offer");

        press(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("Plus tard", focusedText());
        shoot("update-2-later");
        press(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("Ignorer cette version", focusedText());
    }

    @Test
    public void laterMeansTomorrowAndLeavesADot() throws Exception {
        openHome();
        press(KeyEvent.KEYCODE_BACK);
        assertNull(window());
        assertEquals("9.0", mUpdates.getWaitingVersion());

        comeBack();
        assertNull(window());
        mNow += DAY_MS;
        comeBack();
        assertNotNull(window());
    }

    @Test
    public void anIgnoredVersionIsForgotten() {
        openHome();
        press(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER);
        assertNull(window());
        assertNull(mUpdates.getWaitingVersion());
        mNow += 30 * DAY_MS;
        comeBack();
        assertNull(window());
    }

    @Test
    public void asksGitHubOnceADay() {
        mGitHub.release(installedVersion(), mApk);
        openHome();
        comeBack();
        assertNull(window());
        assertEquals(1, mGitHub.asked.size());
        mNow += DAY_MS;
        comeBack();
        assertEquals(2, mGitHub.asked.size());
    }

    @Test
    public void asksNothingWhenTurnedOff() {
        mUpdates.setAutomatic(false);
        openHome();
        assertTrue(mGitHub.asked.isEmpty());
        assertNull(window());
    }

    @Test
    public void waitsForTheHomeScreen() {
        CountDownLatch answer = new CountDownLatch(1);
        mUpdates.mBackground = task -> mNetwork.execute(() -> {
            await(answer);
            task.run();
        });
        openHome();
        mHome.pause(); // a video starts
        answer.countDown();
        waitFor(() -> mUpdates.getWaitingVersion() != null);
        assertNull(window());
        mHome.resume();
        Preview.idle(500);
        assertNotNull(window());
    }

    @Test
    public void aPressMeantForTheHomeScreenDoesNothing() {
        openHome(100);
        assertNotNull(window());
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertFalse(mGitHub.asked.contains(FakeGitHub.APK));
    }

    @Test
    public void downloadsThenOpensTheInstaller() throws Exception {
        CountDownLatch half = new CountDownLatch(1);
        mUpdates.mClient = new UpdateClient(mGitHub) {
            @Override
            void download(UpdateInfo info, File target, Progress progress) throws java.io.IOException {
                super.download(info, target, done -> {
                    boolean goOn = progress.onProgress(done);
                    if (done > info.size / 3) {
                        await(half);
                    }
                    return goOn;
                });
            }
        };
        sign(mUpdates.getFile(), 9_000);
        openHome();
        mUpdates.mBackground = mNetwork;
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        waitFor(() -> mUpdates.getDone() > 0);
        assertEquals("Annuler", focusedText());
        shoot("update-4-download");

        half.countDown();
        waitFor(() -> mUpdates.getState() == Updates.State.READY);
        Intent intent = Shadows.shadowOf(mContext).getNextStartedActivity();
        assertNotNull(intent);
        assertEquals("application/vnd.android.package-archive", intent.getType());
        assertEquals("content", intent.getData().getScheme());
        assertTrue((intent.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0);
        assertEquals("Installer", focusedText());
        shoot("update-5-ready");

        // Back from the installer, or the next day: nothing is downloaded again
        int asked = mGitHub.asked.size();
        press(KeyEvent.KEYCODE_BACK);
        mUpdates.check(true);
        waitFor(() -> window() != null);
        Preview.idle(500);
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        waitFor(() -> mUpdates.getState() == Updates.State.READY);
        assertNotNull(Shadows.shadowOf(mContext).getNextStartedActivity());
        assertEquals(asked + 1, mGitHub.asked.size());
    }

    @Test
    public void neverOpensTheInstallerOverAnotherApp() {
        sign(mUpdates.getFile(), 9_000);
        openHome();
        CountDownLatch gone = new CountDownLatch(1);
        mUpdates.mBackground = task -> mNetwork.execute(() -> {
            await(gone);
            task.run();
        });
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        mHome.pause();
        gone.countDown();
        waitFor(() -> mUpdates.getState() == Updates.State.READY);
        assertNull(Shadows.shadowOf(mContext).getNextStartedActivity());

        mHome.resume();
        assertEquals("Installer", focusedText());
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertNotNull(Shadows.shadowOf(mContext).getNextStartedActivity());
    }

    @Test
    public void refusesAnUnknownKey() throws Exception {
        openHome(); // the file is not even an APK
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(1_000);
        assertNull(Shadows.shadowOf(mContext).getNextStartedActivity());
        assertEquals("Mise à jour refusée : ce n’est pas le fichier attendu.", text(R.id.cirrus_update_status));
        assertFalse(mUpdates.getFile().exists());
        assertEquals("Fermer", focusedText());
        shoot("update-6-refused");
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertNull(window());
    }

    @Test
    public void triesAgainAfterALostConnection() throws Exception {
        mGitHub.cut(FakeGitHub.STORAGE, 1_000);
        sign(mUpdates.getFile(), 9_000);
        openHome();
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(500);
        assertEquals("Réessayer", focusedText());
        shoot("update-7-failed");

        mGitHub.release("9.0", mApk);
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(500);
        assertNotNull(Shadows.shadowOf(mContext).getNextStartedActivity());
    }

    @Test
    public void cancelStopsTheDownload() {
        CountDownLatch cancelled = new CountDownLatch(1);
        CountDownLatch over = new CountDownLatch(1);
        sign(mUpdates.getFile(), 9_000);
        openHome();
        mUpdates.mBackground = task -> mNetwork.execute(() -> {
            await(cancelled);
            task.run();
            over.countDown();
        });
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals("Annuler", focusedText());
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertNull(window());
        cancelled.countDown();
        await(over);
        Preview.idle(500);
        assertNull(Shadows.shadowOf(mContext).getNextStartedActivity());
        assertFalse(mUpdates.getFile().exists());
    }

    @Test
    public void answersWhenAsked() {
        mUpdates.setAutomatic(false);
        openHome();

        mGitHub.release(installedVersion(), mApk);
        AppUpdatePresenter.instance(mActivity).start(true); // the entry of the menu of a video
        Preview.idle(500);
        assertEquals("Cirrus est à jour", ShadowToast.getTextOfLatestToast());

        mGitHub.page(FakeGitHub.CHECK, 503, new byte[0]);
        mUpdates.check(true);
        Preview.idle(500);
        assertEquals("Vérification impossible. Réessayez plus tard.", ShadowToast.getTextOfLatestToast());

        mGitHub.release("9.0", mApk);
        mUpdates.check(true);
        Preview.idle(500);
        assertNotNull(window());
    }

    @Test
    public void checksFromTheSettings() throws Exception {
        openHome();
        press(KeyEvent.KEYCODE_BACK); // later
        mUpdates.setAutomatic(false);

        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        for (int i = 0; i < 6; i++) {
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
        }
        mHome.windowFocusChanged(true);
        Preview.shoot(mActivity, "update-3-dot");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
        for (int i = 0; i < 14; i++) {
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
        }
        mFragment = (CirrusBrowseFragment) mActivity.getSupportFragmentManager().getFragments().get(0);
        mFragment.showProgressBar(false);
        Preview.idle(500);
        assertEquals("Cirrus 9.0 est disponible.", ((TextView) mActivity.findViewById(R.id.cirrus_settings_text)).getText().toString());
        Preview.shoot(mActivity, "update-10-settings");

        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
        mHome.pause();
        ActivityController<AppDialogActivity> about = Robolectric.buildActivity(AppDialogActivity.class).setup();
        Preview.idle(1_000);
        Preview.shoot(about.get().getWindow(), "update-11-about", "update-10-settings");
        Preview.press(about.get(), KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(1_000);
        UpdateWindow window = (UpdateWindow) about.get().getSupportFragmentManager().findFragmentByTag(UpdateWindow.TAG);
        assertNotNull(window);
        Preview.shoot(window.getDialog().getWindow(), "update-12-about-found", "update-11-about");
        Preview.press(window.getDialog().getWindow(), KeyEvent.KEYCODE_BACK);

        assertFalse(mUpdates.isAutomatic());
        Preview.press(about.get(), KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_CENTER);
        assertTrue(mUpdates.isAutomatic());
        about.pause().stop().destroy();
        mHome.resume();
    }

    @Test
    public void longNotesScroll() throws Exception {
        StringBuilder lines = new StringBuilder();
        for (int i = 1; i <= 14; i++) {
            lines.append(i > 1 ? "," : "").append("\"Nouveauté numéro ").append(i)
                    .append(", avec une phrase un peu longue qui passe à la ligne pour voir la mise en page\"");
        }
        String check = FakeGitHub.check("9.0", mApk).replace("\"Nouveau lecteur\",\"Correctifs\"", lines)
                .replace("\"date\"", "\"major\":true,\"date\"");
        mGitHub.page(FakeGitHub.CHECK, check.getBytes("UTF-8"));
        openHome();
        shoot("update-8-long");
        assertEquals("Mettre à jour", focusedText());
        press(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN);
        shoot("update-9-long-scrolled");
        assertTrue(window().getDialog().findViewById(R.id.cirrus_update_notes).getScrollY() > 0);
    }

    private void openHome() {
        openHome(1_500);
    }

    private void openHome(long waitMs) {
        mHome = Robolectric.buildActivity(CirrusBrowseActivity.class).setup();
        mActivity = mHome.get();
        Preview.idle(waitMs);
    }

    private void comeBack() {
        mHome.pause().resume();
        Preview.idle(1_500);
    }

    private UpdateWindow window() {
        return (UpdateWindow) mActivity.getSupportFragmentManager().findFragmentByTag(UpdateWindow.TAG);
    }

    private void press(int... keys) {
        for (int key : keys) {
            Preview.press(window().getDialog().getWindow(), key);
        }
    }

    private void shoot(String name) throws Exception {
        if (!new File(System.getProperty("cirrus.previews"), "update-0-home.png").exists()) {
            Preview.shoot(mActivity, "update-0-home");
        }
        Preview.shoot(window().getDialog().getWindow(), name, "update-0-home");
    }

    private String text(int id) {
        return ((TextView) window().getDialog().findViewById(id)).getText().toString();
    }

    private String focusedText() {
        return ((TextView) window().getDialog().getWindow().getDecorView().findFocus()).getText().toString();
    }

    private String installedVersion() {
        try {
            return mContext.getPackageManager().getPackageInfo(mContext.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            throw new AssertionError(e);
        }
    }

    /** What Android reads from the downloaded file. */
    @SuppressWarnings("deprecation")
    private void sign(File file, int versionCode) {
        try {
            PackageManager manager = mContext.getPackageManager();
            PackageInfo installed = manager.getPackageInfo(mContext.getPackageName(), PackageManager.GET_SIGNATURES);
            if (installed.signatures == null || installed.signatures.length == 0) {
                Shadows.shadowOf(manager).getInternalMutablePackageInfo(mContext.getPackageName()).signatures =
                        new android.content.pm.Signature[]{new android.content.pm.Signature("aa01")};
                installed = manager.getPackageInfo(mContext.getPackageName(), PackageManager.GET_SIGNATURES);
            }
            PackageInfo update = new PackageInfo();
            update.packageName = mContext.getPackageName();
            update.versionCode = versionCode;
            update.signatures = installed.signatures;
            Shadows.shadowOf(manager).setPackageArchiveInfo(file.getPath(), update);
        } catch (PackageManager.NameNotFoundException e) {
            throw new AssertionError(e);
        }
    }

    /** For what happens on another thread. */
    private static void waitFor(BooleanSupplier condition) {
        for (int i = 0; i < 100 && !condition.getAsBoolean(); i++) {
            Preview.idle(60);
        }
        assertTrue(condition.getAsBoolean());
        Preview.idle(500);
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
