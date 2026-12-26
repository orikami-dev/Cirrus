package dev.orikami.cirrus.home;

import android.content.Context;
import android.os.Bundle;
import android.util.Pair;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;

import java.util.ArrayList;
import java.util.List;

/** Explore or Library: one tile per section. */
public class HubFragment extends Fragment {
    interface Listener {
        void onTileClicked(BrowseSection section);

        void onTileLongClicked(BrowseSection section);
    }

    private final List<BrowseSection> mSections = new ArrayList<>();
    private final TileAdapter mAdapter = new TileAdapter();
    private Listener mListener;
    private VerticalGridView mGrid;
    private int mSelectedId = -1;

    void setListener(Listener listener) {
        mListener = listener;
    }

    void setSections(List<BrowseSection> sections) {
        if (mGrid != null && !mSections.isEmpty()) {
            mSelectedId = getSelectedId();
        }

        mSections.clear();
        mSections.addAll(sections);
        mAdapter.notifyDataSetChanged();
        restoreSelection();
    }

    /** Tile that gets the focus, when the user comes back from its section. */
    void setSelectedId(int sectionId) {
        mSelectedId = sectionId;
        restoreSelection();
    }

    @Nullable
    VerticalGridView getGrid() {
        return mGrid;
    }

    private int getSelectedId() {
        int position = mGrid.getSelectedPosition();
        return position >= 0 && position < mSections.size() ? mSections.get(position).getId() : -1;
    }

    private void restoreSelection() {
        if (mGrid == null) {
            return;
        }

        for (int i = 0; i < mSections.size(); i++) {
            if (mSections.get(i).getId() == mSelectedId) {
                mGrid.setSelectedPosition(i);
                return;
            }
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        mGrid = (VerticalGridView) inflater.inflate(R.layout.cirrus_hub, container, false);
        Context context = mGrid.getContext();
        mGrid.setNumColumns(Math.max(1,
                GridFragmentHelper.getMaxColsNum(context, R.dimen.card_width, MainUIData.instance(context).getVideoGridScale())));
        mGrid.setColumnWidth(getTileSize(context).first);
        mGrid.setAdapter(mAdapter);
        restoreSelection();
        return mGrid;
    }

    @Override
    public void onDestroyView() {
        mSelectedId = getSelectedId();
        mGrid.setAdapter(null);
        mGrid = null;
        super.onDestroyView();
    }

    /** Same size as the video cards. */
    private static Pair<Integer, Integer> getTileSize(Context context) {
        return GridFragmentHelper.getCardDimensPx(
                context, R.dimen.card_width, R.dimen.card_height, MainUIData.instance(context).getVideoGridScale());
    }

    private final class TileAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();
            Pair<Integer, Integer> size = getTileSize(context);
            HubTile tile = new HubTile(context);
            tile.setLayoutParams(new ViewGroup.MarginLayoutParams(size.first, size.second));
            return new RecyclerView.ViewHolder(tile) {
            };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            BrowseSection section = mSections.get(position);
            ((HubTile) holder.itemView).bind(section);
            holder.itemView.setOnClickListener(v -> {
                if (mListener != null) {
                    mListener.onTileClicked(section);
                }
            });
            holder.itemView.setOnLongClickListener(v -> {
                if (mListener != null) {
                    mListener.onTileLongClicked(section);
                }
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return mSections.size();
        }
    }
}
