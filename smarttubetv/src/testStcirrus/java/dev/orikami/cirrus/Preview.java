package dev.orikami.cirrus;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.PixelCopy;
import android.view.View;
import android.view.ViewGroup;

import com.liskovsoft.sharedutils.rx.RxHelper;

import org.robolectric.shadows.ShadowChoreographer;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowWindowManagerGlobal;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import io.reactivex.plugins.RxJavaPlugins;
import io.reactivex.schedulers.TestScheduler;

/** Helpers of the tests that show the real screens: no network, the clock is ours, captures of 1920x1080. */
final class Preview {
    private Preview() {
    }

    /** Remote control, frozen clock, and no network: the background work never starts. */
    static void prepare() {
        // Frames follow the clock of the test. Otherwise an endless animation, such as the progress bar, never lets go.
        ShadowChoreographer.setPaused(true);
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));

        ReflectionHelpers.callStaticMethod(ShadowWindowManagerGlobal.class, "setInTouchMode",
                ReflectionHelpers.ClassParameter.from(boolean.class, false)); // a remote, not a finger

        TestScheduler never = new TestScheduler();
        ReflectionHelpers.setStaticField(RxHelper.class, "sCachedScheduler", never);
        RxJavaPlugins.setIoSchedulerHandler(scheduler -> never);
        RxJavaPlugins.setNewThreadSchedulerHandler(scheduler -> never);
    }

    /** Lets the animations end and the pictures load. */
    static void idle(long ms) {
        for (int i = 0; i < 6; i++) {
            ShadowLooper.idleMainLooper(ms / 6, TimeUnit.MILLISECONDS);
            try {
                Thread.sleep(30); // the pictures are read on other threads
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        ShadowLooper.idleMainLooper();
    }

    /** A key of the remote. The focus moves as in ViewRootImpl, which is not there in the tests. */
    static void press(Activity activity, int... keyCodes) {
        for (int keyCode : keyCodes) {
            long now = android.os.SystemClock.uptimeMillis();
            if (!activity.dispatchKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))) {
                moveFocus(activity, keyCode);
            }
            activity.dispatchKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0));
            idle(400);
        }
    }

    private static void moveFocus(Activity activity, int keyCode) {
        int direction = keyCode == KeyEvent.KEYCODE_DPAD_LEFT ? View.FOCUS_LEFT
                : keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ? View.FOCUS_RIGHT
                : keyCode == KeyEvent.KEYCODE_DPAD_UP ? View.FOCUS_UP
                : keyCode == KeyEvent.KEYCODE_DPAD_DOWN ? View.FOCUS_DOWN : 0;
        ViewGroup root = (ViewGroup) activity.getWindow().getDecorView();
        View focused = root.findFocus();

        if (direction == 0 || focused == null) {
            return;
        }

        View next = focused.focusSearch(direction);
        if (next != null && next != focused) {
            Rect rect = new Rect();
            focused.getFocusedRect(rect);
            root.offsetDescendantRectToMyCoords(focused, rect);
            root.offsetRectIntoDescendantCoords(next, rect);
            next.requestFocus(direction, rect);
        }
    }

    static void shoot(Activity activity, String name) throws Exception {
        shoot(activity, name, null);
    }

    /** @param behind capture of the screen that a translucent window lets see */
    static void shoot(Activity activity, String name, String behind) throws Exception {
        File dir = new File(System.getProperty("cirrus.previews"));
        dir.mkdirs();
        Bitmap window = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888);
        PixelCopy.request(activity.getWindow(), window, result -> { }, new Handler(Looper.getMainLooper()));
        ShadowLooper.idleMainLooper();
        Bitmap screen = window;

        if (behind != null) {
            screen = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(screen);
            canvas.drawBitmap(BitmapFactory.decodeFile(new File(dir, behind + ".png").getPath()), 0, 0, null);
            canvas.drawBitmap(window, 0, 0, null);
        }

        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            screen.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
