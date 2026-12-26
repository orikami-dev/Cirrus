package dev.orikami.cirrus;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataChangeBase.OnDataChange;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import dev.orikami.cirrus.ui.Ui;

/**
 * Lays the accent of the chosen color scheme over the theme of every activity: upstream only gives a theme to some of
 * them. A new choice is shown at once, on the screens that are already there too: upstream asks to restart the app.
 */
public final class CirrusTheme implements MotherActivity.ThemeOverlay, Application.ActivityLifecycleCallbacks, OnDataChange {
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
    private static final int[] COLORS = {
            R.color.cirrus_accent_cirrus,
            R.color.cirrus_accent_breeze,
            R.color.cirrus_accent_sunset,
            R.color.cirrus_accent_dusk,
            R.color.cirrus_accent_ocean,
            R.color.cirrus_accent_meadow,
            R.color.cirrus_accent_blossom,
            R.color.cirrus_accent_amber
    };
    private final Set<Activity> mActivities = Collections.newSetFromMap(new WeakHashMap<>());
    private final MainUIData mData;
    private int mStyle;

    CirrusTheme(Context context) {
        mData = MainUIData.instance(context);
        mData.setOnChange(this);
    }

    /** Accent of a color scheme, by its place in MainUIData. */
    public static int getAccent(Context context, int index) {
        return ContextCompat.getColor(context, COLORS[index >= 0 && index < COLORS.length ? index : 0]);
    }

    /** After the theme of the activity, before its views. */
    @Override
    public void applyOverlay(@NonNull Activity activity) {
        mStyle = getStyle();
        lay(activity.getTheme());
        Ui.readAccent(activity);
        mActivities.add(activity);
    }

    /** Called for every setting of the interface, not only for the color scheme. */
    @Override
    public void onDataChange() {
        if (mStyle == 0 || mStyle == getStyle()) {
            return;
        }

        mStyle = getStyle();
        for (Activity activity : mActivities) {
            lay(activity.getTheme());
            Ui.readAccent(activity);
        }
        for (Activity activity : mActivities) {
            refresh(activity.getWindow().getDecorView(), activity.getTheme());
        }
    }

    /**
     * Android 14 at least: a style laid for the second time also moves in the keys of the drawables already cached,
     * which then come back in the color of another theme. The copy gives this theme a key that nothing else shares.
     */
    private void lay(Resources.Theme theme) {
        Resources.Theme copy = theme.getResources().newTheme();
        copy.setTo(theme);
        theme.setTo(copy);
        theme.applyStyle(mStyle, true);
    }

    private int getStyle() {
        int index = mData.getColorSchemes().indexOf(mData.getColorScheme());
        return ACCENTS[index >= 0 && index < ACCENTS.length ? index : 0];
    }

    /** @param done theme that already has the new accent. The lists of the dialogs have their own. */
    private void refresh(View view, Resources.Theme done) {
        Resources.Theme theme = view.getContext().getTheme();
        if (theme != done) {
            lay(theme);
        }

        if (view instanceof Ui.Accented) {
            ((Ui.Accented) view).onAccentChanged();
        } else if (view instanceof RadioButton) {
            ((RadioButton) view).setButtonDrawable(R.drawable.cirrus_radio); // reads the accent when it is loaded
        }
        view.invalidate();

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                refresh(group.getChildAt(i), theme);
            }
        }
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
        mActivities.remove(activity);
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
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
}
