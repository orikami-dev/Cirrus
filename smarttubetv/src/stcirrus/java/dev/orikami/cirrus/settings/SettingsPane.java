package dev.orikami.cirrus.settings;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter.DialogHost;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import dev.orikami.cirrus.ui.Ui;

/**
 * The right column: the page of the category, and above it the pages opened from it, always at the same place and size.
 * The dialogs that SmartTube opens from there become pages too.
 */
final class SettingsPane implements SettingsNavigator, DialogHost {
    interface Root {
        SettingsPage create();
    }

    private static final int FADE_MS = 140;
    private static final int TITLE = 0;
    private static final int SETTING = 1;

    private static final class Level {
        SettingsPage page;
        int position;

        Level(SettingsPage page) {
            this.page = page;
            this.position = page.getStart();
        }
    }

    private final VerticalGridView mList;
    private final OptionSettings mOptions;
    private final Adapter mAdapter = new Adapter();
    private final Deque<Level> mLevels = new ArrayDeque<>();
    private Root mRoot;

    SettingsPane(VerticalGridView list) {
        mList = list;
        mList.setAdapter(mAdapter);
        mList.setItemAnimator(null);
        mOptions = new OptionSettings(list.getContext(), this);
    }

    /** Shows a category. The pages of the previous one are closed. */
    void setRoot(Root root) {
        closeAll();
        mRoot = root;
        mLevels.push(new Level(root.create()));
        show(false);
    }

    /** Reads the settings again: they may have changed on another screen. */
    void refresh() {
        if (mLevels.isEmpty()) {
            return;
        }

        savePosition();
        if (mLevels.size() == 1) {
            mLevels.peek().page = mRoot.create();
        }
        show(false);
    }

    /** Closes the pages, for good. */
    void closeAll() {
        while (!mLevels.isEmpty()) {
            Level level = mLevels.pop();
            if (level.page.onClosed != null) {
                level.page.onClosed.run();
            }
        }
    }

    boolean isDeep() {
        return mLevels.size() > 1;
    }

    /** @return false on the page of the category */
    boolean back() {
        if (!isDeep()) {
            return false;
        }

        Level level = mLevels.pop();
        if (level.page.onClosed != null) {
            level.page.onClosed.run();
        }
        showParent();
        return true;
    }

    @Override
    public void open(SettingsPage page) {
        savePosition();
        mLevels.push(new Level(page));
        show(true);
    }

    @Override
    public void close(SettingsPage page) {
        if (!mLevels.isEmpty() && mLevels.peek().page == page) {
            back();
        }
    }

    private void showParent() {
        if (mLevels.size() == 1) {
            mLevels.peek().page = mRoot.create(); // with the new values
        }
        show(true);
    }

    private void savePosition() {
        if (!mLevels.isEmpty()) {
            mLevels.peek().position = Math.max(0, mList.getSelectedPosition() - 1);
        }
    }

    private void show(boolean isAnimated) {
        Level level = mLevels.peek();
        int last = level.page.settings.size(); // the title is the first line
        mAdapter.notifyDataSetChanged(); // first: the grid must not scroll with the lines of the page before
        mList.setSelectedPosition(Math.min(level.position + 1, Math.max(last, 0)));

        mList.animate().cancel();
        mList.setAlpha(1);
        if (isAnimated) {
            mList.setAlpha(0);
            mList.animate().alpha(1).setDuration(FADE_MS).start();
        }
    }

    /** Values that depend on the line just pressed. */
    private void updateValues() {
        for (int i = 0; i < mList.getChildCount(); i++) {
            View child = mList.getChildAt(i);
            int position = mList.getChildAdapterPosition(child);
            if (child instanceof SettingView && position > 0 && position <= mLevels.peek().page.settings.size()) {
                ((SettingView) child).bind(mLevels.peek().page.settings.get(position - 1));
            }
        }
    }

    private void press(Setting setting) {
        if (setting.action != null) {
            setting.action.run();
            if (!mLevels.isEmpty()) {
                updateValues();
            }
        }
    }

    // ------------------------------------------------------------------ dialogs of SmartTube

    @Override
    public boolean onShow(List<OptionCategory> categories, CharSequence title, boolean isExpandable, List<Runnable> onFinish) {
        if (!mList.hasFocus() || mLevels.isEmpty() || !OptionSettings.canShow(categories)) {
            return false;
        }

        open(mOptions.page(title, categories, isExpandable).onClosed(() -> {
            for (Runnable callback : onFinish) {
                if (callback != null) {
                    callback.run();
                }
            }
        }));
        return true;
    }

    /** SmartTube closes the whole dialog once the choice is made. */
    @Override
    public void onClose() {
        if (!isDeep()) {
            return;
        }

        while (isDeep()) {
            Level level = mLevels.pop();
            if (level.page.onClosed != null) {
                level.page.onClosed.run();
            }
        }
        showParent();
    }

    @Override
    public void onGoBack() {
        back();
    }

    // ------------------------------------------------------------------ list

    private final class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @Override
        public int getItemViewType(int position) {
            return position == 0 ? TITLE : SETTING;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();
            View view;
            ViewGroup.MarginLayoutParams params;
            if (viewType == TITLE) {
                view = createTitle(context);
                params = new ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        context.getResources().getDimensionPixelSize(R.dimen.cirrus_header_height));
            } else {
                view = new SettingView(context);
                params = new ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            view.setLayoutParams(params);
            return new RecyclerView.ViewHolder(view) {
            };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            SettingsPage page = mLevels.peek().page;

            if (position == 0) {
                TextView title = (TextView) holder.itemView;
                title.setText(page.title);
                title.setCompoundDrawablesRelativeWithIntrinsicBounds(isDeep() ? R.drawable.cirrus_ic_back : 0, 0, 0, 0);
                return;
            }

            Setting setting = page.settings.get(position - 1);
            SettingView view = (SettingView) holder.itemView;
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
            params.topMargin = setting.isFirst && position > 1 ? Ui.dp(view.getContext(), 12) : 0;
            view.setLayoutParams(params);
            view.bind(setting);
            view.setOnClickListener(v -> press(setting));
        }

        @Override
        public int getItemCount() {
            return mLevels.isEmpty() ? 0 : mLevels.peek().page.settings.size() + 1;
        }

        private TextView createTitle(Context context) {
            TextView title = Ui.text(context, 24, Ui.BOLD, Ui.label());
            title.setLetterSpacing(-0.02f);
            title.setGravity(Gravity.CENTER_VERTICAL);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setCompoundDrawablePadding(Ui.dp(context, 8));
            title.setPadding(Ui.dp(context, 4), 0, Ui.dp(context, 96), 0); // the clock is on the right
            return title;
        }
    }
}
