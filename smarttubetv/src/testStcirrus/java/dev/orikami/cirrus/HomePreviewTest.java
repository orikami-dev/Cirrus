package dev.orikami.cirrus;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.graphics.Bitmap;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.TextView;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;

import java.util.List;

import dev.orikami.cirrus.ui.Ui;

public class HomePreviewTest extends BrowsePreview {
    @Test
    public void home() throws Exception {
        start();
        Preview.shoot(mActivity, "home-0-start");

        BrowseSection home = section(MediaGroup.TYPE_HOME);
        VideoGroup clear = VideoGroup.from(home);
        clear.setAction(VideoGroup.ACTION_REPLACE);
        mFragment.updateSection(clear);
        List<Video> resume = Samples.videos(0, 6);
        float[] percents = {62, 35, 80, 15, 50, 91};
        for (int i = 0; i < resume.size(); i++) {
            resume.get(i).percentWatched = percents[i];
        }
        show(MediaGroup.TYPE_HOME, "Reprendre", 0, resume);
        show(MediaGroup.TYPE_HOME, "Abonnements", 1, Samples.videos(4, 8));
        show(MediaGroup.TYPE_HOME, "Recommandations", 2, Samples.videos(8, 8));
        mFragment.showProgressBar(false);
        Preview.idle(3000);
        Preview.shoot(mActivity, "home-1-rows");

        assertEquals("Traverser les Alpes à pied en dix jours, seul et sans assistance", heroTitle());

        // The showcase follows once the focus rests
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        Preview.idle(800);
        assertEquals("Une semaine en voilier", heroTitle());
        Preview.shoot(mActivity, "home-2-right");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.idle(800);
        Preview.shoot(mActivity, "home-3-down");
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_LEFT);
        Preview.shoot(mActivity, "home-4-rail");

        // The picture melts into the page of the new theme too
        Preview.press(mActivity, KeyEvent.KEYCODE_DPAD_RIGHT);
        MainUIData data = MainUIData.instance(mActivity);
        data.setColorScheme(data.getColorSchemes().get(2));
        Preview.idle(1500);
        Preview.shoot(mActivity, "home-5-theme");
        Bitmap screen = Preview.capture(mActivity.getWindow());
        assertClose("page", Ui.bg(), screen.getPixel(500, 30));
        assertClose("edge of the picture", Ui.bg(), screen.getPixel(601, 100));
        assertNotEquals("no picture", Ui.bg(), screen.getPixel(1700, 60));
    }

    /** The first text under the name of the row. */
    private String heroTitle() {
        ViewGroup texts = (ViewGroup) ((ViewGroup) mActivity.findViewById(R.id.cirrus_hero)).getChildAt(2);
        return ((TextView) texts.getChildAt(1)).getText().toString();
    }
}
