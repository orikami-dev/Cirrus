package dev.orikami.cirrus;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.format.DateFormat;

import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AppUpdatePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.AddDeviceView;
import com.liskovsoft.smartyoutubetv2.common.app.views.AppDialogView;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.SearchView;
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.app.views.WebBrowserView;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;
import com.liskovsoft.smartyoutubetv2.tv.ui.main.MainApplication;

import dev.orikami.cirrus.home.CirrusBrowseActivity;
import dev.orikami.cirrus.link.AtollLink;
import dev.orikami.cirrus.update.Updates;

/** SmartTube with the home screen, the themes and the defaults of Cirrus. */
public class CirrusApplication extends MainApplication {
    /** Width of the rail, of the margins and of one gap between two cards, on a screen of 960dp. */
    private static final float SIDE_SPACE = 134f / 960;
    private static final String PREFS = "cirrus";
    private static final String PREF_DEFAULTS = "defaults";
    private static final int DEFAULTS = 2;

    @Override
    public void onCreate() {
        super.onCreate();

        GridFragmentHelper.sSideSpace = SIDE_SPACE;
        CirrusTheme theme = new CirrusTheme(this);
        MotherActivity.setThemeOverlay(theme);
        registerActivityLifecycleCallbacks(theme);
        registerActivityLifecycleCallbacks(new AtollLink(this));
        Updates updates = Updates.instance(this);
        registerActivityLifecycleCallbacks(updates);
        AppUpdatePresenter.setUpdater(() -> updates.check(true));
        setupViews();
        applyDefaults();
    }

    /** Same screens as upstream, under our home screen. */
    private void setupViews() {
        ViewManager viewManager = ViewManager.instance(this);

        viewManager.setRoot(CirrusBrowseActivity.class);
        viewManager.register(BrowseView.class, CirrusBrowseActivity.class);

        for (Class<?> view : new Class<?>[]{
                PlaybackView.class, AppDialogView.class, SearchView.class, SignInView.class, AddDeviceView.class,
                ChannelView.class, ChannelUploadsView.class, WebBrowserView.class}) {
            viewManager.register(view, viewManager.getActivity(view), CirrusBrowseActivity.class);
        }
    }

    /** Each step only once: the user can change all of this in the settings. */
    private void applyDefaults() {
        SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int done = prefs.getInt(PREF_DEFAULTS, 0);

        if (done < 1) {
            MainUIData uiData = MainUIData.instance(this);
            uiData.setColorScheme(uiData.getColorSchemes().get(0));
            // The cards draw their own round corners
            uiData.setUiTweakDisabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS);
            // One line each, the end of a long title scrolls on the focused card
            uiData.setCardMultilineTitleEnabled(false);
            uiData.setCardMultilineSubtitleEnabled(false);
            // Fewer buttons in the player
            PlayerTweaksData.instance(this).setPlayerButtonDisabled(PlayerTweaksData.PLAYER_BUTTON_PIP
                    | PlayerTweaksData.PLAYER_BUTTON_SCREEN_DIMMING | PlayerTweaksData.PLAYER_BUTTON_VIDEO_STATS);
            GlobalPreferences.instance(this); // the next line needs it
            GeneralData.instance(this).set24HourLocaleEnabled(DateFormat.is24HourFormat(this));
        }

        if (done < 2) {
            // As in Breeze: only the position and the length under the bar
            PlayerData.instance(this).setRemainingTimeEnabled(false);
        }

        if (done < DEFAULTS) {
            prefs.edit().putInt(PREF_DEFAULTS, DEFAULTS).apply();
        }
    }
}
