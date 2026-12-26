package dev.orikami.cirrus.home;

import android.content.Context;
import android.os.Bundle;
import android.util.Pair;

import androidx.annotation.Nullable;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.SinglePresenterSelector;
import androidx.leanback.widget.VerticalGridPresenter;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoGridFragment;

/** The grid of the library: the cards are larger than elsewhere, one less on each line. */
public class VideoWall extends VideoGridFragment {
    private final LargeCard mCard = new LargeCard();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        mCard.setOnItemViewLongPressedListener((holder, item) -> {
            if (item instanceof Video) {
                BrowsePresenter.instance(getContext()).onVideoItemLongClicked((Video) item);
            }
        });
        super.onCreate(savedInstanceState);
    }

    @Override
    public void setGridPresenter(VerticalGridPresenter gridPresenter) {
        gridPresenter.setNumberOfColumns(getColumns(requireContext()));
        super.setGridPresenter(gridPresenter);
    }

    @Override
    public void setAdapter(ObjectAdapter adapter) {
        adapter.setPresenterSelector(new SinglePresenterSelector(mCard));
        super.setAdapter(adapter);
    }

    /** The size chosen in the settings still counts. */
    private static int getColumns(Context context) {
        float scale = MainUIData.instance(context).getVideoGridScale();
        return Math.max(1, GridFragmentHelper.getMaxColsNum(context, R.dimen.card_width, scale) - 1);
    }

    private static final class LargeCard extends VideoCardPresenter {
        /** The cards and their gaps fill the width that the smaller ones filled. */
        @Override
        protected Pair<Integer, Integer> getCardDimensPx(Context context) {
            Pair<Integer, Integer> small = super.getCardDimensPx(context);
            int columns = getColumns(context);
            int gap = context.getResources().getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);
            int width = ((columns + 1) * small.first + gap) / columns;
            return new Pair<>(width, Math.round((float) width * small.second / small.first));
        }
    }
}
