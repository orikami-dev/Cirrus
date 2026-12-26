package dev.orikami.cirrus;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.KeyEvent;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.MainUISettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogActivity;

import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowToast;

import dev.orikami.cirrus.ui.Ui;

/** The accent and the greys of the chosen theme reach the screens, those opened later and those already there. */
@FixMethodOrder(MethodSorters.NAME_ASCENDING) // the presenters of upstream are static: newScreens leaves them closed
@Config(sdk = {30, 34}) // the TV has Android 11, which reads the colors of the drawables in another way
public class ThemeTest extends BrowsePreview {
    private static final int[] ACCENTS = {
            R.color.cirrus_accent_cirrus, R.color.cirrus_accent_breeze, R.color.cirrus_accent_sunset,
            R.color.cirrus_accent_dusk, R.color.cirrus_accent_ocean, R.color.cirrus_accent_meadow,
            R.color.cirrus_accent_blossom, R.color.cirrus_accent_amber};
    /** Night greys of the shared design charter, in the same order: page, card, button, strong button, text, second text. */
    private static final int[][] GREYS = {
            {0xFF08090D, 0xFF14161D, 0xFF1F222B, 0xFF2A2E39, 0xFFF5F6FA, 0xFF9A9DAB},
            {0xFF08090D, 0xFF14161D, 0xFF1F222B, 0xFF2A2E39, 0xFFF5F6FA, 0xFF9A9DAB},
            {0xFF181314, 0xFF231C1E, 0xFF302729, 0xFF403639, 0xFFF4EEEF, 0xFFAF9EA2},
            {0xFF101012, 0xFF19191C, 0xFF242428, 0xFF333338, 0xFFF4F1EA, 0xFFA9A6A0},
            {0xFF141519, 0xFF1D1F25, 0xFF292B33, 0xFF383A43, 0xFFEFF1F5, 0xFFA2A5B3},
            {0xFF141615, 0xFF1E2120, 0xFF2A2D2C, 0xFF393C3B, 0xFFF0F2F0, 0xFFA4A9A6},
            {0xFF181417, 0xFF231E22, 0xFF2F2A2F, 0xFF3F393F, 0xFFF4F0F3, 0xFFAEA4AD},
            {0xFF181613, 0xFF22201D, 0xFF2F2C28, 0xFF3F3C38, 0xFFF4F2EE, 0xFFADA8A1}};

    @Test
    public void newScreens() {
        for (int i = 0; i < ACCENTS.length; i++) {
            choose(i);
            start();
            check("home", mActivity, i);
            checkPage(mActivity, i);
            MainUISettingsPresenter.instance(mActivity).show();
            AppDialogActivity dialog = launch(AppDialogActivity.class);
            Preview.idle(500);
            check("dialog", dialog, i);
            dialog.finish();
            mActivity.finishReally();
            Preview.idle(500);
        }
    }

    /** Picked in the list of the dialog, with the home screen behind it. */
    @Test
    public void alreadyOpenScreens() throws Exception {
        start();
        mFragment.showProgressBar(false);
        Preview.idle(500);
        Preview.shoot(mActivity, "theme-0-home");

        MainUISettingsPresenter.instance(mActivity).show();
        AppDialogActivity dialog = launch(AppDialogActivity.class);
        Preview.idle(1000);
        Preview.press(dialog, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.press(dialog, KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(1000);
        Preview.shoot(dialog, "theme-1-list", "theme-0-home");

        Preview.press(dialog, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(1000);
        Preview.shoot(mActivity, "theme-2-behind");
        Preview.shoot(dialog, "theme-3-picked", "theme-2-behind");
        check("home", mActivity, 1);
        check("dialog", dialog, 1);

        Preview.press(dialog, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(500);
        check("home", mActivity, 5);
        checkPage(mActivity, 5);
        Preview.shoot(dialog, "theme-5-green-dialog", "theme-2-behind");
        dialog.finish();
        Preview.idle(500);
        assertNull("restart asked", ShadowToast.getLatestToast());
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        Preview.shoot(mActivity, "theme-4-rail");
    }

    /** A page with videos, on the greys of a theme with a light accent, then of one with a warm accent. */
    @Test
    public void tintedPages() throws Exception {
        for (int theme : new int[]{5, 2}) {
            choose(theme);
            start();
            open(MediaGroup.TYPE_SUBSCRIPTIONS);
            show(MediaGroup.TYPE_SUBSCRIPTIONS, "Abonnements", -1, Samples.videos(0, 12));
            Preview.idle(1200);
            checkPage(mActivity, theme);
            assertTrue(focusedCard(), focusedCard().contains("Traverser les Alpes"));
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_UP); // the strip, with the text on the accent
            Preview.shoot(mActivity, "theme-page-" + theme);
            mActivity.finishReally();
            Preview.idle(500);
        }
    }

    /** The menu hides the page with the color of the page, and nothing else. */
    @Test
    public void openMenu() throws Exception {
        choose(2);
        start();
        mFragment.showProgressBar(false);
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Accueil", focusedName());

        Bitmap screen = Preview.capture(mActivity.getWindow());
        for (int x = 520; x < 1920; x += 100) {
            assertClose("menu open, at " + x, GREYS[2][0], screen.getPixel(x, 1000));
        }
        for (int x = 0; x < 60; x += 10) {
            assertClose("menu open, at " + x, GREYS[2][0], screen.getPixel(x, 1000));
        }
    }

    private static void assertClose(String message, int expected, int actual) {
        boolean isClose = Math.abs(Color.red(expected) - Color.red(actual)) < 4 && Math.abs(Color.green(expected) - Color.green(actual)) < 4
                && Math.abs(Color.blue(expected) - Color.blue(actual)) < 4;
        assertTrue(message + ": " + hex(actual) + " instead of " + hex(expected), isClose);
    }

    private static void choose(int index) {
        MainUIData data = MainUIData.instance(RuntimeEnvironment.getApplication());
        data.setColorScheme(data.getColorSchemes().get(index));
    }

    private static void check(String screen, Activity activity, int index) {
        String expected = hex(activity.getColor(ACCENTS[index]));
        String name = screen + ", theme " + index;
        assertEquals(name + ", views", expected, hex(Ui.accent()));
        assertEquals(name + ", cirrusAccent", expected, hex(attr(activity, R.attr.cirrusAccent)));
        assertEquals(name + ", colorAccent", expected, hex(attr(activity, android.R.attr.colorAccent)));

        int[] views = {Ui.bg(), Ui.card(), Ui.fill(), Ui.fillHigh(), Ui.label(), Ui.secondary()};
        int[] attrs = {R.attr.cirrusBg, R.attr.cirrusCard, R.attr.cirrusFill, R.attr.cirrusFillHigh, R.attr.cirrusLabel, R.attr.cirrusSecondary};
        for (int i = 0; i < views.length; i++) {
            assertEquals(name + ", grey " + i + " of the views", hex(GREYS[index][i]), hex(views[i]));
            assertEquals(name + ", grey " + i + " of the theme", hex(GREYS[index][i]), hex(attr(activity, attrs[i])));
        }

        double contrast = ColorUtils.calculateContrast(Ui.WHITE, Ui.accent());
        assertEquals(name + ", text on the accent", contrast >= 3 ? "#FFFFFFFF" : "#FF000000", hex(Ui.onAccent()));
    }

    /** What is seen of the page itself: its background and its title. */
    private static void checkPage(Activity activity, int index) {
        Drawable background = ((LeanbackActivity) activity).getBackgroundManager().getBackgroundManager().getDrawable();
        assertEquals("background, theme " + index, hex(GREYS[index][0]), hex(((ColorDrawable) background).getColor()));
        TextView title = activity.findViewById(R.id.cirrus_title);
        assertEquals("title, theme " + index, hex(GREYS[index][4]), hex(title.getCurrentTextColor()));
    }

    private static int attr(Context context, int attr) {
        TypedArray array = context.obtainStyledAttributes(new int[]{attr});
        int color = array.getColor(0, 0);
        array.recycle();
        return color;
    }

    private static String hex(int color) {
        return String.format("#%08X", color);
    }
}
