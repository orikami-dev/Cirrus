package dev.orikami.cirrus.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem.VideoPreset;

import java.util.ArrayList;
import java.util.List;

/**
 * The video formats of SmartTube (codec, frame rate, HDR), reduced to a definition. A format is a maximum: a video that
 * does not reach it, or that has no HDR, plays in its best one.
 */
final class Quality {
    interface Support {
        boolean isSupported(VideoPreset preset);
    }

    private static final int MIN_HEIGHT = 360;
    /** The most common on YouTube and the lightest for a TV first. */
    private static final String[] CODECS = {"vp9", "avc", "av01"};

    private Quality() {
    }

    /** Definitions that this device plays, the best first. */
    @NonNull
    static List<Integer> getHeights(VideoPreset[] presets, Support support) {
        List<Integer> result = new ArrayList<>();
        for (int i = presets.length - 1; i >= 0; i--) { // upstream sorts them from the lowest
            int height = presets[i].getHeight();
            if (height >= MIN_HEIGHT && !result.contains(height) && find(presets, support, height, false) != null) {
                result.add(height);
            }
        }
        return result;
    }

    /** @return the format for this definition, or null if this device has none */
    @Nullable
    static FormatItem find(VideoPreset[] presets, Support support, int height, boolean isHdr) {
        for (String codec : CODECS) {
            VideoPreset best = null;
            for (VideoPreset preset : presets) {
                if (preset.getHeight() == height && preset.name.contains(codec) && isHdr(preset.name) == isHdr
                        && support.isSupported(preset)
                        && (best == null || preset.format.getFrameRate() > best.format.getFrameRate())) {
                    best = preset;
                }
            }

            if (best != null) {
                return best.format;
            }
        }

        return null;
    }

    /** @return the preset of this format, or null when the quality is automatic */
    @Nullable
    static VideoPreset getPreset(VideoPreset[] presets, @Nullable FormatItem format) {
        if (format == null || !format.isPreset()) {
            return null;
        }

        for (VideoPreset preset : presets) {
            if (preset.format.equals(format)) {
                return preset;
            }
        }

        return null;
    }

    static boolean isHdr(String name) {
        return name.contains("hdr");
    }

    @NonNull
    static String getLabel(int height) {
        return height == 4320 ? "8K" : height == 2160 ? "4K" : height + "p";
    }
}
