package dev.orikami.cirrus.home;

import android.content.Context;

import androidx.leanback.widget.BaseOnItemViewClickedListener;
import androidx.leanback.widget.BaseOnItemViewSelectedListener;
import androidx.leanback.widget.Row;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ShortsCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoRowsFragment;

/** The rows of the home page. Says which video has the focus, for the showcase above: the previews play there, not in the cards. */
public class HomePage extends VideoRowsFragment {
    interface Listener {
        void onVideoSelected(Video video, String rowTitle);

        void onVideoClicked();
    }

    private Listener mListener;

    void setListener(Listener listener) {
        mListener = listener;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Override
    public void setOnItemViewSelectedListener(BaseOnItemViewSelectedListener listener) {
        super.setOnItemViewSelectedListener((holder, item, rowHolder, row) -> {
            listener.onItemSelected(holder, item, rowHolder, row);
            if (mListener != null && item instanceof Video) {
                Row titled = (Row) row;
                mListener.onVideoSelected((Video) item, titled != null && titled.getHeaderItem() != null ? titled.getHeaderItem().getName() : null);
            }
        });
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Override
    public void setOnItemViewClickedListener(BaseOnItemViewClickedListener listener) {
        super.setOnItemViewClickedListener((holder, item, rowHolder, row) -> {
            if (mListener != null) {
                mListener.onVideoClicked();
            }
            listener.onItemClicked(holder, item, rowHolder, row);
        });
    }

    @Override
    protected VideoCardPresenter createCardPresenter() {
        return new VideoCardPresenter() {
            @Override
            protected int getCardPreviewType(Context context) {
                return MainUIData.CARD_PREVIEW_DISABLED;
            }
        };
    }

    @Override
    protected ShortsCardPresenter createShortsPresenter() {
        return new ShortsCardPresenter() {
            @Override
            protected int getCardPreviewType(Context context) {
                return MainUIData.CARD_PREVIEW_DISABLED;
            }
        };
    }
}
