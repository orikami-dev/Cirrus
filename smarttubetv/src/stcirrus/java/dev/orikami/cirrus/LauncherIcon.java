package dev.orikami.cirrus;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

/** The icon and the card of the app on the home screen of the TV: one entry of the manifest per color scheme, only one is on. */
final class LauncherIcon {
    private static final String PREFIX = "dev.orikami.cirrus.icon.";
    /** Same order as the color schemes of MainUIData. The first one is on in the manifest. */
    private static final String[] ENTRIES = {"cirrus", "breeze", "sunset", "dusk", "ocean", "meadow", "blossom", "amber"};

    private LauncherIcon() {
    }

    /** Not while the app is on the screen: Android closes what was opened from an entry that is turned off. */
    static void set(Context context, int index) {
        turn(context, index, true); // first, so that the app always has an entry
        for (int i = 0; i < ENTRIES.length; i++) {
            if (i != index) {
                turn(context, i, false);
            }
        }
    }

    private static void turn(Context context, int index, boolean on) {
        PackageManager manager = context.getPackageManager();
        ComponentName entry = new ComponentName(context, PREFIX + ENTRIES[index]);
        int state = manager.getComponentEnabledSetting(entry);
        boolean isOn = state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                ? index == 0 : state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;

        if (isOn != on) {
            manager.setComponentEnabledSetting(entry, on ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    : PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        }
    }
}
