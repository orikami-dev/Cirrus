package dev.orikami.cirrus;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.app.BackgroundManager;

import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataChangeBase.OnDataChange;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import dev.orikami.cirrus.ui.Ui;

/**
 * Lays the accent and the greys of the chosen color scheme over the theme of every activity: upstream only gives a theme to some of
 * them. A new choice is shown at once, on the screens that are already there too: upstream asks to restart the app.
 * The icon on the home screen of the TV follows when the app leaves the screen.
 */
public final class CirrusTheme implements MotherActivity.ThemeOverlay, Application.ActivityLifecycleCallbacks, OnDataChange {
    /** Same order as the color schemes of MainUIData. */
    private static final int[] PALETTES = {
            R.style.Cirrus_Palette_Cirrus,
            R.style.Cirrus_Palette_Breeze,
            R.style.Cirrus_Palette_Sunset,
            R.style.Cirrus_Palette_Dusk,
            R.style.Cirrus_Palette_Ocean,
            R.style.Cirrus_Palette_Meadow,
            R.style.Cirrus_Palette_Blossom,
            R.style.Cirrus_Palette_Amber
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
    /** The user may come back at once. */
    private static final long ICON_DELAY_MS = 1_000;
    private final Set<Activity> mActivities = Collections.newSetFromMap(new WeakHashMap<>());
    private final MainUIData mData;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mSetIcon;
    private int mStarted;
    private int mStyle;

    CirrusTheme(Context context) {
        mSetIcon = () -> LauncherIcon.set(context, getIndex());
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
        Ui.readTheme(activity);
        mActivities.add(activity);
    }

    /** Called for every setting of the interface, not only for the color scheme. */
    @Override
    public void onDataChange() {
        if (mStyle == 0 || mStyle == getStyle()) {
            return;
        }

        mStyle = getStyle();
        int[] from = getGreys();
        for (Activity activity : mActivities) {
            lay(activity.getTheme());
            Ui.readTheme(activity);
        }
        for (Activity activity : mActivities) {
            refresh(getPageBackground(activity), from, getGreys());
            refresh(activity.getWindow().getDecorView(), activity.getTheme(), from, getGreys());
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
        return PALETTES[getIndex()];
    }

    private int getIndex() {
        int index = mData.getColorSchemes().indexOf(mData.getColorScheme());
        return index >= 0 && index < PALETTES.length ? index : 0;
    }

    /** Those that the views keep: the page behind them, and their texts. */
    private static int[] getGreys() {
        return new int[]{Ui.bg(), Ui.label(), Ui.labelSoft(), Ui.secondary()};
    }

    private static int replace(int color, int[] from, int[] to) {
        for (int i = 0; i < from.length; i++) {
            if (color == from[i]) {
                return to[i];
            }
        }
        return color;
    }

    /** Drawn by Leanback, behind the views. */
    @Nullable
    private static Drawable getPageBackground(Activity activity) {
        BackgroundManager manager = activity instanceof LeanbackActivity
                ? ((LeanbackActivity) activity).getBackgroundManager().getBackgroundManager() : null;
        return manager != null ? manager.getDrawable() : null;
    }

    private static void refresh(@Nullable Drawable background, int[] from, int[] to) {
        if (background instanceof ColorDrawable) {
            ColorDrawable plain = (ColorDrawable) background.mutate();
            plain.setColor(replace(plain.getColor(), from, to));
        }
    }

    /** @param done theme that already has the new colors. The lists of the dialogs have their own. */
    private void refresh(View view, Resources.Theme done, int[] from, int[] to) {
        Resources.Theme theme = view.getContext().getTheme();
        if (theme != done) {
            lay(theme);
        }

        refresh(view.getBackground(), from, to);
        if (view instanceof TextView && !((TextView) view).getTextColors().isStateful()) {
            TextView text = (TextView) view;
            text.setTextColor(replace(text.getCurrentTextColor(), from, to));
        }
        if (view instanceof Ui.Themed) {
            ((Ui.Themed) view).onThemeChanged();
        } else if (view instanceof RadioButton) {
            ((RadioButton) view).setButtonDrawable(R.drawable.cirrus_radio); // reads the accent when it is loaded
        }
        view.invalidate();

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                refresh(group.getChildAt(i), theme, from, to);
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
        mStarted++;
        mHandler.removeCallbacks(mSetIcon);
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
        mStarted--;
        if (mStarted == 0) {
            mHandler.postDelayed(mSetIcon, ICON_DELAY_MS);
        }
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
    }
}
