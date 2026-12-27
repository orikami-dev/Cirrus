package com.liskovsoft.smartyoutubetv2.common.misc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.res.XmlResourceParser;

import com.liskovsoft.sharedutils.helpers.FileHelpers;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;
import org.robolectric.util.ReflectionHelpers;
import org.xmlpull.v1.XmlPullParser;

import java.io.File;
import java.util.Set;
import java.util.TreeSet;

/** A backup lies in the shared storage of the TV, where other apps can read it: it holds the settings, never a way into the account. */
@RunWith(RobolectricTestRunner.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = 30)
public class BackupAccountsTest {
    private static final String KEPT_HEADER = "{\"header\":\"Bearer SECRET-access\",\"account\":\"1f2e\",\"createdMs\":1,\"expiresMs\":2}";
    @Rule
    public final TemporaryFolder mFolder = new TemporaryFolder();
    private Context mContext;
    private GlobalPreferences mPrefs;

    @Before
    public void setUp() {
        mContext = RuntimeEnvironment.getApplication();
        GlobalPreferences.sInstance = null; // the one of the test before remembers what it wrote
        mPrefs = GlobalPreferences.instance(mContext);
        mPrefs.setMediaServiceAccountData("name,SECRET-youtube");
        mPrefs.setOAuth2AccountData("SECRET-drive");
        mPrefs.setMediaServiceData(Helpers.mergeData(null, "device", 7, KEPT_HEADER, "last"));
        FileHelpers.stringToFile("theme", file("app_prefs/main_ui_data"));
        // Where SmartTube kept them before: a backup of that time brings them back here
        putPreference("media_service_account_data", "SECRET-old-youtube");
        putPreference("oauth2_account_data", "SECRET-old-drive");
        putPreference("preferred_language_data", "fr");
    }

    @Test
    public void backupHoldsNoAccount() throws Exception {
        File backup = backup();

        for (File file : FileHelpers.listFileTree(backup)) {
            String content = file.isFile() ? FileHelpers.getFileContents(file) : "";
            assertFalse(file + ": " + content, content.contains("SECRET"));
        }
    }

    @Test
    public void backupHoldsTheSettings() throws Exception {
        File backup = backup();

        assertEquals("theme", FileHelpers.getFileContents(new File(backup, "files/app_prefs/main_ui_data")));
        String[] data = Helpers.splitData(FileHelpers.getFileContents(new File(backup, "files/global_prefs/media_service_data")));
        assertEquals("the items keep their places", 5, data.length);
        assertEquals("device", Helpers.parseStr(data, 1));
        assertEquals(7, Helpers.parseInt(data, 2));
        assertNull(Helpers.parseStr(data, 3));
        assertEquals("last", Helpers.parseStr(data, 4));
        String prefs = FileHelpers.getFileContents(new File(backup, "shared_prefs/" + GlobalPreferences.class.getName() + ".xml"));
        assertTrue(prefs, prefs.contains("<string name=\"preferred_language_data\">fr</string>"));
        assertTrue(prefs, prefs.trim().endsWith("</map>"));
    }

    /** Google Drive: the files of the app are erased before those of the backup, which has no account, take their place. */
    @Test
    public void restoringKeepsTheAccountOfTheTv() {
        BackupAccounts.deleteAllButAccounts(mContext.getFilesDir());

        assertFalse(file("app_prefs/main_ui_data").exists());
        assertFalse(file("global_prefs/media_service_data").exists());
        assertEquals("name,SECRET-youtube", FileHelpers.getFileContents(file("global_prefs/media_service_account_data")));
        assertEquals("SECRET-drive", FileHelpers.getFileContents(file("global_prefs/oauth2_account_data")));
    }

    /** Android's own backup (Google account, adb) follows the rules of the manifest. */
    @Test
    public void androidBackupHoldsNoAccount() throws Exception {
        ApplicationInfo app = mContext.getApplicationInfo();
        int rules = ReflectionHelpers.getField(app, "fullBackupContent");
        assertNotEquals("rules up to Android 11", 0, rules);

        Set<String> expected = new TreeSet<>();
        expected.add("file:global_prefs/media_service_account_data");
        expected.add("file:global_prefs/oauth2_account_data");
        expected.add("file:global_prefs/media_service_data");
        expected.add("sharedpref:" + GlobalPreferences.class.getName() + ".xml");
        assertEquals(expected, readExcluded(rules, "full-backup-content"));

        int newRules = mContext.getResources().getIdentifier("cirrus_data_extraction_rules", "xml",
                mContext.getResources().getResourcePackageName(rules));
        assertEquals(expected, readExcluded(newRules, "cloud-backup"));
        assertEquals(expected, readExcluded(newRules, "device-transfer"));
    }

    private Set<String> readExcluded(int xml, String parent) throws Exception {
        Set<String> result = new TreeSet<>();
        XmlResourceParser parser = mContext.getResources().getXml(xml);
        boolean isInside = false;
        for (int event = parser.getEventType(); event != XmlPullParser.END_DOCUMENT; event = parser.next()) {
            if (parent.equals(parser.getName())) {
                isInside = event == XmlPullParser.START_TAG;
            } else if (isInside && event == XmlPullParser.START_TAG && "exclude".equals(parser.getName())) {
                result.add(parser.getAttributeValue(null, "domain") + ":" + parser.getAttributeValue(null, "path"));
            }
        }
        return result;
    }

    private File backup() throws Exception {
        File backup = mFolder.newFolder();
        new BackupAndRestoreManager(mContext).backupToDir(backup);
        return backup;
    }

    private File file(String path) {
        return new File(mContext.getFilesDir(), path);
    }

    private void putPreference(String key, String value) {
        mContext.getSharedPreferences(GlobalPreferences.class.getName(), Context.MODE_PRIVATE).edit().putString(key, value).commit();
    }
}
