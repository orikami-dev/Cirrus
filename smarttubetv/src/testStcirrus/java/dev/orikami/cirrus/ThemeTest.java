package dev.orikami.cirrus;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.app.Activity;
import android.content.Context;
import android.content.res.TypedArray;
import android.view.KeyEvent;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.MainUISettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogActivity;

import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowToast;

import dev.orikami.cirrus.ui.Ui;

/** The accent of the chosen theme reaches the screens, those opened later and those already there. */
@FixMethodOrder(MethodSorters.NAME_ASCENDING) // the presenters of upstream are static: newScreens leaves them closed
public class ThemeTest extends BrowsePreview {
    private static final int[] ACCENTS = {
            R.color.cirrus_accent_cirrus, R.color.cirrus_accent_breeze, R.color.cirrus_accent_sunset,
            R.color.cirrus_accent_dusk, R.color.cirrus_accent_ocean, R.color.cirrus_accent_meadow,
            R.color.cirrus_accent_blossom, R.color.cirrus_accent_amber};

    @Test
    public void newScreens() {
        for (int i = 0; i < ACCENTS.length; i++) {
            choose(i);
            start();
            check("home", mActivity, i);
            MainUISettingsPresenter.instance(mActivity).show();
            AppDialogActivity dialog = Robolectric.buildActivity(AppDialogActivity.class).setup().get();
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
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        for (int i = 0; i < 6; i++) {
            Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
        }
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN);
        mFragment.showProgressBar(false);
        Preview.idle(500);
        Preview.shoot(mActivity, "theme-0-settings");

        MainUISettingsPresenter.instance(mActivity).show();
        AppDialogActivity dialog = Robolectric.buildActivity(AppDialogActivity.class).setup().get();
        Preview.idle(1000);
        Preview.press(dialog, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.press(dialog, KeyEvent.KEYCODE_DPAD_CENTER);
        Preview.idle(1000);
        Preview.shoot(dialog, "theme-1-list", "theme-0-settings");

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
        dialog.finish();
        Preview.idle(500);
        assertNull("restart asked", ShadowToast.getLatestToast());
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_LEFT);
        Preview.shoot(mActivity, "theme-4-rail");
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
