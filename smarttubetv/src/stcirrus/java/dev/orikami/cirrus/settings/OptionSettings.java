package dev.orikami.cirrus.settings;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/** Turns the options of a dialog of SmartTube into lines of our settings. Same behavior as AppPreferenceManager. */
final class OptionSettings {
    private final Context mContext;
    private final SettingsNavigator mNavigator;

    OptionSettings(Context context, SettingsNavigator navigator) {
        mContext = context;
        mNavigator = navigator;
    }

    /** The chat and the comments keep their window. */
    static boolean canShow(List<OptionCategory> categories) {
        for (OptionCategory category : categories) {
            if (category.type == OptionCategory.TYPE_CHAT || category.type == OptionCategory.TYPE_COMMENTS) {
                return false;
            }
        }

        return true;
    }

    /** A whole dialog. A single list is shown at once, as in the window. */
    @NonNull
    SettingsPage page(@Nullable CharSequence title, List<OptionCategory> categories, boolean isExpandable) {
        if (isExpandable && categories.size() == 1 && hasOwnPage(categories.get(0))) {
            return page(categories.get(0).title != null ? categories.get(0).title : title, categories.get(0));
        }

        List<Setting> settings = new ArrayList<>();
        for (OptionCategory category : categories) {
            if (category.options != null && !category.options.isEmpty()) {
                settings.add(setting(category));
            }
        }

        return new SettingsPage(title != null ? title : "").card(settings);
    }

    /** One line for a list or for a single option. */
    @NonNull
    Setting setting(OptionCategory category) {
        OptionItem first = category.options.get(0);

        switch (category.type) {
            case OptionCategory.TYPE_SINGLE_SWITCH:
                return toggle(first);
            case OptionCategory.TYPE_SINGLE_BUTTON:
                return button(first);
            case OptionCategory.TYPE_RADIO_LIST:
                return radio(category.title, category);
            case OptionCategory.TYPE_CHECKBOX_LIST:
                return Setting.link(category.title, () -> mNavigator.open(page(category.title, category)))
                        .value(() -> mContext.getString(R.string.cirrus_set_count, countSelected(category), category.options.size()));
            default:
                return Setting.link(category.title, () -> mNavigator.open(page(category.title, category)));
        }
    }

    /** A list where one option is chosen, with the current one on the right. */
    @NonNull
    Setting radio(CharSequence title, OptionCategory category) {
        // The options do not know that another one was chosen
        int[] selected = {indexOfSelected(category)};
        return Setting.link(title, () -> mNavigator.open(radioPage(title, category, selected)))
                .value(() -> selected[0] >= 0 ? category.options.get(selected[0]).getTitle() : null);
    }

    @NonNull
    SettingsPage page(CharSequence title, OptionCategory category) {
        if (category.type == OptionCategory.TYPE_RADIO_LIST) {
            return radioPage(title, category, new int[]{indexOfSelected(category)});
        }

        SettingsPage page = new SettingsPage(title);
        List<Setting> settings = new ArrayList<>();
        for (OptionItem item : category.options) {
            if (category.type == OptionCategory.TYPE_CHECKBOX_LIST) {
                settings.add(toggle(item));
            } else if (category.type == OptionCategory.TYPE_LONG_TEXT) {
                settings.addAll(paragraphs(item.getTitle()));
            } else {
                settings.add(button(item));
            }
        }

        return page.card(settings);
    }

    /** Each paragraph is a line, so that a long text scrolls with the remote. */
    @NonNull
    static List<Setting> paragraphs(CharSequence text) {
        List<Setting> result = new ArrayList<>();
        for (String paragraph : text.toString().trim().split("\n\\s*\n")) {
            result.add(Setting.text(paragraph.replaceAll("\\s*\n\\s*", " ").trim()));
        }
        return result;
    }

    private SettingsPage radioPage(CharSequence title, OptionCategory category, int[] selected) {
        SettingsPage page = new SettingsPage(title);
        List<Setting> settings = new ArrayList<>();
        for (int i = 0; i < category.options.size(); i++) {
            int index = i;
            OptionItem item = category.options.get(i);
            settings.add(Setting.choice(item.getTitle(), () -> selected[0] == index, () -> {
                selected[0] = index;
                item.onSelect(true);
                mNavigator.close(page);
            }).summary(item.getDescription()));
        }

        return page.card(settings);
    }

    private Setting toggle(OptionItem item) {
        return Setting.toggle(item.getTitle(), item::isSelected, isOn -> {
            if (isOn) {
                select(item);
            } else {
                item.onSelect(false);
            }
        }).summary(item.getDescription());
    }

    private void select(OptionItem item) {
        if (item.getRequired() != null) {
            for (OptionItem required : item.getRequired()) {
                if (!required.isSelected()) {
                    MessageHelpers.showMessage(mContext, mContext.getString(R.string.require_checked, required.getTitle()));
                }
            }
        }

        if (item.getRadio() != null) {
            for (OptionItem other : item.getRadio()) {
                other.onSelect(false);
            }
        }

        item.onSelect(true);
    }

    private static Setting button(OptionItem item) {
        return Setting.link(item.getTitle(), () -> item.onSelect(true)).summary(item.getDescription());
    }

    /** False for a single switch or button, shown on a page of its own. */
    private static boolean hasOwnPage(OptionCategory category) {
        return category.options != null
                && category.type != OptionCategory.TYPE_SINGLE_SWITCH && category.type != OptionCategory.TYPE_SINGLE_BUTTON;
    }

    private static int indexOfSelected(OptionCategory category) {
        int result = -1;
        for (int i = 0; i < category.options.size(); i++) {
            if (category.options.get(i).isSelected()) {
                result = i; // the last one wins, as in the window: « No account » is always marked
            }
        }
        return result;
    }

    private static int countSelected(OptionCategory category) {
        int result = 0;
        for (OptionItem item : category.options) {
            if (item.isSelected()) {
                result++;
            }
        }
        return result;
    }
}
