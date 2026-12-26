package dev.orikami.cirrus.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** One line of the settings: a switch, a choice, a link to another page, or a text. */
final class Setting {
    enum Mark { NONE, ARROW, SWITCH, RADIO }

    interface Text {
        @Nullable
        CharSequence get();
    }

    interface Check {
        boolean isOn();
    }

    interface Toggle {
        void set(boolean isOn);
    }

    final Mark mark;
    final CharSequence title;
    /** Second line, smaller. */
    @Nullable
    CharSequence summary;
    /** Current value, on the right. Read each time the line is shown. */
    @Nullable
    Text value;
    @Nullable
    Check check;
    @Nullable
    Runnable action;
    /** Color of the dot before the title, or 0. */
    int dot;
    /** First line of a card. */
    boolean isFirst;
    boolean isLast;

    private Setting(Mark mark, CharSequence title) {
        this.mark = mark;
        this.title = title;
    }

    /** Opens something: a page, a window, a list. */
    static Setting link(CharSequence title, Runnable action) {
        Setting setting = new Setting(Mark.ARROW, title);
        setting.action = action;
        return setting;
    }

    static Setting toggle(CharSequence title, Check check, Toggle toggle) {
        Setting setting = new Setting(Mark.SWITCH, title);
        setting.check = check;
        setting.action = () -> toggle.set(!check.isOn());
        return setting;
    }

    static Setting choice(CharSequence title, Check check, Runnable action) {
        Setting setting = new Setting(Mark.RADIO, title);
        setting.check = check;
        setting.action = action;
        return setting;
    }

    static Setting text(CharSequence text) {
        return new Setting(Mark.NONE, text);
    }

    @NonNull
    Setting value(@Nullable Text value) {
        this.value = value;
        return this;
    }

    @NonNull
    Setting summary(@Nullable CharSequence summary) {
        this.summary = summary;
        return this;
    }

    @NonNull
    Setting dot(int color) {
        this.dot = color;
        return this;
    }

    boolean isOn() {
        return check != null && check.isOn();
    }
}
