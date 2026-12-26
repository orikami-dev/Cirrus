package dev.orikami.cirrus.update;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.util.Arrays;
import java.util.Collections;

/** What is accepted from check.json, the file that announces a version. */
@RunWith(RobolectricTestRunner.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(application = Application.class)
public class UpdateInfoTest {
    private static final String TV = "armeabi-v7a";
    private static final String APK = "https://github.com/orikami-dev/cirrus/releases/download/v1.4.0/Cirrus-armeabi-v7a.apk";
    private static final String SHA = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    private JSONObject mApk;
    private JSONObject mJson;

    @Before
    public void validFile() throws Exception {
        mApk = new JSONObject().put("url", APK).put("sha256", SHA).put("size", 36_000_000);
        mJson = new JSONObject().put("version", "1.4.0").put("date", "2027-01-05")
                .put("apks", new JSONObject().put(TV, mApk))
                .put("notes", new JSONObject().put("fr", new JSONArray().put("Un")).put("en", new JSONArray().put("One")));
    }

    @Test
    public void readsTheApkOfThisTv() {
        UpdateInfo info = parse();
        assertEquals("1.4.0", info.version);
        assertEquals(APK, info.url);
        assertEquals(SHA, info.sha256);
        assertEquals(36_000_000, info.size);
        assertFalse(info.isMajor);
        assertEquals("2027-01-05", info.date);
    }

    @Test
    public void nothingForAnotherProcessor() {
        assertNull(UpdateInfo.parse(mJson.toString(), "x86"));
    }

    @Test
    public void refusesALinkOutsideOfGitHub() throws Exception {
        for (String url : new String[]{
                "http://github.com/orikami-dev/cirrus/a.apk", "https://github.com.example.org/a.apk", "https://example.org/a.apk",
                "https://github.com@example.org/a.apk", "https://github.com:8443/a.apk", "file:///sdcard/a.apk", "", "github.com/a.apk"}) {
            mApk.put("url", url);
            assertNull(url, parse());
        }
    }

    @Test
    public void refusesAnApkWithoutItsFingerprint() throws Exception {
        for (Object sha : new Object[]{JSONObject.NULL, "", "1234", SHA + "0", SHA.replace('0', 'g')}) {
            mApk.put("sha256", sha);
            assertNull(String.valueOf(sha), parse());
        }
    }

    @Test
    public void refusesAnImpossibleSize() throws Exception {
        for (Object size : new Object[]{JSONObject.NULL, 0, -5, 300_000_000L, "many"}) {
            mApk.put("size", size);
            assertNull(String.valueOf(size), parse());
        }
    }

    @Test
    public void refusesAVersionThatIsNotANumber() throws Exception {
        for (Object version : new Object[]{JSONObject.NULL, "", "beta", "1.4-rc1", "1..4", "1.4.0.0.1", "99999999999"}) {
            mJson.put("version", version);
            assertNull(String.valueOf(version), parse());
        }
    }

    @Test
    public void refusesAFileThatIsNotTheRightOne() {
        assertNull(UpdateInfo.parse(null, TV));
        assertNull(UpdateInfo.parse("", TV));
        assertNull(UpdateInfo.parse("<html>404</html>", TV));
        assertNull(UpdateInfo.parse("[]", TV));
        assertNull(UpdateInfo.parse("{}", TV));
    }

    @Test
    public void anUnreadableDateIsLeftOut() throws Exception {
        for (Object date : new Object[]{"soon", "2027-13-01", "2027-02-32", 5}) {
            mJson.put("date", date);
            assertNull(parse().date);
        }
    }

    @Test
    public void notesInTheLanguageOfTheAppOrInEnglish() {
        assertEquals(Collections.singletonList("Un"), parse().getNotes("fr"));
        assertEquals(Collections.singletonList("One"), parse().getNotes("en"));
        assertEquals(Collections.singletonList("One"), parse().getNotes("de"));
    }

    @Test
    public void aVersionWithoutNotesIsAccepted() {
        mJson.remove("notes");
        assertTrue(parse().getNotes("fr").isEmpty());
    }

    @Test
    public void notesAreShortPlainText() throws Exception {
        char[] tooLong = new char[500];
        Arrays.fill(tooLong, 'a');
        JSONArray notes = new JSONArray().put("- **Bold** and [a link](https://example.org)\n<b>tag</b>\u202E").put("  ").put(5)
                .put(new String(tooLong));
        for (int i = 0; i < 30; i++) {
            notes.put("Line " + i);
        }
        mJson.put("notes", new JSONObject().put("en", notes));

        UpdateInfo info = parse();
        assertEquals("Bold and a link tag", info.getNotes("en").get(0));
        assertEquals(220, info.getNotes("en").get(1).length());
        assertTrue(info.getNotes("en").get(1).endsWith("…"));
        assertEquals(16, info.getNotes("en").size());
    }

    @Test
    public void comparesTheNumbersOfTheVersions() {
        assertTrue(isNewer("1.4", "1.3"));
        assertTrue(isNewer("1.10", "1.9"));
        assertTrue(isNewer("2.0", "1.9.9"));
        assertTrue(isNewer("1.3.1", "1.3"));
        assertFalse(isNewer("1.3.0", "1.3"));
        assertFalse(isNewer("1.3", "1.3"));
        assertFalse(isNewer("1.2.9", "1.3"));
    }

    @Test
    public void survivesBeingSaved() throws Exception {
        mJson.put("major", true);
        UpdateInfo info = parse();
        UpdateInfo again = UpdateInfo.parse(info.json, TV);
        assertNotNull(again);
        assertTrue(again.isMajor);
        assertEquals(info.sha256, again.sha256);
    }

    private boolean isNewer(String version, String installed) {
        try {
            mJson.put("version", version);
        } catch (org.json.JSONException e) {
            throw new AssertionError(e);
        }
        return parse().isNewerThan(installed);
    }

    private UpdateInfo parse() {
        return UpdateInfo.parse(mJson.toString(), TV);
    }
}
