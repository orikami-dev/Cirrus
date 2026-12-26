package dev.orikami.cirrus;

import android.app.Activity;
import android.view.KeyEvent;

import com.liskovsoft.smartyoutubetv2.tv.ui.adddevice.AddDeviceActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.signin.SignInActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.signin.SignInFragment;

import org.junit.Test;
import org.robolectric.Robolectric;

/** The full screen dialogs. */
public class SignInPreviewTest extends BrowsePreview {
    @Test
    public void signIn() throws Exception {
        SignInActivity activity = Robolectric.buildActivity(SignInActivity.class).setup().get();
        Preview.idle(500);
        SignInFragment fragment = null;
        for (Object item : activity.getSupportFragmentManager().getFragments()) {
            if (item instanceof SignInFragment) {
                fragment = (SignInFragment) item;
            }
        }
        fragment.showCode("ABCD-EFGH", "https://yt.be/activate");
        Preview.idle(500);
        Preview.shoot(activity, "signin-0");
        Preview.press(activity, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.shoot(activity, "signin-1-down");
    }

    @Test
    public void addDevice() throws Exception {
        Activity activity = Robolectric.buildActivity(AddDeviceActivity.class).setup().get();
        Preview.idle(500);
        Preview.shoot(activity, "adddevice-0");
    }
}
