package dev.orikami.cirrus;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Lays the accent of the chosen color scheme over the theme of every activity. Upstream only does it for some of them
 * and leaves the dialogs of a few schemes on the manifest theme.
 */
public final class CirrusTheme implements Application.ActivityLifecycleCallbacks {
    /** Same order as the color schemes of MainUIData. */
    private static final int[] ACCENTS = {
            R.style.Cirrus_Accent_Cirrus,
            R.style.Cirrus_Accent_Breeze,
            R.style.Cirrus_Accent_Sunset,
            R.style.Cirrus_Accent_Dusk,
            R.style.Cirrus_Accent_Ocean,
            R.style.Cirrus_Accent_Meadow,
            R.style.Cirrus_Accent_Blossom,
            R.style.Cirrus_Accent_Amber
    };

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
        // Runs inside Activity#onCreate: after the theme of the activity, before its views
        apply(activity);
    }

    public static void apply(Activity activity) {
        MainUIData data = MainUIData.instance(activity);
        int index = data.getColorSchemes().indexOf(data.getColorScheme());
        activity.getTheme().applyStyle(ACCENTS[index >= 0 && index < ACCENTS.length ? index : 0], true);
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
    }
}
