package dev.orikami.cirrus.home;

import android.content.Context;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** Icon and colors of the tile of a section, on the Explore and Library pages. */
final class TileStyle {
    final int iconRes;
    final int from;
    final int to;

    private TileStyle(int iconRes, int from, int to) {
        this.iconRes = iconRes;
        this.from = from;
        this.to = to;
    }

    static String getTitle(Context context, BrowseSection section) {
        // Upstream uses the text of the red badge, in capital letters
        return section.getId() == MediaGroup.TYPE_LIVE ? context.getString(R.string.cirrus_live) : section.getTitle();
    }

    static TileStyle of(int sectionId) {
        switch (sectionId) {
            case MediaGroup.TYPE_MUSIC:
                return new TileStyle(R.drawable.cirrus_ic_music, 0xFFFF5C9A, 0xFF8E3BD1);
            case MediaGroup.TYPE_GAMING:
                return new TileStyle(R.drawable.cirrus_ic_gaming, 0xFF49C98A, 0xFF167D86);
            case MediaGroup.TYPE_NEWS:
                return new TileStyle(R.drawable.cirrus_ic_news, 0xFF6AA8FF, 0xFF2F55C8);
            case MediaGroup.TYPE_SHORTS:
                return new TileStyle(R.drawable.cirrus_ic_shorts, 0xFFFF8A5B, 0xFFD93A5E);
            case MediaGroup.TYPE_KIDS_HOME:
                return new TileStyle(R.drawable.cirrus_ic_kids, 0xFFFFC14D, 0xFFE8793A);
            case MediaGroup.TYPE_SPORTS:
                return new TileStyle(R.drawable.cirrus_ic_sports, 0xFF9CCB5A, 0xFF3C8A55);
            case MediaGroup.TYPE_LIVE:
                return new TileStyle(R.drawable.cirrus_ic_live, 0xFFFF6B6B, 0xFFB02A4B);
            case MediaGroup.TYPE_TRENDING:
                return new TileStyle(R.drawable.cirrus_ic_trending, 0xFFFFA24D, 0xFFCF4B3C);
            case MediaGroup.TYPE_HISTORY:
                return new TileStyle(R.drawable.cirrus_ic_history, 0xFF8C9BFF, 0xFF4A4FC4);
            case MediaGroup.TYPE_USER_PLAYLISTS:
                return new TileStyle(R.drawable.cirrus_ic_playlist, 0xFFB79BFF, 0xFF6D45C2);
            case MediaGroup.TYPE_CHANNEL_UPLOADS:
                return new TileStyle(R.drawable.cirrus_ic_channels, 0xFF55C6CF, 0xFF24709E);
            case MediaGroup.TYPE_MY_VIDEOS:
                return new TileStyle(R.drawable.cirrus_ic_videos, 0xFF7DB7E8, 0xFF3A6FA8);
            case MediaGroup.TYPE_NOTIFICATIONS:
                return new TileStyle(R.drawable.cirrus_ic_bell, 0xFFF2C14E, 0xFFC97B2B);
            case MediaGroup.TYPE_PLAYBACK_QUEUE:
                return new TileStyle(R.drawable.cirrus_ic_queue, 0xFF8794AD, 0xFF4A556E);
            case MediaGroup.TYPE_BLOCKED_CHANNELS:
                return new TileStyle(R.drawable.cirrus_ic_blocked, 0xFF7E8494, 0xFF424856);
            default:
                return new TileStyle(R.drawable.cirrus_ic_pin, 0xFF343948, 0xFF1C1F29);
        }
    }
}
