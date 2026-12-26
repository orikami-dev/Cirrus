package dev.orikami.cirrus.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter.DialogHost;

import java.util.ArrayList;
import java.util.List;

/** Reads the options of a dialog of SmartTube without showing it, so that a page of ours can use some of them. */
final class DialogCapture implements DialogHost {
    private final List<OptionCategory> mCategories = new ArrayList<>();
    private final List<Runnable> mOnFinish = new ArrayList<>();

    private DialogCapture() {
    }

    /** @param show opens the dialog at once: not one that waits for the network */
    @NonNull
    static DialogCapture of(Runnable show) {
        DialogCapture capture = new DialogCapture();
        DialogHost host = AppDialogPresenter.getHost();
        AppDialogPresenter.setHost(capture);
        try {
            show.run();
        } finally {
            AppDialogPresenter.setHost(host);
        }
        return capture;
    }

    /** @param title start of the title: some of them end with the current value */
    @Nullable
    OptionCategory find(CharSequence title) {
        for (OptionCategory category : mCategories) {
            if (category.title != null && category.title.toString().startsWith(title.toString())) {
                return category;
            }
        }

        return null;
    }

    /** What SmartTube does when the dialog closes, such as asking to restart the app. */
    void finish() {
        for (Runnable callback : mOnFinish) {
            if (callback != null) {
                callback.run();
            }
        }
    }

    @Override
    public boolean onShow(List<OptionCategory> categories, CharSequence title, boolean isExpandable, List<Runnable> onFinish) {
        mCategories.addAll(categories);
        mOnFinish.addAll(onFinish);
        return true;
    }

    @Override
    public void onClose() {
    }

    @Override
    public void onGoBack() {
    }
}
