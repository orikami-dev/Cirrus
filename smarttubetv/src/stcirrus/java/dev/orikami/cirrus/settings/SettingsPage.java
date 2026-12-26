package dev.orikami.cirrus.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** One page of the settings: a title and cards of lines. */
final class SettingsPage {
    final CharSequence title;
    final List<Setting> settings = new ArrayList<>();
    /** Called once, when the page is closed. */
    @Nullable
    Runnable onClosed;

    SettingsPage(CharSequence title) {
        this.title = title;
    }

    @NonNull
    SettingsPage card(Setting... settings) {
        return card(Arrays.asList(settings));
    }

    /** Lines shown together. The null ones do not apply to this device or this account. */
    @NonNull
    SettingsPage card(List<Setting> settings) {
        Setting last = null;

        for (Setting setting : settings) {
            if (setting != null) {
                setting.isFirst = last == null;
                last = setting;
                this.settings.add(setting);
            }
        }

        if (last != null) {
            last.isLast = true;
        }

        return this;
    }

    @NonNull
    SettingsPage onClosed(@Nullable Runnable onClosed) {
        this.onClosed = onClosed;
        return this;
    }

    /** Line that gets the focus first: the current choice of a list. */
    int getStart() {
        for (int i = 0; i < settings.size(); i++) {
            if (settings.get(i).mark == Setting.Mark.RADIO && settings.get(i).isOn()) {
                return i;
            }
        }

        return 0;
    }
}
