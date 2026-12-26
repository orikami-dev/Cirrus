package dev.orikami.cirrus.settings;

import android.content.Context;

import com.liskovsoft.sharedutils.helpers.AppInfoHelpers;
import com.liskovsoft.sharedutils.helpers.FileHelpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.tv.BuildConfig;
import com.liskovsoft.smartyoutubetv2.tv.R;

import dev.orikami.cirrus.update.Updates;

/** « About » of Cirrus: version, updates, credits, licence and privacy. Replaces the one of SmartTube. */
final class AboutPage {
    private AboutPage() {
    }

    static SettingsPage create(Context context, SettingsNavigator navigator) {
        Updates updates = Updates.instance(context);
        String waiting = updates.getWaitingVersion();

        return new SettingsPage(context.getString(R.string.cirrus_about))
                .card(
                        Setting.link(waiting != null ? context.getString(R.string.cirrus_update_title, waiting)
                                : context.getString(R.string.cirrus_update_check), () -> {
                            MessageHelpers.showMessage(context, R.string.cirrus_update_checking);
                            updates.check(true);
                        }).summary(context.getString(R.string.cirrus_about_version,
                                AppInfoHelpers.getAppVersionName(context), BuildConfig.SMARTTUBE_VERSION)),
                        Setting.toggle(context.getString(R.string.cirrus_update_automatic), updates::isAutomatic, updates::setAutomatic))
                .card(
                        text(context, navigator, R.string.cirrus_about_credits, () -> context.getString(R.string.cirrus_about_credits_text)),
                        text(context, navigator, R.string.cirrus_about_privacy, () -> context.getString(R.string.cirrus_about_privacy_text)),
                        text(context, navigator, R.string.cirrus_about_license,
                                () -> FileHelpers.toString(context.getResources().openRawResource(R.raw.cirrus_smarttube_license))));
    }

    private static Setting text(Context context, SettingsNavigator navigator, int titleRes, Setting.Text text) {
        return Setting.link(context.getString(titleRes), () -> navigator.open(
                new SettingsPage(context.getString(titleRes)).card(OptionSettings.paragraphs(text.get()))));
    }
}
