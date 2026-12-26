package dev.orikami.cirrus.settings;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Icon, color and description of a category of settings. The categories come from upstream, known by their picture. */
final class SettingsCategory {
    final int iconRes;
    final int color;
    final int textRes;

    private SettingsCategory(int iconRes, int color, int textRes) {
        this.iconRes = iconRes;
        this.color = color;
        this.textRes = textRes;
    }

    static SettingsCategory of(int imageResId) {
        if (imageResId == R.drawable.settings_account) {
            return new SettingsCategory(R.drawable.cirrus_ic_account, 0xFF5B7CFA, R.string.cirrus_about_accounts);
        } else if (imageResId == R.drawable.settings_cast) {
            return new SettingsCategory(R.drawable.cirrus_ic_cast, 0xFF2FA8C6, R.string.cirrus_about_remote);
        } else if (imageResId == R.drawable.settings_language) {
            return new SettingsCategory(R.drawable.cirrus_ic_language, 0xFF3D9B6B, R.string.cirrus_about_language);
        } else if (imageResId == R.drawable.settings_app) {
            return new SettingsCategory(R.drawable.cirrus_ic_tune, 0xFF8E8E93, R.string.cirrus_about_general);
        } else if (imageResId == R.drawable.settings_main_ui) {
            return new SettingsCategory(R.drawable.cirrus_ic_palette, 0xFFAF52DE, R.string.cirrus_about_ui);
        } else if (imageResId == R.drawable.settings_player) {
            return new SettingsCategory(R.drawable.cirrus_ic_play, 0xFFFF2E55, R.string.cirrus_about_player);
        } else if (imageResId == R.drawable.settings_afr) {
            return new SettingsCategory(R.drawable.cirrus_ic_speed, 0xFF5856D6, R.string.cirrus_about_afr);
        } else if (imageResId == R.drawable.settings_subtitles) {
            return new SettingsCategory(R.drawable.cirrus_ic_cc, 0xFFFF9500, R.string.cirrus_about_subtitles);
        } else if (imageResId == R.drawable.settings_search) {
            return new SettingsCategory(R.drawable.cirrus_ic_search, 0xFF0A84FF, R.string.cirrus_about_search);
        } else if (imageResId == R.drawable.settings_block) {
            return new SettingsCategory(R.drawable.cirrus_ic_shield, 0xFF34C759, R.string.cirrus_about_sponsorblock);
        } else if (imageResId == R.drawable.settings_dearrow) {
            return new SettingsCategory(R.drawable.cirrus_ic_text, 0xFFE0833C, R.string.cirrus_about_dearrow);
        } else if (imageResId == R.drawable.settings_backup) {
            return new SettingsCategory(R.drawable.cirrus_ic_backup, 0xFF30B0C7, R.string.cirrus_about_backup);
        } else if (imageResId == R.drawable.settings_about) {
            return new SettingsCategory(R.drawable.cirrus_ic_info, 0xFF636774, R.string.cirrus_about_about);
        }

        return new SettingsCategory(R.drawable.cirrus_ic_settings, 0xFF636774, 0); // new category of a later SmartTube
    }
}
