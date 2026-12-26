package dev.orikami.cirrus.home;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** The places of the rail, and the sections of SmartTube that each of them holds. */
enum Page {
    HOME(R.string.cirrus_home, R.drawable.cirrus_ic_home),
    SUBSCRIPTIONS(R.string.cirrus_subscriptions, R.drawable.cirrus_ic_subs),
    EXPLORE(R.string.cirrus_explore, R.drawable.cirrus_ic_explore),
    LIBRARY(R.string.cirrus_library, R.drawable.cirrus_ic_library),
    SEARCH(R.string.cirrus_search, R.drawable.cirrus_ic_search),
    ACCOUNT(R.string.cirrus_account, R.drawable.cirrus_ic_account),
    SETTINGS(R.string.cirrus_settings, R.drawable.cirrus_ic_settings);

    final int titleRes;
    final int iconRes;

    Page(int titleRes, int iconRes) {
        this.titleRes = titleRes;
        this.iconRes = iconRes;
    }

    /** Pages made of tiles that open the sections of SmartTube. */
    boolean isHub() {
        return this == EXPLORE || this == LIBRARY;
    }

    /** Place of a section. The unknown ones are the channels and the playlists pinned by the user. */
    static Page of(BrowseSection section) {
        switch (section.getId()) {
            case MediaGroup.TYPE_HOME:
                return HOME;
            case MediaGroup.TYPE_SUBSCRIPTIONS:
                return SUBSCRIPTIONS;
            case MediaGroup.TYPE_SETTINGS:
                return SETTINGS;
            case MediaGroup.TYPE_SHORTS:
            case MediaGroup.TYPE_TRENDING:
            case MediaGroup.TYPE_KIDS_HOME:
            case MediaGroup.TYPE_SPORTS:
            case MediaGroup.TYPE_LIVE:
            case MediaGroup.TYPE_GAMING:
            case MediaGroup.TYPE_NEWS:
            case MediaGroup.TYPE_MUSIC:
                return EXPLORE;
            default:
                return section.getType() == BrowseSection.TYPE_ERROR ? HOME : LIBRARY;
        }
    }
}
