package dev.orikami.cirrus.settings;

import android.content.Context;

import com.liskovsoft.sharedutils.helpers.AppInfoHelpers;
import com.liskovsoft.sharedutils.helpers.FileHelpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.tv.BuildConfig;
import com.liskovsoft.smartyoutubetv2.tv.R;

import dev.orikami.cirrus.update.Updates;

/** « About » of Cirrus: version, updates, credits, licence and privacy. Replaces the one of SmartTube. */
final class CirrusAbout {
    private CirrusAbout() {
    }

    static void show(Context context) {
        AppDialogPresenter dialog = AppDialogPresenter.instance(context);
        Updates updates = Updates.instance(context);

        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.cirrus_update_check), option -> {
            MessageHelpers.showMessage(context, R.string.cirrus_update_checking);
            updates.check(true);
        }));
        dialog.appendSingleSwitch(UiOptionItem.from(context.getString(R.string.cirrus_update_automatic),
                option -> updates.setAutomatic(option.isSelected()), updates.isAutomatic()));
        appendText(dialog, context.getString(R.string.cirrus_about_credits), context.getString(R.string.cirrus_about_credits_text));
        appendText(dialog, context.getString(R.string.cirrus_about_privacy), context.getString(R.string.cirrus_about_privacy_text));
        appendText(dialog, context.getString(R.string.cirrus_about_license),
                FileHelpers.toString(context.getResources().openRawResource(R.raw.cirrus_smarttube_license)));

        dialog.showDialog(context.getString(R.string.cirrus_about_version,
                AppInfoHelpers.getAppVersionName(context), BuildConfig.SMARTTUBE_VERSION));
    }

    private static void appendText(AppDialogPresenter dialog, String title, String text) {
        dialog.appendLongTextCategory(title, UiOptionItem.from(text));
    }
}
