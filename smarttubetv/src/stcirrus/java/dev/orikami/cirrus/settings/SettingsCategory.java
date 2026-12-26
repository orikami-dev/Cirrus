package dev.orikami.cirrus.settings;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** The categories on the left. Their colors are those of Breeze: they say the category, and do not follow the theme. */
enum SettingsCategory {
    ACCOUNT(R.string.cirrus_set_account, R.drawable.cirrus_ic_account, 0xFF007AFF),
    LOOK(R.string.cirrus_set_look, R.drawable.cirrus_ic_palette, 0xFFAF52DE),
    PLAYBACK(R.string.cirrus_set_playback, R.drawable.cirrus_ic_play, 0xFFFF2D55),
    CONTENT(R.string.cirrus_set_content, R.drawable.cirrus_ic_videos, 0xFFFF9500),
    APP(R.string.cirrus_set_app, R.drawable.cirrus_ic_tune, 0xFF34C759),
    ABOUT(R.string.cirrus_about, R.drawable.cirrus_ic_info, 0xFF8E8E93),
    ADVANCED(R.string.cirrus_set_advanced, R.drawable.cirrus_ic_settings, 0xFF3C404D);

    final int titleRes;
    final int iconRes;
    final int color;

    SettingsCategory(int titleRes, int iconRes, int color) {
        this.titleRes = titleRes;
        this.iconRes = iconRes;
        this.color = color;
    }

    /** What a list of SmartTube holds, on the page « Advanced ». The lists are known by their picture. */
    static int getSummary(int imageResId) {
        if (imageResId == R.drawable.settings_account) {
            return R.string.cirrus_about_accounts;
        } else if (imageResId == R.drawable.settings_cast) {
            return R.string.cirrus_about_remote;
        } else if (imageResId == R.drawable.settings_language) {
            return R.string.cirrus_about_language;
        } else if (imageResId == R.drawable.settings_app) {
            return R.string.cirrus_about_general;
        } else if (imageResId == R.drawable.settings_main_ui) {
            return R.string.cirrus_about_ui;
        } else if (imageResId == R.drawable.settings_player) {
            return R.string.cirrus_about_player;
        } else if (imageResId == R.drawable.settings_afr) {
            return R.string.cirrus_about_afr;
        } else if (imageResId == R.drawable.settings_subtitles) {
            return R.string.cirrus_about_subtitles;
        } else if (imageResId == R.drawable.settings_search) {
            return R.string.cirrus_about_search;
        } else if (imageResId == R.drawable.settings_block) {
            return R.string.cirrus_about_sponsorblock;
        } else if (imageResId == R.drawable.settings_dearrow) {
            return R.string.cirrus_about_dearrow;
        } else if (imageResId == R.drawable.settings_backup) {
            return R.string.cirrus_about_backup;
        }

        return 0; // new list of a later SmartTube
    }
}
