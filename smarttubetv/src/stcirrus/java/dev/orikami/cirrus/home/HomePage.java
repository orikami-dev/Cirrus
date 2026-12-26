package dev.orikami.cirrus.home;

import androidx.leanback.widget.BaseOnItemViewSelectedListener;
import androidx.leanback.widget.Row;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoRowsFragment;

/** The rows of the home page. Says which video has the focus, for the showcase above. */
public class HomePage extends VideoRowsFragment {
    interface Listener {
        void onVideoSelected(Video video, String rowTitle);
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
}
