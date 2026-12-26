package dev.orikami.cirrus.update;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.pm.PackageInfo;
import android.content.pm.Signature;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.io.File;

/** Only a newer Cirrus, signed with the same key, goes to the installer. */
@RunWith(RobolectricTestRunner.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(application = Application.class)
public class ApkCheckTest {
    private static final Signature OURS = new Signature("aa01");
    private static final Signature THEIRS = new Signature("bb02");
    private final Application mContext = RuntimeEnvironment.getApplication();
    private final File mFile = new File("/tmp/update.apk");

    @Before
    @SuppressWarnings("deprecation")
    public void installed() {
        PackageInfo info = new PackageInfo();
        info.packageName = mContext.getPackageName();
        info.versionCode = 1030;
        info.signatures = new Signature[]{OURS};
        Shadows.shadowOf(mContext.getPackageManager()).installPackage(info);
    }

    @Test
    public void acceptsANewerCirrus() {
        assertTrue(check(mContext.getPackageName(), 1040, OURS));
    }

    @Test
    public void refusesAnOlderOrEqualOne() {
        assertFalse(check(mContext.getPackageName(), 1030, OURS));
        assertFalse(check(mContext.getPackageName(), 1020, OURS));
    }

    @Test
    public void refusesAnotherApp() {
        assertFalse(check("org.example", 1040, OURS));
    }

    @Test
    public void refusesAnotherKey() {
        assertFalse(check(mContext.getPackageName(), 1040, THEIRS));
        assertFalse(check(mContext.getPackageName(), 1040, OURS, THEIRS));
        assertFalse(check(mContext.getPackageName(), 1040));
    }

    @Test
    public void refusesAFileThatIsNotAnApk() {
        assertFalse(ApkCheck.isUpdate(mContext, mFile));
    }

    @SuppressWarnings("deprecation")
    private boolean check(String packageName, int versionCode, Signature... signatures) {
        PackageInfo info = new PackageInfo();
        info.packageName = packageName;
        info.versionCode = versionCode;
        info.signatures = signatures;
        Shadows.shadowOf(mContext.getPackageManager()).setPackageArchiveInfo(mFile.getPath(), info);
        return ApkCheck.isUpdate(mContext, mFile);
    }
}
