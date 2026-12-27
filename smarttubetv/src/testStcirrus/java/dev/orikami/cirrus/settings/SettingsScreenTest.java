package dev.orikami.cirrus.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;
import android.widget.TextView;

import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.prefs.SponsorBlockData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;
import org.robolectric.Shadows;

import java.util.ArrayList;
import java.util.List;

import dev.orikami.cirrus.BrowsePreview;
import dev.orikami.cirrus.Preview;

/** The settings, with the remote. */
public class SettingsScreenTest extends BrowsePreview {
    private static final String[] CATEGORIES =
            {"Compte", "Apparence", "Lecture", "Contenu", "Application", "À propos", "Réglages avancés"};

    @Test
    public void categories() throws Exception {
        openSettings();
        for (int i = 0; i < CATEGORIES.length; i++) {
            assertEquals(CATEGORIES[i], focusedName());
            assertEquals(CATEGORIES[i], getTitle());
            Preview.shoot(mActivity, "settings-" + i);
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
            Preview.idle(300); // the page follows once the selection rests
        }
    }

    @Test
    public void aChoiceIsMadeInPlace() throws Exception {
        openSettings();
        goTo("Lecture");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue(focusedName(), focusedName().startsWith("Qualité vidéo"));
        goTo("Vidéo suivante, ");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals("Vidéo suivante", getTitle());
        goTo("Non, rester sur la vidéo");
        Preview.shoot(mActivity, "settings-choice");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);

        assertEquals("Lecture", getTitle());
        assertEquals("Vidéo suivante, Non, rester sur la vidéo", focusedName());
        assertNothingOpened();
    }

    @Test
    public void backAndLeft() {
        openSettings();
        goTo("Lecture");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
        goTo("Vitesse");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals("Vitesse", getTitle());
        assertEquals("the current choice", "Normale", focusedName());

        Preview.press(mActivity, KeyEvent.KEYCODE_BACK);
        assertEquals("Vitesse, Normale", focusedName());
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Vitesse, Normale", focusedName());
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Lecture", focusedName());
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_BACK);
        assertEquals("Lecture", focusedName());
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Paramètres", focusedName());
    }

    @Test
    public void aSwitch() throws Exception {
        openSettings();
        goTo("Contenu");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        goTo("Passer les sponsors");
        SponsorBlockData data = SponsorBlockData.instance(mActivity);
        boolean isOn = data.isSponsorBlockEnabled();
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals(!isOn, data.isSponsorBlockEnabled());
        assertEquals("Passer les sponsors", focusedName());
        Preview.shoot(mActivity, "settings-switch");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals(isOn, data.isSponsorBlockEnabled());
    }

    /** The color changes at once, and the page stays to try another. */
    @Test
    public void theme() throws Exception {
        openSettings();
        goTo("Apparence");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals("Couleurs du thème", getTitle());
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_CENTER);
        MainUIData data = MainUIData.instance(mActivity);
        assertEquals(data.getColorSchemes().get(1), data.getColorScheme());
        assertEquals("Couleurs du thème", getTitle());
        Preview.shoot(mActivity, "settings-theme");
        data.setColorScheme(data.getColorSchemes().get(0));
    }

    /** The lists of SmartTube, and what they open, stay on this page too. */
    @Test
    public void advanced() throws Exception {
        openSettings();
        goTo("Réglages avancés");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        for (int i = 0; i < 11; i++) {
            String name = focusedName();
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
            assertNothingOpened();
            Preview.shoot(mActivity, "settings-advanced-" + i);
            if (!"Réglages avancés".equals(getTitle())) {
                Preview.press(mActivity, KeyEvent.KEYCODE_BACK);
            }
            assertEquals(name, focusedName());
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
            if (name.equals(focusedName())) {
                break;
            }
        }
    }

    @Test
    public void quality() throws Exception {
        openSettings();
        goTo("Lecture");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals("Qualité vidéo", getTitle());
        goTo("1080p");
        Preview.shoot(mActivity, "settings-quality");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals("Qualité vidéo, 1080p", focusedName());
        assertFalse(PlayerData.instance(mActivity).isLegacyCodecsForced());
    }

    /** Back from a long list to a shorter page: the grid must not look for the lines that are gone. */
    @Test
    public void backFromALongerList() {
        openSettings();
        SettingsPane pane = new SettingsPane(mActivity.findViewById(R.id.cirrus_settings_pane));
        pane.setRoot(() -> page("Short", 6));
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        goTo("Short 4");

        pane.open(page("Long", 30));
        Preview.idle(300);
        assertEquals("Long 0", focusedName());
        assertTrue(pane.back());
        Preview.idle(300);
        assertEquals("Short 4", focusedName());
        assertEquals("Short", getTitle());
    }

    private static SettingsPage page(String title, int count) {
        List<Setting> settings = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            settings.add(Setting.link(title + " " + i, () -> { }));
        }
        return new SettingsPage(title).card(settings);
    }

    private void openSettings() {
        start();
        openFromMenu("Paramètres");
        mFragment.showProgressBar(false);
        Preview.idle(300);
    }

    private void assertNothingOpened() {
        assertNull("a window opened", Shadows.shadowOf(mActivity).getNextStartedActivity());
    }

    private String getTitle() {
        VerticalGridView pane = mActivity.findViewById(R.id.cirrus_settings_pane);
        for (int i = 0; i < pane.getChildCount(); i++) {
            if (pane.getChildAt(i) instanceof TextView) {
                return ((TextView) pane.getChildAt(i)).getText().toString();
            }
        }
        throw new AssertionError("The title is off the screen");
    }
}
