package dev.orikami.cirrus.home;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.PresenterSelector;
import androidx.leanback.widget.SinglePresenterSelector;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoRowsFragment;

/** The rows of Explore: the first one is made of large cards. */
public class ExploreRows extends VideoRowsFragment {
    private final FeatureCardPresenter mFeature = new FeatureCardPresenter();
    private final PresenterSelector mFeatureSelector = new SinglePresenterSelector(mFeature);
    private ObjectAdapter mFeatured;
    private PresenterSelector mFeaturedSelector;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        mFeature.setOnItemViewLongPressedListener((holder, item) -> {
            if (item instanceof Video) {
                BrowsePresenter.instance(getContext()).onVideoItemLongClicked((Video) item);
            }
        });
        super.onCreate(savedInstanceState);
    }

    @Override
    public void update(VideoGroup group) {
        super.update(group);

        // Before the row is drawn: the first group brings its videos with it
        ObjectAdapter first = getFirstRow();
        if (first == mFeatured) {
            return;
        }

        if (mFeatured != null) { // another row came above
            mFeatured.setPresenterSelector(mFeaturedSelector);
        }

        mFeatured = first;
        if (first != null) {
            mFeaturedSelector = first.getPresenterSelector();
            first.setPresenterSelector(mFeatureSelector);
        }
    }

    /** Its videos, or null when it can't be large: tall pictures, or nothing yet. */
    @Nullable
    private ObjectAdapter getFirstRow() {
        ObjectAdapter rows = getAdapter();
        if (rows == null || rows.size() == 0 || !(rows.get(0) instanceof ListRow)) {
            return null;
        }

        ObjectAdapter videos = ((ListRow) rows.get(0)).getAdapter();
        boolean canBeLarge = videos.size() > 0 && videos.get(0) instanceof Video
                && ((Video) videos.get(0)).hasVideo() && !((Video) videos.get(0)).isShorts;
        return canBeLarge ? videos : null;
    }
}
