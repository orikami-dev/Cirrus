package dev.orikami.cirrus.settings;

import android.content.Context;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.service.SidebarService;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AccountSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.BackupSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.GeneralSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.LanguageSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.PlayerSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.RemoteControlSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.SearchSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.SponsorBlockSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem.VideoPreset;
import com.liskovsoft.smartyoutubetv2.common.misc.AppDataSourceManager;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.common.prefs.AccountsData;
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs;
import com.liskovsoft.smartyoutubetv2.common.prefs.DeArrowData;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData.ColorScheme;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.prefs.SponsorBlockData;
import com.liskovsoft.smartyoutubetv2.common.utils.AppDialogUtil;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;
import com.liskovsoft.youtubeapi.service.internal.MediaServiceData;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.orikami.cirrus.CirrusTheme;

/**
 * The first page of each category: the settings that people look for, under a short name. They change the same data as
 * those of SmartTube, whose lists stay whole on the page « Advanced ».
 */
final class SettingsPages {
    private static final int SHORTS = MediaServiceData.CONTENT_SHORTS_ALL;
    private static final int WATCHED = MediaServiceData.CONTENT_WATCHED_HOME | MediaServiceData.CONTENT_WATCHED_SUBSCRIPTIONS
            | MediaServiceData.CONTENT_WATCHED_WATCH_LATER;
    private static final int LIVE = MediaServiceData.CONTENT_STREAMS_SUBSCRIPTIONS | MediaServiceData.CONTENT_UPCOMING_HOME
            | MediaServiceData.CONTENT_UPCOMING_SUBSCRIPTIONS | MediaServiceData.CONTENT_UPCOMING_CHANNEL;

    private interface IntSetter {
        void set(int value);
    }

    private final Context mContext;
    private final SettingsNavigator mNavigator;
    private final OptionSettings mOptions;
    private final GeneralData mGeneral;
    private final MainUIData mUi;
    private final PlayerData mPlayer;

    SettingsPages(Context context, SettingsNavigator navigator) {
        mContext = context;
        mNavigator = navigator;
        mOptions = new OptionSettings(context, navigator);
        mGeneral = GeneralData.instance(context);
        mUi = MainUIData.instance(context);
        mPlayer = PlayerData.instance(context);
    }

    @NonNull
    SettingsPage create(SettingsCategory category, List<SettingsItem> upstream) {
        switch (category) {
            case ACCOUNT:
                return createAccount();
            case LOOK:
                return createLook();
            case PLAYBACK:
                return createPlayback();
            case CONTENT:
                return createContent();
            case APP:
                return createApp();
            case ABOUT:
                return AboutPage.create(mContext, mNavigator);
            default:
                return createAdvanced(upstream);
        }
    }

    // ------------------------------------------------------------------ account

    private SettingsPage createAccount() {
        Account account = YouTubeServiceManager.instance().getSignInService().getSelectedAccount();
        boolean isSigned = YouTubeServiceManager.instance().getSignInService().isSigned();
        AccountsData data = AccountsData.instance(mContext);
        AppPrefs prefs = AppPrefs.instance(mContext);
        SettingsPage page = page(R.string.cirrus_set_account);

        if (!isSigned) {
            page.card(link(R.string.cirrus_sign_in, () -> YTSignInPresenter.instance(mContext).start()));
        } else {
            page.card(
                    link(R.string.cirrus_set_account_used, () -> AccountSelectionPresenter.instance(mContext).show(true))
                            .value(() -> account != null ? account.getName() : null),
                    link(R.string.dialog_add_account, () -> YTSignInPresenter.instance(mContext).start()));
        }

        return page
                .card(
                        toggle(R.string.cirrus_set_account_ask, data::isSelectAccountOnBootEnabled, data::selectAccountOnBoot),
                        toggle(R.string.cirrus_set_account_separate, prefs::isMultiProfilesEnabled, isOn -> {
                            prefs.enableMultiProfiles(isOn);
                            BrowsePresenter.instance(mContext).updateSections();
                        }))
                .card(isSigned ? link(R.string.cirrus_set_account_manage, () -> AccountSettingsPresenter.instance(mContext).show()) : null);
    }

    // ------------------------------------------------------------------ look

    private SettingsPage createLook() {
        return page(R.string.cirrus_set_look)
                .card(
                        link(R.string.cirrus_set_theme, this::openTheme).value(() -> string(mUi.getColorScheme().nameResId)),
                        number(R.string.cirrus_set_size, Math.round(mUi.getUIScale() * 100), new int[]{85, 100, 115, 130},
                                percent -> percent + " %", percent -> {
                                    mUi.setUIScale(percent / 100f);
                                    askRestart();
                                }),
                        link(R.string.cirrus_set_language, () -> openLanguage(R.string.cirrus_set_language, R.string.dialog_select_language))
                                .value(() -> capitalize(Locale.getDefault().getDisplayLanguage())))
                .card(
                        choice(R.string.cirrus_set_previews, mUi.getCardPreviewType(), new int[][]{
                                {R.string.cirrus_set_no, MainUIData.CARD_PREVIEW_DISABLED},
                                {R.string.cirrus_set_previews_muted, MainUIData.CARD_PREVIEW_MUTED},
                                {R.string.cirrus_set_previews_sound, MainUIData.CARD_PREVIEW_FULL}}, mUi::setCardPreviewType),
                        toggle(R.string.cirrus_set_long_titles, mUi::isCardMultilineTitleEnabled, mUi::setCardMultilineTitleEnabled),
                        toggle(R.string.cirrus_set_player_clock, mPlayer::isGlobalClockEnabled, mPlayer::setGlobalClockEnabled));
    }

    /** Stays open: the new color is shown at once, and one likes to try several. */
    private void openTheme() {
        List<Setting> settings = new ArrayList<>();
        List<ColorScheme> schemes = mUi.getColorSchemes();
        for (int i = 0; i < schemes.size(); i++) {
            ColorScheme scheme = schemes.get(i);
            settings.add(Setting.choice(string(scheme.nameResId), () -> scheme.equals(mUi.getColorScheme()), () -> mUi.setColorScheme(scheme))
                    .dot(CirrusTheme.getAccent(mContext, i)));
        }
        mNavigator.open(page(R.string.cirrus_set_theme).card(settings));
    }

    private void openLanguage(int titleRes, int upstreamRes) {
        openUpstreamList(titleRes, upstreamRes, () -> LanguageSettingsPresenter.instance(mContext).show());
    }

    // ------------------------------------------------------------------ playback

    private SettingsPage createPlayback() {
        return page(R.string.cirrus_set_playback)
                .card(
                        link(R.string.cirrus_set_quality, () -> mNavigator.open(createQuality())).value(this::getQuality),
                        choice(R.string.cirrus_set_next, mPlayer.getPlaybackMode(), new int[][]{
                                {R.string.cirrus_set_next_auto, PlayerConstants.PLAYBACK_MODE_ALL},
                                {R.string.cirrus_set_next_list, PlayerConstants.PLAYBACK_MODE_LIST},
                                {R.string.cirrus_set_next_pause, PlayerConstants.PLAYBACK_MODE_PAUSE},
                                {R.string.cirrus_set_next_close, PlayerConstants.PLAYBACK_MODE_CLOSE},
                                {R.string.cirrus_set_next_repeat, PlayerConstants.PLAYBACK_MODE_ONE},
                                {R.string.cirrus_set_next_shuffle, PlayerConstants.PLAYBACK_MODE_SHUFFLE},
                                {R.string.cirrus_set_next_reverse, PlayerConstants.PLAYBACK_MODE_REVERSE_LIST}}, mPlayer::setPlaybackMode),
                        link(R.string.cirrus_set_speed, () -> mNavigator.open(createSpeed())).value(() -> getSpeed(mPlayer.getSpeed())))
                .card(
                        link(R.string.cirrus_set_audio, () -> openRadio(R.string.cirrus_set_audio, AppDialogUtil.createAudioLanguageCategory(mContext)))
                                .value(this::getAudioLanguage),
                        link(R.string.cirrus_set_subtitles, () -> mNavigator.open(createSubtitles())))
                .card(
                        toggle(R.string.cirrus_set_afr, mPlayer::isAfrEnabled, mPlayer::setAfrEnabled)
                                .summary(string(R.string.cirrus_set_afr_text)),
                        mOptions.radio(string(R.string.cirrus_set_background),
                                AppDialogUtil.createBackgroundPlaybackCategory(mContext, mPlayer, mGeneral)))
                .card(
                        link(R.string.cirrus_set_buttons, () -> openUpstreamList(R.string.cirrus_set_buttons, R.string.player_buttons,
                                () -> PlayerSettingsPresenter.instance(mContext).show())),
                        number(R.string.cirrus_set_hide, mPlayer.getUiHideTimeoutSec(), new int[]{2, 3, 5, 8, 10, 15, PlayerData.AUTO_HIDE_NEVER},
                                seconds -> seconds == PlayerData.AUTO_HIDE_NEVER ? string(R.string.option_never) : getSeconds(seconds),
                                mPlayer::setUiHideTimeoutSec),
                        number(R.string.cirrus_set_seek, mPlayer.getSeekIncrementMs() / 1_000, new int[]{5, 10, 15, 30, 60},
                                this::getSeconds, seconds -> mPlayer.setSeekIncrementMs(seconds * 1_000)),
                        choice(R.string.cirrus_set_ok, mPlayer.getOKButtonBehavior(), new int[][]{
                                {R.string.cirrus_set_ok_ui, PlayerData.OK_ONLY_UI},
                                {R.string.cirrus_set_ok_both, PlayerData.OK_UI_AND_PAUSE},
                                {R.string.cirrus_set_ok_pause, PlayerData.OK_ONLY_PAUSE},
                                {R.string.cirrus_set_ok_speed, PlayerData.OK_TOGGLE_SPEED}}, mPlayer::setOKButtonBehavior));
    }

    private static VideoPreset[] getPresets() {
        return AppDataSourceManager.instance().getVideoPresets();
    }

    private CharSequence getQuality() {
        VideoPreset[] presets = getPresets();
        VideoPreset preset = Quality.getPreset(presets, mPlayer.getFormat(FormatItem.TYPE_VIDEO));

        return preset == null ? string(R.string.cirrus_set_automatic)
                : Quality.getLabel(preset.getHeight()) + (Quality.isHdr(preset.name) ? " HDR" : "");
    }

    private SettingsPage createQuality() {
        VideoPreset[] presets = getPresets();
        SettingsPage page = page(R.string.cirrus_set_quality);
        List<Setting> settings = new ArrayList<>();

        settings.add(Setting.choice(string(R.string.cirrus_set_automatic), () -> getPreset(presets) == null, () -> {
            setFormat(mPlayer.getDefaultVideoFormat());
            mNavigator.close(page);
        }));

        for (int height : Quality.getHeights(presets, Utils::isPresetSupported)) {
            settings.add(Setting.choice(Quality.getLabel(height),
                    () -> getPreset(presets) != null && getPreset(presets).getHeight() == height, () -> {
                        VideoPreset current = getPreset(presets);
                        FormatItem hdr = current != null && Quality.isHdr(current.name)
                                ? Quality.find(presets, Utils::isPresetSupported, height, true) : null;
                        setFormat(hdr != null ? hdr : Quality.find(presets, Utils::isPresetSupported, height, false));
                        mNavigator.close(page);
                    }));
        }

        return page
                .card(settings)
                .card(
                        toggle(R.string.cirrus_set_hdr, () -> getPreset(presets) != null && Quality.isHdr(getPreset(presets).name), isOn -> {
                            VideoPreset current = getPreset(presets);
                            FormatItem format = current == null ? null
                                    : Quality.find(presets, Utils::isPresetSupported, current.getHeight(), isOn);
                            if (format != null) {
                                setFormat(format);
                            } else {
                                MessageHelpers.showMessage(mContext, string(R.string.cirrus_set_hdr_none));
                            }
                        }).summary(string(R.string.cirrus_set_hdr_text)),
                        link(R.string.cirrus_set_formats, () -> openRadio(R.string.cirrus_set_formats, AppDialogUtil.createVideoPresetsCategory(mContext))));
    }

    @Nullable
    private VideoPreset getPreset(VideoPreset[] presets) {
        return Quality.getPreset(presets, mPlayer.getFormat(FormatItem.TYPE_VIDEO));
    }

    private void setFormat(FormatItem format) {
        mPlayer.setLegacyCodecsForced(false);
        mPlayer.setFormat(format);
    }

    private SettingsPage createSpeed() {
        SettingsPage page = page(R.string.cirrus_set_speed);
        List<Setting> settings = new ArrayList<>();
        for (float speed : new float[]{0.5f, 0.75f, 1, 1.25f, 1.5f, 1.75f, 2}) {
            settings.add(Setting.choice(getSpeed(speed), () -> Helpers.floatEquals(speed, mPlayer.getSpeed()), () -> {
                mPlayer.setSpeed(speed);
                mNavigator.close(page);
            }));
        }

        return page
                .card(settings)
                .card(mOptions.radio(string(R.string.cirrus_set_speed_keep), AppDialogUtil.createRememberSpeedCategory(mContext)));
    }

    private String getSpeed(float speed) {
        return Helpers.floatEquals(speed, 1) ? string(R.string.cirrus_set_speed_normal) : "x " + Helpers.formatFloat(speed);
    }

    private SettingsPage createSubtitles() {
        return page(R.string.cirrus_set_subtitles).card(
                mOptions.radio(string(R.string.cirrus_set_subtitles_style), AppDialogUtil.createSubtitleStylesCategory(mContext)),
                mOptions.radio(string(R.string.cirrus_set_subtitles_size), AppDialogUtil.createSubtitleSizeCategory(mContext)),
                mOptions.radio(string(R.string.cirrus_set_subtitles_position), AppDialogUtil.createSubtitlePositionCategory(mContext)));
    }

    private CharSequence getAudioLanguage() {
        String language = mPlayer.getAudioLanguage();
        return TextUtils.isEmpty(language) ? string(R.string.cirrus_set_audio_original) : capitalize(new Locale(language).getDisplayLanguage());
    }

    // ------------------------------------------------------------------ content

    private SettingsPage createContent() {
        MediaServiceData hidden = MediaServiceData.instance();
        SponsorBlockData sponsors = SponsorBlockData.instance(mContext);
        DeArrowData deArrow = DeArrowData.instance(mContext);

        return page(R.string.cirrus_set_content)
                .card(
                        toggle(R.string.cirrus_set_shorts, () -> !hidden.isContentHidden(SHORTS), isOn -> {
                            hidden.setContentHidden(SHORTS, !isOn);
                            BrowsePresenter.instance(mContext).enableSection(MediaGroup.TYPE_SHORTS, isOn);
                        }),
                        toggle(R.string.cirrus_set_watched, () -> !hidden.isContentHidden(WATCHED), isOn -> {
                            hidden.setContentHidden(WATCHED, !isOn);
                            mGeneral.setHideWatchedFromNotificationsEnabled(!isOn);
                        }),
                        toggle(R.string.cirrus_set_live, () -> !hidden.isContentHidden(LIVE), isOn -> hidden.setContentHidden(LIVE, !isOn)))
                .card(
                        toggle(R.string.cirrus_set_sponsors, sponsors::isSponsorBlockEnabled, sponsors::setSponsorBlockEnabled),
                        link(R.string.cirrus_set_sponsors_more, () -> SponsorBlockSettingsPresenter.instance(mContext).show()),
                        toggle(R.string.cirrus_set_dearrow, () -> deArrow.isReplaceTitlesEnabled() && deArrow.isReplaceThumbnailsEnabled(), isOn -> {
                            deArrow.setReplaceTitlesEnabled(isOn);
                            deArrow.setReplaceThumbnailsEnabled(isOn);
                            if (isOn) {
                                mUi.setUnlocalizedTitlesEnabled(false); // same as upstream: one or the other
                            }
                        }).summary(string(R.string.cirrus_set_dearrow_text)))
                .card(
                        link(R.string.cirrus_set_sections, () -> openGeneral(R.string.cirrus_set_sections, R.string.side_panel_sections))
                                .value(this::getSectionCount),
                        choice(R.string.cirrus_set_history, mGeneral.getHistoryState(), new int[][]{
                                {R.string.cirrus_set_history_auto, GeneralData.HISTORY_AUTO},
                                {R.string.cirrus_set_history_on, GeneralData.HISTORY_ENABLED},
                                {R.string.cirrus_set_history_off, GeneralData.HISTORY_DISABLED}}, state -> {
                                    mGeneral.setHistoryState(state);
                                    MediaServiceManager.instance().enableHistory(state != GeneralData.HISTORY_DISABLED);
                                }),
                        link(R.string.cirrus_set_country, () -> openLanguage(R.string.cirrus_set_country, R.string.dialog_select_country)),
                        link(R.string.cirrus_search, () -> SearchSettingsPresenter.instance(mContext).show()));
    }

    private CharSequence getSectionCount() {
        SidebarService sidebar = SidebarService.instance(mContext);
        int all = 0;
        int shown = 0;
        for (int sectionId : sidebar.getDefaultSections().values()) {
            if (sectionId != MediaGroup.TYPE_SETTINGS) {
                all++;
                shown += sidebar.isSectionPinned(sectionId) ? 1 : 0;
            }
        }
        return mContext.getString(R.string.cirrus_set_count, shown, all);
    }

    // ------------------------------------------------------------------ app

    private SettingsPage createApp() {
        return page(R.string.cirrus_set_app)
                .card(
                        link(R.string.cirrus_set_start, () -> openGeneral(R.string.cirrus_set_start, R.string.boot_to_section)),
                        choice(R.string.cirrus_set_exit, mGeneral.getAppExitShortcut(), new int[][]{
                                {R.string.cirrus_set_exit_once, GeneralData.EXIT_SINGLE_BACK},
                                {R.string.cirrus_set_exit_twice, GeneralData.EXIT_DOUBLE_BACK},
                                {R.string.option_never, GeneralData.EXIT_NONE}}, mGeneral::setAppExitShortcut))
                .card(
                        toggle(R.string.cirrus_set_screensaver, () -> !mGeneral.isScreensaverDisabled(), isOn -> mGeneral.setScreensaverDisabled(!isOn)),
                        link(R.string.cirrus_set_dimming, () -> openGeneral(R.string.cirrus_set_dimming, R.string.screen_dimming)))
                .card(
                        link(R.string.cirrus_set_remote, () -> RemoteControlSettingsPresenter.instance(mContext).show()),
                        link(R.string.cirrus_set_backup, () -> BackupSettingsPresenter.instance(mContext).show()));
    }

    // ------------------------------------------------------------------ advanced

    private SettingsPage createAdvanced(List<SettingsItem> upstream) {
        List<Setting> settings = new ArrayList<>();
        for (SettingsItem item : upstream) {
            if (item.imageResId != R.drawable.settings_about && item.onClick != null) { // ours is a category
                int summary = SettingsCategory.getSummary(item.imageResId);
                settings.add(Setting.link(item.title, item.onClick).summary(summary != 0 ? string(summary) : null));
            }
        }
        return page(R.string.cirrus_set_advanced).card(settings);
    }

    // ------------------------------------------------------------------ helpers

    private SettingsPage page(int titleRes) {
        return new SettingsPage(string(titleRes));
    }

    private String string(int resId) {
        return mContext.getString(resId);
    }

    private String getSeconds(int seconds) {
        return mContext.getString(R.string.cirrus_set_seconds, seconds);
    }

    private void askRestart() {
        MessageHelpers.showLongMessage(mContext, R.string.msg_restart_app);
    }

    private Setting link(int titleRes, Runnable action) {
        return Setting.link(string(titleRes), action);
    }

    private Setting toggle(int titleRes, Setting.Check check, Setting.Toggle toggle) {
        return Setting.toggle(string(titleRes), check, toggle);
    }

    /** @param options names and values. The current value may be one that only SmartTube's own list has. */
    private Setting choice(int titleRes, int current, int[][] options, IntSetter setter) {
        int[] values = new int[options.length];
        for (int i = 0; i < options.length; i++) {
            values[i] = options[i][1];
        }

        return number(titleRes, current, values, value -> {
            for (int[] option : options) {
                if (option[1] == value) {
                    return string(option[0]);
                }
            }
            return null;
        }, setter);
    }

    private interface Label {
        String of(int value);
    }

    private Setting number(int titleRes, int current, int[] values, Label label, IntSetter setter) {
        return link(titleRes, () -> {
            SettingsPage page = page(titleRes);
            List<Setting> settings = new ArrayList<>();
            for (int value : values) {
                settings.add(Setting.choice(label.of(value), () -> value == current, () -> {
                    setter.set(value);
                    mNavigator.close(page);
                }));
            }
            mNavigator.open(page.card(settings));
        }).value(() -> label.of(current));
    }

    private void openRadio(int titleRes, OptionCategory category) {
        mNavigator.open(mOptions.page(string(titleRes), category));
    }

    private void openGeneral(int titleRes, int upstreamRes) {
        openUpstreamList(titleRes, upstreamRes, () -> GeneralSettingsPresenter.instance(mContext).show());
    }

    /** Opens one list of a dialog of SmartTube, under our name. */
    private void openUpstreamList(int titleRes, int upstreamRes, Runnable show) {
        DialogCapture capture = DialogCapture.of(show);
        OptionCategory category = capture.find(string(upstreamRes));

        if (category == null) {
            show.run(); // renamed by a later SmartTube: the whole dialog
        } else if (category.type == OptionCategory.TYPE_SINGLE_BUTTON) {
            category.options.get(0).onSelect(true);
        } else {
            mNavigator.open(mOptions.page(string(titleRes), category).onClosed(capture::finish));
        }
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : text.substring(0, 1).toUpperCase() + text.substring(1);
    }
}
