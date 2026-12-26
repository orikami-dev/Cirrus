package dev.orikami.cirrus.home;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.orikami.cirrus.ui.Ui;

/**
 * The choices at the top of Explore and of the library: the sections, then the channels. The page under it changes
 * when the focus rests on a choice, never while the user goes through them.
 */
public class StripView extends HorizontalGridView {
    interface Listener {
        /** The focus rests on another choice than the one on screen. */
        void onStripItemChosen(StripItem item);

        void onStripItemClicked(StripItem item);

        void onStripItemLongClicked(StripItem item);
    }

    /** View of a choice. */
    interface Cell {
        void bind(StripItem item);

        /** Its page is on screen */
        void setCurrent(boolean current);
    }

    private static final int REST_MS = 350;
    private static final int GAP_DP = 10;
    private static final int TYPE_CHIP = 0;
    private static final int TYPE_CHANNEL = 1;

    private final List<StripItem> mItems = new ArrayList<>();
    private final ItemAdapter mAdapter = new ItemAdapter();
    private final Runnable mChoose = this::choose;
    private Listener mListener;
    private StripItem mCurrent;

    public StripView(Context context, AttributeSet attrs) {
        super(context, attrs);

        setItemSpacing(Ui.dp(context, GAP_DP));
        setClipToPadding(false);
        setClipChildren(false);
        setItemAnimator(null);
        setHasFixedSize(true);
        mAdapter.setHasStableIds(true);
        setAdapter(mAdapter);
        addOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
            @Override
            public void onChildViewHolderSelected(@NonNull RecyclerView parent, @Nullable RecyclerView.ViewHolder child, int position, int subposition) {
                waitForRest();
            }
        });
    }

    void setListener(Listener listener) {
        mListener = listener;
    }

    void setItems(List<StripItem> allItems) {
        List<StripItem> items = withoutDuplicates(allItems);

        if (isSame(items)) {
            return;
        }

        StripItem selected = getSelected();
        mItems.clear();
        mItems.addAll(items);
        mAdapter.notifyDataSetChanged();

        int position = indexOf(selected);
        if (position == -1) { // it has just been removed
            position = Math.max(0, indexOf(mCurrent));
        }
        setSelectedPosition(position);
    }

    private static List<StripItem> withoutDuplicates(List<StripItem> items) {
        Set<Long> ids = new HashSet<>();
        List<StripItem> result = new ArrayList<>();
        for (StripItem item : items) {
            if (ids.add(item.getId())) {
                result.add(item);
            }
        }
        return result;
    }

    private boolean isSame(List<StripItem> items) {
        if (items.size() != mItems.size()) {
            return false;
        }

        for (int i = 0; i < items.size(); i++) {
            StripItem item = items.get(i);
            StripItem old = mItems.get(i);
            if (!item.isSame(old) || !item.title.equals(old.title) || item.section != old.section || item.channel != old.channel) {
                return false;
            }
        }

        return true;
    }

    /** The choice whose page is on screen. */
    void setCurrent(StripItem current) {
        removeCallbacks(mChoose);
        mCurrent = current;
        updateCells();

        int position = indexOf(current);
        if (!hasFocus() && position != -1) {
            setSelectedPosition(position);
        }
    }

    /** Draws the cells again, for instance when a channel has no longer anything new. */
    void updateCells() {
        for (int i = 0; i < getChildCount(); i++) {
            RecyclerView.ViewHolder holder = getChildViewHolder(getChildAt(i));
            int position = holder.getAdapterPosition();
            if (position != NO_POSITION && position < mItems.size()) {
                ((Holder) holder).bind(mItems.get(position));
            }
        }
    }

    @Nullable
    private StripItem getSelected() {
        int position = getSelectedPosition();
        return position >= 0 && position < mItems.size() ? mItems.get(position) : null;
    }

    private int indexOf(StripItem item) {
        for (int i = 0; i < mItems.size(); i++) {
            if (mItems.get(i).isSame(item)) {
                return i;
            }
        }
        return -1;
    }

    /** From a channel to the first section. @return false when the focus is already on a section */
    boolean goToStart() {
        StripItem selected = getSelected();

        if (selected == null || !selected.isChannel() || mItems.get(0).isChannel()) {
            return false;
        }

        setSelectedPosition(0);
        return true;
    }

    private void waitForRest() {
        removeCallbacks(mChoose);
        StripItem selected = getSelected();
        if (hasFocus() && selected != null && !selected.isSame(mCurrent)) {
            postDelayed(mChoose, REST_MS);
        }
    }

    private void choose() {
        StripItem selected = getSelected();
        if (mListener != null && selected != null && !selected.isSame(mCurrent)) {
            mListener.onStripItemChosen(selected);
        }
    }

    /** The user leaves for the page: it has to be the one of the focused choice. */
    void chooseNow() {
        removeCallbacks(mChoose);
        choose();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(mChoose);
        super.onDetachedFromWindow();
    }

    /** From the page or from the rail: always to the choice on screen. */
    @Override
    public boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        int position = indexOf(mCurrent);
        if (position != -1 && position != getSelectedPosition()) {
            setSelectedPosition(position);
        }
        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    private final class ItemAdapter extends RecyclerView.Adapter<Holder> {
        @Override
        public int getItemCount() {
            return mItems.size();
        }

        @Override
        public long getItemId(int position) {
            return mItems.get(position).getId();
        }

        @Override
        public int getItemViewType(int position) {
            return mItems.get(position).isChannel() ? TYPE_CHANNEL : TYPE_CHIP;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();

            if (viewType == TYPE_CHANNEL) {
                ChannelView view = new ChannelView(context);
                view.setLayoutParams(new ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
                return new Holder(view, view, view);
            }

            // At the height of the pictures of the channels
            ChipView chip = new ChipView(context);
            FrameLayout frame = new FrameLayout(context);
            frame.setClipChildren(false);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, Ui.dp(context, ChipView.HEIGHT_DP));
            params.topMargin = Ui.dp(context, (ChannelView.PICTURE_DP - ChipView.HEIGHT_DP) / 2f);
            frame.addView(chip, params);
            frame.setLayoutParams(new ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
            return new Holder(frame, chip, chip);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            holder.bind(mItems.get(position));
        }
    }

    private final class Holder extends RecyclerView.ViewHolder {
        private final Cell mCell;
        private StripItem mItem;

        Holder(View root, View target, Cell cell) {
            super(root);
            mCell = cell;
            target.setOnClickListener(v -> {
                if (mListener != null) {
                    mListener.onStripItemClicked(mItem);
                }
            });
            target.setOnLongClickListener(v -> {
                if (mListener != null) {
                    mListener.onStripItemLongClicked(mItem);
                }
                return true;
            });
        }

        void bind(StripItem item) {
            mItem = item;
            mCell.bind(item);
            mCell.setCurrent(item.isSame(mCurrent));
        }
    }
}
