package dev.orikami.cirrus.home;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** The places of the rail, from top to bottom, and the sections of SmartTube that each of them holds. */
enum Page {
    HOME(R.string.cirrus_home, R.drawable.cirrus_ic_home),
    EXPLORE(R.string.cirrus_explore, R.drawable.cirrus_ic_explore),
    LIBRARY(R.string.cirrus_library, R.drawable.cirrus_ic_library),
    HISTORY(R.string.cirrus_history, R.drawable.cirrus_ic_history),
    SEARCH(R.string.cirrus_search, R.drawable.cirrus_ic_search),
    ACCOUNT(R.string.cirrus_account, R.drawable.cirrus_ic_account),
    SETTINGS(R.string.cirrus_settings, R.drawable.cirrus_ic_settings);

    final int titleRes;
    final int iconRes;

    Page(int titleRes, int iconRes) {
        this.titleRes = titleRes;
        this.iconRes = iconRes;
    }

    /** Pages that hold several sections: a strip at the top changes what is under it. */
    boolean hasStrip() {
        return this == EXPLORE || this == LIBRARY;
    }

    /** Section that the presenter brings back when the user has hidden all those of the page. */
    int getMainSection() {
        switch (this) {
            case EXPLORE:
                return MediaGroup.TYPE_MUSIC;
            case LIBRARY:
                return MediaGroup.TYPE_SUBSCRIPTIONS;
            case HISTORY:
                return MediaGroup.TYPE_HISTORY;
            case SETTINGS:
                return MediaGroup.TYPE_SETTINGS;
            default:
                return MediaGroup.TYPE_HOME;
        }
    }

    /** Place of a section. The unknown ones are the channels and the playlists pinned by the user. */
    static Page of(BrowseSection section) {
        switch (section.getId()) {
            case MediaGroup.TYPE_HOME:
                return HOME;
            case MediaGroup.TYPE_HISTORY:
                return HISTORY;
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
