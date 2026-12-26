package dev.orikami.cirrus.settings;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

import dev.orikami.cirrus.update.Updates;

/** Settings in two columns: the categories on the left, their settings on the right, without a window in between. */
public class SettingsFragment extends Fragment {
    /** The settings of a category are read when the selection rests on it. */
    private static final int SETTLE_MS = 90;

    private final SettingsCategory[] mCategories = SettingsCategory.values();
    private final List<SettingsItem> mUpstream = new ArrayList<>();
    private final RowAdapter mAdapter = new RowAdapter();
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mShowCategory = this::showCategory;
    private final ViewTreeObserver.OnWindowFocusChangeListener mWindowListener = this::onWindowFocusChanged;
    private VerticalGridView mList;
    private VerticalGridView mPaneList;
    private SettingsPane mPane;
    private SettingsPages mPages;
    private int mSelected;
    private int mShown = -1;

    /** The presenter gives the lists of SmartTube, after the password if there is one. */
    public void update(SettingsGroup group) {
        if (group == null || group.getItems() == null) {
            return;
        }

        boolean isFirst = mUpstream.isEmpty();
        mUpstream.clear();
        mUpstream.addAll(group.getItems());

        if (isFirst) {
            mAdapter.notifyDataSetChanged();
            showCategory();
        }
    }

    @Nullable
    public VerticalGridView getGrid() {
        return mList;
    }

    /** @return false when there is nothing to close */
    public boolean onBackPressed() {
        if (mPane == null || !mPaneList.hasFocus()) {
            return false;
        }

        if (!mPane.back()) {
            mList.requestFocus();
        }
        return true;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.cirrus_settings, container, false);

        mPaneList = root.findViewById(R.id.cirrus_settings_pane);
        mPane = new SettingsPane(mPaneList);
        mPages = new SettingsPages(requireContext(), mPane);
        mPaneList.setOnKeyInterceptListener(event -> onPaneKey(event));

        mList = root.findViewById(R.id.cirrus_settings_list);
        mList.setAdapter(mAdapter);
        mList.setOnKeyInterceptListener(event -> onListKey(event));
        mList.setOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
            @Override
            public void onChildViewHolderSelected(RecyclerView parent, RecyclerView.ViewHolder child, int position, int subposition) {
                if (position >= 0 && position != mSelected) {
                    mSelected = position;
                    mHandler.removeCallbacks(mShowCategory);
                    mHandler.postDelayed(mShowCategory, SETTLE_MS);
                }
            }
        });
        mList.setSelectedPosition(mSelected);
        showCategory();

        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        AppDialogPresenter.setHost(mPane);
        requireView().getViewTreeObserver().addOnWindowFocusChangeListener(mWindowListener);
        mPane.refresh();
    }

    @Override
    public void onPause() {
        requireView().getViewTreeObserver().removeOnWindowFocusChangeListener(mWindowListener);
        if (AppDialogPresenter.getHost() == mPane) {
            AppDialogPresenter.setHost(null);
        }
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        mHandler.removeCallbacks(mShowCategory);
        mPane.closeAll();
        mPaneList.setAdapter(null);
        mList.setAdapter(null);
        mPane = null;
        mPaneList = null;
        mList = null;
        mShown = -1;
        super.onDestroyView();
    }

    /** A small window, such as the one that asks for a name or a password, may have changed a value. */
    private void onWindowFocusChanged(boolean hasFocus) {
        if (hasFocus && mPane != null) {
            mPane.refresh();
        }
    }

    private void showCategory() {
        if (mPane == null || mUpstream.isEmpty() || mShown == mSelected) {
            return;
        }

        mShown = mSelected;
        for (int i = 0; i < mList.getChildCount(); i++) {
            View row = mList.getChildAt(i);
            row.setActivated(mList.getChildAdapterPosition(row) == mShown);
        }
        SettingsCategory category = mCategories[mShown];
        mPane.setRoot(() -> mPages.create(category, mUpstream));
    }

    private boolean onListKey(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_DPAD_RIGHT) {
            return false;
        }

        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            enterPane();
        }
        return true;
    }

    private boolean onPaneKey(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_DPAD_LEFT) {
            return false;
        }

        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            onBackPressed();
        }
        return true;
    }

    private void enterPane() {
        mHandler.removeCallbacks(mShowCategory);
        showCategory();
        mPaneList.requestFocus();
    }

    private final class RowAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            SettingsRow row = new SettingsRow(parent.getContext());
            row.setLayoutParams(new ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    getResources().getDimensionPixelSize(R.dimen.cirrus_line_height)));
            return new RecyclerView.ViewHolder(row) {
            };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            boolean hasUpdate = mCategories[position] == SettingsCategory.ABOUT
                    && Updates.instance(requireContext()).getWaitingVersion() != null;
            ((SettingsRow) holder.itemView).bind(mCategories[position], hasUpdate);
            holder.itemView.setActivated(position == mSelected);
            holder.itemView.setOnClickListener(v -> enterPane());
        }

        @Override
        public int getItemCount() {
            return mUpstream.isEmpty() ? 0 : mCategories.length;
        }
    }
}
