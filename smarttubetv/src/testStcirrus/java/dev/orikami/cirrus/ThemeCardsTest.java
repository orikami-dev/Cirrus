package dev.orikami.cirrus;

import static org.junit.Assert.assertEquals;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;
import org.robolectric.annotation.Config;

import java.util.List;

/** The accent of the chosen theme reaches the part already watched, at the bottom of the cards. */
@Config(sdk = {30, 34}) // the cache of the drawables is not the same
public class ThemeCardsTest extends BrowsePreview {
    private static final int[] THEMES = {0, 2, 5, 0};
    private static final int[] ACCENTS = {
            R.color.cirrus_accent_cirrus, R.color.cirrus_accent_sunset, R.color.cirrus_accent_meadow,
            R.color.cirrus_accent_cirrus};

    @Test
    public void watchedPart() {
        start();
        List<Video> videos = Samples.videos(0, 6);
        videos.get(0).percentWatched = 100;
        show(MediaGroup.TYPE_HOME, "Reprendre", 0, videos);
        mFragment.showProgressBar(false);
        Preview.idle(1500);
        View bar = mActivity.findViewById(R.id.clip_progress);

        for (int i = 0; i < THEMES.length; i++) {
            choose(THEMES[i]);
            assertEquals("on the screen, theme " + THEMES[i], mActivity.getColor(ACCENTS[i]), color(bar));
        }

        // A card that waits for its next video is out of the screen when the theme changes
        ViewGroup parent = (ViewGroup) bar.getParent();
        parent.removeView(bar);
        choose(THEMES[1]);
        parent.addView(bar);
        assertEquals("back on the screen", mActivity.getColor(ACCENTS[1]), color(bar));
    }

    private void choose(int theme) {
        MainUIData data = MainUIData.instance(mActivity);
        data.setColorScheme(data.getColorSchemes().get(theme));
        Preview.idle(200);
    }

    private static int color(View bar) {
        Bitmap bitmap = Bitmap.createBitmap(bar.getWidth(), bar.getHeight(), Bitmap.Config.ARGB_8888);
        bar.draw(new Canvas(bitmap));
        return bitmap.getPixel(bar.getWidth() / 2, bar.getHeight() / 2);
    }
}
