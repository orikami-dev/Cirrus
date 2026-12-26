package dev.orikami.cirrus.home;

import android.content.Context;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.service.SidebarService;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** What Cirrus says and shows of the sections of SmartTube. */
final class Sections {
    /** The order of SmartTube starts with the Shorts and the children. */
    private static final Integer[] ORDER = {
            MediaGroup.TYPE_HOME,
            // Explore
            MediaGroup.TYPE_TRENDING, MediaGroup.TYPE_MUSIC, MediaGroup.TYPE_GAMING, MediaGroup.TYPE_NEWS,
            MediaGroup.TYPE_LIVE, MediaGroup.TYPE_SPORTS, MediaGroup.TYPE_SHORTS, MediaGroup.TYPE_KIDS_HOME,
            // Library
            MediaGroup.TYPE_SUBSCRIPTIONS, MediaGroup.TYPE_USER_PLAYLISTS, MediaGroup.TYPE_MY_VIDEOS,
            MediaGroup.TYPE_NOTIFICATIONS, MediaGroup.TYPE_PLAYBACK_QUEUE, MediaGroup.TYPE_CHANNEL_UPLOADS,
            MediaGroup.TYPE_BLOCKED_CHANNELS,
            MediaGroup.TYPE_HISTORY, MediaGroup.TYPE_SETTINGS};

    private Sections() {
    }

    static String getTitle(Context context, BrowseSection section) {
        // Upstream uses the text of the red badge, in capital letters
        return section.getId() == MediaGroup.TYPE_LIVE ? context.getString(R.string.cirrus_live) : section.getTitle();
    }

    static int getIcon(int sectionId) {
        switch (sectionId) {
            case MediaGroup.TYPE_MUSIC:
                return R.drawable.cirrus_ic_music;
            case MediaGroup.TYPE_GAMING:
                return R.drawable.cirrus_ic_gaming;
            case MediaGroup.TYPE_NEWS:
                return R.drawable.cirrus_ic_news;
            case MediaGroup.TYPE_SHORTS:
                return R.drawable.cirrus_ic_shorts;
            case MediaGroup.TYPE_KIDS_HOME:
                return R.drawable.cirrus_ic_kids;
            case MediaGroup.TYPE_SPORTS:
                return R.drawable.cirrus_ic_sports;
            case MediaGroup.TYPE_LIVE:
                return R.drawable.cirrus_ic_live;
            case MediaGroup.TYPE_TRENDING:
                return R.drawable.cirrus_ic_trending;
            case MediaGroup.TYPE_SUBSCRIPTIONS:
                return R.drawable.cirrus_ic_channels;
            case MediaGroup.TYPE_USER_PLAYLISTS:
                return R.drawable.cirrus_ic_playlist;
            case MediaGroup.TYPE_CHANNEL_UPLOADS:
                return R.drawable.cirrus_ic_channels;
            case MediaGroup.TYPE_MY_VIDEOS:
                return R.drawable.cirrus_ic_videos;
            case MediaGroup.TYPE_NOTIFICATIONS:
                return R.drawable.cirrus_ic_bell;
            case MediaGroup.TYPE_PLAYBACK_QUEUE:
                return R.drawable.cirrus_ic_queue;
            case MediaGroup.TYPE_BLOCKED_CHANNELS:
                return R.drawable.cirrus_ic_blocked;
            default:
                return R.drawable.cirrus_ic_pin;
        }
    }

    /** Behind the white icon of a section of the library: the colors of the icons in the settings. */
    static int getColor(int sectionId) {
        switch (sectionId) {
            case MediaGroup.TYPE_SUBSCRIPTIONS:
                return 0xFFFF2D55;
            case MediaGroup.TYPE_USER_PLAYLISTS:
                return 0xFFAF52DE;
            case MediaGroup.TYPE_MY_VIDEOS:
                return 0xFF007AFF;
            case MediaGroup.TYPE_NOTIFICATIONS:
                return 0xFFFF9500;
            case MediaGroup.TYPE_PLAYBACK_QUEUE:
                return 0xFF34C759;
            case MediaGroup.TYPE_BLOCKED_CHANNELS:
                return 0xFF8E8E93;
            default:
                return 0xFF5856D6;
        }
    }

    /**
     * Puts the sections in the order of the strips, once: only as long as they are in the order of SmartTube, so what
     * the user has moved stays there.
     *
     * @return true when the order has changed
     */
    static boolean arrange(SidebarService sidebar) {
        List<Integer> current = getOrder(sidebar);
        List<Integer> upstream = new ArrayList<>(sidebar.getDefaultSections().values());
        upstream.retainAll(current);

        if (!current.equals(upstream)) {
            return false;
        }

        List<Integer> wanted = new ArrayList<>(Arrays.asList(ORDER));
        wanted.retainAll(current);

        for (int i = 0; i < wanted.size(); i++) {
            // The pinned items may be anywhere in the list: only the sections are counted
            for (int from = getOrder(sidebar).indexOf(wanted.get(i)); from > i; from = getOrder(sidebar).indexOf(wanted.get(i))) {
                sidebar.moveSectionUp(wanted.get(i));
            }
        }

        return !wanted.equals(current);
    }

    private static List<Integer> getOrder(SidebarService sidebar) {
        List<Integer> result = new ArrayList<>();
        for (Video item : sidebar.getPinnedItems()) {
            if (item != null && item.sectionId != -1) {
                result.add(item.sectionId);
            }
        }
        return result;
    }
}
