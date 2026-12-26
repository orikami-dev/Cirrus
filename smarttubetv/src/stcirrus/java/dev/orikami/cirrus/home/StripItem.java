package dev.orikami.cirrus.home;

import android.content.Context;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

/** One choice of the strip: a section of SmartTube, or a channel. */
final class StripItem {
    final BrowseSection section;
    final Video channel;
    final String title;

    private StripItem(BrowseSection section, Video channel, String title) {
        this.section = section;
        this.channel = channel;
        this.title = title;
    }

    static StripItem of(Context context, BrowseSection section) {
        return new StripItem(section, null, Sections.getTitle(context, section));
    }

    static StripItem of(Video channel) {
        return new StripItem(null, channel, channel.getTitle());
    }

    boolean isChannel() {
        return channel != null;
    }

    /** The library is made of channels: its sections look like them. */
    boolean isRound() {
        return isChannel() || Page.of(section) == Page.LIBRARY;
    }

    /** Same place of the strip, even if its name or its dot has changed. */
    long getId() {
        return isChannel() ? 0x100000000L | (channelKey(channel) & 0xFFFFFFFFL) : section.getId() & 0xFFFFFFFFL;
    }

    private static int channelKey(Video channel) {
        return channel.channelId != null ? channel.channelId.hashCode() : channel.getId();
    }

    boolean isSame(StripItem other) {
        return other != null && getId() == other.getId();
    }
}
