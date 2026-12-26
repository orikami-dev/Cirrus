package dev.orikami.cirrus.settings;

/** Moves between the pages of the settings. */
interface SettingsNavigator {
    void open(SettingsPage page);

    /** Closes this page if it is still the one on screen: a choice may have opened another one. */
    void close(SettingsPage page);
}
