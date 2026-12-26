package dev.orikami.cirrus.settings;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

import dev.orikami.cirrus.ui.Ui;
import dev.orikami.cirrus.update.Updates;

/**
 * Settings in two columns: the categories on the left, what the selected one does on the right. The options open in
 * the panel of the dialogs, which takes the place of the right column.
 */
public class SettingsFragment extends Fragment {
    private final List<SettingsItem> mItems = new ArrayList<>();
    private final RowAdapter mAdapter = new RowAdapter();
    private VerticalGridView mList;
    private View mCard;
    private int mSelected;

    public void update(SettingsGroup group) {
        if (group == null || group.getItems() == null) {
            return;
        }

        mItems.clear();
        mItems.addAll(group.getItems());
        mAdapter.notifyDataSetChanged();
        showCategory(mSelected);
    }

    @Nullable
    public VerticalGridView getGrid() {
        return mList;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.cirrus_settings, container, false);

        mCard = root.findViewById(R.id.cirrus_settings_card);
        mList = root.findViewById(R.id.cirrus_settings_list);
        mList.setAdapter(mAdapter);
        mList.setOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
            @Override
            public void onChildViewHolderSelected(RecyclerView parent, RecyclerView.ViewHolder child, int position, int subposition) {
                parent.post(() -> showCategory(position)); // called during the layout
            }
        });
        mList.setSelectedPosition(mSelected);
        showCategory(mSelected);

        return root;
    }

    @Override
    public void onDestroyView() {
        mList.setAdapter(null);
        mList = null;
        mCard = null;
        super.onDestroyView();
    }

    private void showCategory(int position) {
        if (position < 0 || position >= mItems.size() || mCard == null) {
            return;
        }

        mSelected = position;
        for (int i = 0; i < mList.getChildCount(); i++) {
            View row = mList.getChildAt(i);
            row.setActivated(mList.getChildAdapterPosition(row) == position);
        }

        SettingsItem item = mItems.get(position);
        SettingsCategory category = SettingsCategory.of(item.imageResId);
        ImageView icon = mCard.findViewById(R.id.cirrus_settings_icon);
        icon.setImageResource(category.iconRes);
        icon.setImageTintList(ColorStateList.valueOf(Ui.WHITE));
        icon.setBackground(Ui.shape(category.color, Ui.dpf(mCard.getContext(), 20)));
        ((TextView) mCard.findViewById(R.id.cirrus_settings_name)).setText(item.title);
        TextView text = mCard.findViewById(R.id.cirrus_settings_text);
        String update = item.imageResId == R.drawable.settings_about ? Updates.instance(requireContext()).getWaitingVersion() : null;
        text.setText(update != null ? getString(R.string.cirrus_update_waiting, update)
                : category.textRes != 0 ? getString(category.textRes) : null);
        text.setVisibility(text.length() > 0 ? View.VISIBLE : View.GONE);
    }

    private void open(SettingsItem item) {
        if (item.imageResId == R.drawable.settings_about) {
            CirrusAbout.show(requireContext());
        } else if (item.onClick != null) {
            item.onClick.run();
        }
    }

    private final class RowAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();
            SettingsRow row = new SettingsRow(context);
            row.setLayoutParams(new ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 54)));
            return new RecyclerView.ViewHolder(row) {
            };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            SettingsItem item = mItems.get(position);
            ((SettingsRow) holder.itemView).bind(item);
            holder.itemView.setActivated(position == mSelected);
            holder.itemView.setOnClickListener(v -> open(item));
        }

        @Override
        public int getItemCount() {
            return mItems.size();
        }
    }
}
