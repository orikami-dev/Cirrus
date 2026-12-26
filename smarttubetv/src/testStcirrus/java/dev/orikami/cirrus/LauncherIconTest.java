package dev.orikami.cirrus;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.util.TypedValue;

import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The home screen of the TV shows the icon and the card of the chosen theme. */
@Config(sdk = 30)
public class LauncherIconTest extends BrowsePreview {
    /** Same order as the color schemes. */
    private static final String[] THEMES = {"cirrus", "breeze", "sunset", "dusk", "ocean", "meadow", "blossom", "amber"};

    @Test
    public void firstInstall() {
        checkEntry("cirrus");
    }

    @Test
    public void followsTheTheme() {
        for (int i = THEMES.length - 1; i >= 0; i--) {
            choose(i);
            start();
            leave();
            Preview.idle(1500);
            checkEntry(THEMES[i]);

            TypedValue icon = new TypedValue();
            assertTrue(mActivity.getTheme().resolveAttribute(R.attr.cirrusIcon, icon, true));
            assertEquals("icon in the app", entries(Intent.CATEGORY_LAUNCHER).get(0).activityInfo.icon, icon.resourceId);
        }
    }

    /** Android can close the screens opened from an entry that is turned off. */
    @Test
    public void waitsForTheAppToLeave() {
        start();
        choose(2);
        Preview.idle(5000);
        checkEntry("cirrus");

        leave();
        Preview.idle(500);
        launch(mActivity.getClass()); // back at once
        Preview.idle(5000);
        checkEntry("cirrus");
    }

    /** The entries of the themes replace only the launcher part of the screen that opens the links. */
    @Test
    public void sameLinksAsUpstream() throws Exception {
        String links = links("src/main/AndroidManifest.xml");
        assertTrue(links, links.contains("vnd.youtube"));
        assertEquals(links, links("src/stcirrus/AndroidManifest.xml"));
    }

    private static String links(String manifest) throws Exception {
        String text = new String(Files.readAllBytes(Paths.get(manifest)), StandardCharsets.UTF_8);
        Matcher activity = Pattern.compile("<activity\\s[^>]*ui\\.main\\.SplashActivity\".*?</activity>", Pattern.DOTALL).matcher(text);
        assertTrue(manifest, activity.find());
        StringBuilder result = new StringBuilder();
        Matcher filter = Pattern.compile("<intent-filter>.*?</intent-filter>", Pattern.DOTALL).matcher(activity.group());
        while (filter.find()) {
            if (!filter.group().contains("LAUNCHER")) {
                result.append(filter.group().replaceAll("\\s+", " ")).append('\n');
            }
        }
        return result.toString();
    }

    private static void choose(int index) {
        MainUIData data = MainUIData.instance(RuntimeEnvironment.getApplication());
        data.setColorScheme(data.getColorSchemes().get(index));
    }

    private static List<ResolveInfo> entries(String category) {
        PackageManager manager = RuntimeEnvironment.getApplication().getPackageManager();
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(category).setPackage(RuntimeEnvironment.getApplication().getPackageName());
        return manager.queryIntentActivities(intent, 0);
    }

    private static void checkEntry(String theme) {
        for (String category : new String[]{Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_LEANBACK_LAUNCHER}) {
            List<ResolveInfo> entries = entries(category);
            assertEquals(theme + ", " + category + ": " + entries, 1, entries.size());
            ActivityInfo entry = entries.get(0).activityInfo;
            assertEquals("dev.orikami.cirrus.icon." + theme, entry.name);
            assertEquals("com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity", entry.targetActivity);
            assertEquals("cirrus_icon_" + theme, RuntimeEnvironment.getApplication().getResources().getResourceEntryName(entry.icon));
            assertEquals("cirrus_banner_" + theme, RuntimeEnvironment.getApplication().getResources().getResourceEntryName(entry.banner));
        }
    }
}
