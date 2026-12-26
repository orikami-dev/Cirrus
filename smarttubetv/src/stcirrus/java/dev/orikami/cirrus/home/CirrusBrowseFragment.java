package dev.orikami.cirrus.home;

import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.FocusFinder;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.leanback.app.BrowseSupportFragment;
import androidx.leanback.app.RowsSupportFragment;
import androidx.leanback.widget.BrowseFrameLayout;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.SignInError;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseSectionFragmentFactory;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.SectionHeaderItem;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.fragments.GridFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.ArrayList;
import java.util.List;

import dev.orikami.cirrus.settings.SettingsFragment;

/**
 * Home screen: the rail on the left, one page on the right. Replaces BrowseFragment and answers the same presenter,
 * so the sections, the content and the settings stay those of SmartTube.
 */
public class CirrusBrowseFragment extends Fragment implements BrowseView, RailView.Listener, HubFragment.Listener {
    private static final int SCRIM_MS = 180;

    private final List<BrowseSection> mSections = new ArrayList<>();
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private BrowsePresenter mPresenter;
    private BrowseSectionFragmentFactory mFactory;
    private CrashRestorer mCrashRestorer;
    private ProgressBarManager mProgress;
    private HomeRows mHomeRows;
    private boolean mIsCreated;
    /** Until the presenter has chosen the first page. */
    private boolean mIsStarting;

    private BrowseFrameLayout mRoot;
    private FrameLayout mPageFrame;
    private RailView mRail;
    private View mScrim;
    private View mHeader;
    private TextView mTitle;

    /** Section on screen, or the last one when a hub is on screen. */
    private BrowseSection mSection;
    /** Fragment on screen. */
    private Fragment mFragment;
    /** Fragment of the current section. Another one than mFragment while a message is on screen. */
    private Fragment mSectionFragment;
    /** Hub on screen, if any. The updates of the presenter are for the section that it hides. */
    private Page mHub;
    /** Place of the first row when the page is not scrolled. */
    private int mFirstRowTop;
    private boolean mFocusOnContent;
    private boolean mIsRailOpen;

    private final ViewTreeObserver.OnGlobalFocusChangeListener mFocusListener = (oldFocus, newFocus) -> onFocusMoved();
    private final ViewTreeObserver.OnPreDrawListener mPreDrawListener = () -> {
        moveHeader();
        return true;
    };

    // ------------------------------------------------------------------ life cycle

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(null); // same as upstream: the pages are created again by the presenter

        mCrashRestorer = new CrashRestorer(requireContext(), savedInstanceState);
        mIsCreated = true;
        mPresenter = BrowsePresenter.instance(requireContext());
        mPresenter.setView(this);
        mProgress = new ProgressBarManager();
        mFactory = new BrowseSectionFragmentFactory(row -> onSectionFragmentReady());
        mHomeRows = new HomeRows(requireContext(), group -> mFactory.updateCurrentFragment(group));
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        mRoot = (BrowseFrameLayout) inflater.inflate(R.layout.cirrus_browse, container, false);
        mPageFrame = mRoot.findViewById(R.id.cirrus_page);
        mRail = mRoot.findViewById(R.id.cirrus_rail);
        mScrim = mRoot.findViewById(R.id.cirrus_scrim);
        mHeader = mRoot.findViewById(R.id.cirrus_header);
        mTitle = mRoot.findViewById(R.id.cirrus_title);

        mRail.setListener(this);
        mRoot.setOnFocusSearchListener(this::onFocusSearch);
        mProgress.setRootView(mRoot);

        return mRoot;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mRoot.getViewTreeObserver().addOnGlobalFocusChangeListener(mFocusListener);
        mRoot.getViewTreeObserver().addOnPreDrawListener(mPreDrawListener);

        mIsStarting = true;
        mPresenter.onViewInitialized();
        mIsStarting = false;

        // Restore state after crash
        mCrashRestorer.restoreHeader((index, video) -> {
            selectSection(index, true);
            selectSectionItem(video);
        });
        mCrashRestorer.restorePlayback();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Called when the activity is paused
        mCrashRestorer.persistHeaderIndex(outState, mSections.indexOf(mSection));
        mCrashRestorer.persistVideo(outState, mPresenter.getCurrentVideo());
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsCreated) {
            mPresenter.onViewResumed();
        }

        mIsCreated = false;
        updateAccount();
    }

    @Override
    public void onPause() {
        super.onPause();

        if (!mIsCreated) {
            mPresenter.onViewPaused();
        }
    }

    @Override
    public void onDestroyView() {
        mRoot.getViewTreeObserver().removeOnGlobalFocusChangeListener(mFocusListener);
        mRoot.getViewTreeObserver().removeOnPreDrawListener(mPreDrawListener);
        mFactory.cleanup();
        mHomeRows.stop();

        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mPresenter.onViewDestroyed();
    }

    // ------------------------------------------------------------------ rail

    @Override
    public void onRailClicked(Page page) {
        switch (page) {
            case SEARCH:
                SearchPresenter.instance(getContext()).startSearch(null);
                break;
            case ACCOUNT:
                if (YouTubeServiceManager.instance().getSignInService().isSigned()) {
                    AccountSelectionPresenter.instance(getContext()).show(true);
                } else {
                    YTSignInPresenter.instance(getContext()).start();
                }
                break;
            case EXPLORE:
            case LIBRARY:
                openHub(page, true);
                break;
            default:
                openPage(page, true);
                break;
        }
    }

    @Override
    public boolean onRailLongClicked(Page page) {
        BrowseSection section = findSection(page);

        if (section == null || page.isHub()) {
            return false;
        }

        mPresenter.onSectionLongPressed(section.getId());
        return true;
    }

    private void openPage(Page page, boolean focusOnContent) {
        BrowseSection section = findSection(page);

        if (section != null) {
            showSection(section, focusOnContent);
        } else if (page == Page.HOME) {
            mPresenter.selectSection(MediaGroup.TYPE_HOME);
        } else if (page == Page.SUBSCRIPTIONS) { // hidden in the settings: the presenter shows it again
            mPresenter.selectSection(MediaGroup.TYPE_SUBSCRIPTIONS);
        } else if (page == Page.SETTINGS) {
            mPresenter.selectSection(MediaGroup.TYPE_SETTINGS);
        }
    }

    private BrowseSection findSection(Page page) {
        for (BrowseSection section : mSections) {
            if (Page.of(section) == page) {
                return section;
            }
        }

        return null;
    }

    private void updateAccount() {
        if (mRail == null) {
            return;
        }

        Account account = YouTubeServiceManager.instance().getSignInService().getSelectedAccount();

        if (account == null || account.isEmpty()) {
            mRail.setAccount(null, null);
        } else {
            String name = account.getName();
            mRail.setAccount(name != null ? name : getString(R.string.cirrus_account), account.getAvatarImageUrl());
        }
    }

    // ------------------------------------------------------------------ hubs

    private void openHub(Page page, boolean focusOnContent) {
        if (mHub == page) {
            if (focusOnContent) {
                focusOnContent();
            }
            return;
        }

        int lastSectionId = mSection != null && Page.of(mSection) == page ? mSection.getId() : -1;

        HubFragment hub = new HubFragment();
        hub.setListener(this);
        hub.setSections(getSections(page));
        hub.setSelectedId(lastSectionId);

        mHub = page;
        mHomeRows.stop();
        showProgressBar(false);
        mRail.setCurrent(page);
        showFragment(hub, getString(page.titleRes), focusOnContent);
    }

    private List<BrowseSection> getSections(Page page) {
        List<BrowseSection> result = new ArrayList<>();
        for (BrowseSection section : mSections) {
            if (Page.of(section) == page) {
                result.add(section);
            }
        }
        return result;
    }

    private final Runnable mUpdateHub = () -> {
        if (mHub != null && mFragment instanceof HubFragment) {
            ((HubFragment) mFragment).setSections(getSections(mHub));
        }
    };

    private void updateHub() {
        mHandler.removeCallbacks(mUpdateHub);
        mHandler.post(mUpdateHub);
    }

    @Override
    public void onTileClicked(BrowseSection section) {
        showSection(section, true);
    }

    @Override
    public void onTileLongClicked(BrowseSection section) {
        mPresenter.onSectionLongPressed(section.getId());
    }

    // ------------------------------------------------------------------ pages

    private void showSection(BrowseSection section, boolean focusOnContent) {
        boolean isSame = mHub == null && section.equals(mSection) && mSectionFragment != null;

        mSection = section;
        mRail.setCurrent(Page.of(section));

        if (isSame) {
            // Same page again: load it again
            if (focusOnContent) {
                focusOnContent();
            }
            mPresenter.onSectionFocused(section.getId());
            return;
        }

        mHub = null;
        mHomeRows.stop();
        showProgressBar(false);

        // The factory calls onSectionFragmentReady when the fragment is in place
        Fragment fragment = mFactory.createFragment(new PageRow(new SectionHeaderItem(section)));
        mSectionFragment = section.getType() == BrowseSection.TYPE_SETTINGS_GRID ? new SettingsFragment() : fragment;
        showFragment(mSectionFragment, getTitle(section), focusOnContent);
    }

    private String getTitle(BrowseSection section) {
        // The home page starts with its rows
        return section.getId() == MediaGroup.TYPE_HOME ? "" : TileStyle.getTitle(requireContext(), section);
    }

    private void onSectionFragmentReady() {
        if (mHub == null && mSection != null) {
            mPresenter.onSectionFocused(mSection.getId());
        }
    }

    private void showFragment(Fragment fragment, String title, boolean focusOnContent) {
        if (!isAdded() || mFragment == fragment) {
            return;
        }

        mFocusOnContent = focusOnContent || (mPageFrame.hasFocus() && !mRail.hasFocus());
        if (mFocusOnContent) {
            // The frame holds the focus while the pages change, so the rail does not open in between
            mPageFrame.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            mPageFrame.requestFocus();
        }

        mFragment = fragment;
        mTitle.setText(title);

        getChildFragmentManager()
                .beginTransaction()
                .replace(R.id.cirrus_page, fragment)
                .runOnCommit(this::onFragmentShown)
                .commitAllowingStateLoss(); // FIX: "Can not perform this action after onSaveInstanceState"
    }

    private void onFragmentShown() {
        mPageFrame.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);

        if (mFragment instanceof BrowseSupportFragment.MainFragmentAdapterProvider) {
            BrowseSupportFragment.MainFragmentAdapter<?> adapter =
                    ((BrowseSupportFragment.MainFragmentAdapterProvider) mFragment).getMainFragmentAdapter();
            adapter.setExpand(true);
            adapter.setAlignment(getPageTop());
            adapter.setEntranceTransitionState(true);
        }

        if (mFocusOnContent) {
            mFocusOnContent = false;
            focusOnContent();
        }
    }

    private int getPageTop() {
        boolean isHome = mHub == null && mSection != null && mSection.getId() == MediaGroup.TYPE_HOME;
        return getResources().getDimensionPixelSize(isHome ? R.dimen.cirrus_home_top : R.dimen.cirrus_rows_top);
    }

    /** The title and the clock leave the screen with the top of the page. */
    private void moveHeader() {
        VerticalGridView grid = findGrid();
        float offset = 0;

        if (grid != null && grid.getChildCount() > 0) {
            RecyclerView.ViewHolder first = grid.findViewHolderForAdapterPosition(0);

            if (first == null) {
                offset = -mHeader.getHeight();
            } else {
                int top = first.itemView.getTop();
                if (grid.getSelectedPosition() <= 0 && grid.getScrollState() == RecyclerView.SCROLL_STATE_IDLE) {
                    mFirstRowTop = top; // at rest
                }
                offset = Math.max(-mHeader.getHeight(), Math.min(0, top - mFirstRowTop));
            }
        }

        if (mHeader.getTranslationY() != offset) {
            mHeader.setTranslationY(offset);
        }
    }

    private VerticalGridView findGrid() {
        if (mFragment instanceof RowsSupportFragment) {
            return ((RowsSupportFragment) mFragment).getVerticalGridView();
        } else if (mFragment instanceof GridFragment) {
            return ((GridFragment) mFragment).getBrowseGrid();
        } else if (mFragment instanceof HubFragment) {
            return ((HubFragment) mFragment).getGrid();
        } else if (mFragment instanceof SettingsFragment) {
            return ((SettingsFragment) mFragment).getGrid();
        }

        return null;
    }

    // ------------------------------------------------------------------ remote control

    private View onFocusSearch(View focused, int direction) {
        if (mRail.hasFocus()) {
            switch (direction) {
                case View.FOCUS_UP:
                case View.FOCUS_DOWN:
                    return mRail.findNext(focused, direction);
                case View.FOCUS_RIGHT:
                    return mPageFrame;
                default:
                    return focused;
            }
        }

        if (focused == mPageFrame) { // the page is still empty
            return direction == View.FOCUS_LEFT ? mRail.getEntry() : focused;
        }

        View next = FocusFinder.getInstance().findNextFocus(mPageFrame, focused, direction);

        if (next != null && next != mPageFrame && (!isHorizontal(direction) || isOnSameLine(focused, next))) {
            return next;
        }

        return direction == View.FOCUS_LEFT ? mRail.getEntry() : focused;
    }

    private static boolean isHorizontal(int direction) {
        return direction == View.FOCUS_LEFT || direction == View.FOCUS_RIGHT;
    }

    /** Left and right never jump to another row, even if one of its cards sticks out. */
    private boolean isOnSameLine(View focused, View next) {
        Rect from = new Rect(0, 0, focused.getWidth(), focused.getHeight());
        Rect to = new Rect(0, 0, next.getWidth(), next.getHeight());
        mPageFrame.offsetDescendantRectToMyCoords(focused, from);
        mPageFrame.offsetDescendantRectToMyCoords(next, to);
        return from.top < to.bottom && to.top < from.bottom;
    }

    private void onFocusMoved() {
        boolean isOpen = mRail.hasFocus();

        if (isOpen == mIsRailOpen) {
            return;
        }

        mIsRailOpen = isOpen;
        mRail.setOpen(isOpen);
        mScrim.animate().alpha(isOpen ? 1 : 0).setDuration(SCRIM_MS).start();
    }

    /** @return false when the activity has to close */
    boolean onBackPressed() {
        if (mRoot == null || mSection == null && mHub == null) {
            return false;
        }

        Page page = mHub != null ? mHub : Page.of(mSection);

        if (mFragment instanceof SettingsFragment && ((SettingsFragment) mFragment).onBackPressed()) {
            return true;
        }

        if (!mRail.hasFocus()) {
            if (mHub == null && page.isHub()) {
                openHub(page, true);
            } else {
                mRail.getEntry().requestFocus();
            }
            return true;
        }

        if (page != Page.HOME) {
            openPage(Page.HOME, false);
            mRail.getItem(Page.HOME).requestFocus();
            return true;
        }

        return false;
    }

    // ------------------------------------------------------------------ BrowseView

    @Override
    public void addSection(int index, BrowseSection section) {
        if (section == null) {
            return;
        }

        mSections.remove(section);
        if (index < 0 || index > mSections.size()) {
            mSections.add(section);
        } else {
            mSections.add(index, section);
        }
        updateHub();
    }

    @Override
    public void removeSection(BrowseSection section) {
        if (mSections.remove(section)) {
            updateHub();
        }
    }

    @Override
    public void removeAllSections() {
        mSections.clear();
        updateHub();
        updateAccount(); // the profile may have changed
    }

    @Override
    public void selectSection(int index, boolean focusOnContent) {
        if (index < 0 || mSections.isEmpty()) {
            return;
        }

        BrowseSection section = mSections.get(Math.min(index, mSections.size() - 1));

        if (mHub != null && !focusOnContent) {
            return; // the presenter only refreshed the list of the sections
        }

        if (mIsStarting && section.getId() == MediaGroup.TYPE_MUSIC && findSection(Page.HOME) != null
                && !YouTubeServiceManager.instance().getSignInService().isSigned()) {
            // First start. Upstream opens the music, because the home page is empty without an account.
            // Ours has a word of welcome and the button to sign in.
            section = findSection(Page.HOME);
        }

        if (!mSections.contains(mSection)) {
            mSection = null; // hidden or unpinned in the meantime
        }

        if (section.equals(mSection) && mHub == null && mFactory.getCurrentFragment() == null) {
            mSection = null;
        }

        showSection(section, focusOnContent);
    }

    @Override
    public void updateSection(VideoGroup group) {
        if (mHub != null || group == null || mSection == null) {
            return;
        }

        restoreSectionFragment();

        if (mSection.getId() == MediaGroup.TYPE_HOME) {
            mHomeRows.update(group);
        } else {
            mFactory.updateCurrentFragment(group);
        }
    }

    @Override
    public void updateSection(SettingsGroup group) {
        if (mHub != null) {
            return;
        }

        restoreSectionFragment();

        if (mSectionFragment instanceof SettingsFragment) {
            ((SettingsFragment) mSectionFragment).update(group);
        }
    }

    /** Back to the page after a message. */
    private void restoreSectionFragment() {
        if (mSectionFragment != null && mFragment != mSectionFragment) {
            showFragment(mSectionFragment, getTitle(mSection), false);
        }
    }

    @Override
    public void clearSection(BrowseSection section) {
        if (mHub == null) {
            mFactory.clearCurrentFragment();
        }
    }

    @Override
    public void selectSectionItem(int index) {
        if (index >= 0) {
            mFactory.setCurrentFragmentItemIndex(index);
        }
    }

    @Override
    public void selectSectionItem(Video item) {
        if (item != null) {
            mFactory.selectCurrentFragmentItem(item);
        }
    }

    @Override
    public void showError(ErrorFragmentData data) {
        if (mHub != null || mSection == null) {
            return;
        }

        if (mSection.getId() == MediaGroup.TYPE_HOME && !isEmpty()) {
            return; // our rows are there, only those of YouTube are missing
        }

        boolean isWelcome = mSection.getId() == MediaGroup.TYPE_HOME && data instanceof SignInError;
        showFragment(MessageFragment.create(data, isWelcome, () -> mPresenter.refresh()), getTitle(mSection), false);
    }

    @Override
    public void showProgressBar(boolean show) {
        // Essential. Need to run on the main thread.
        mHandler.post(() -> {
            if (show && mHub == null) {
                mProgress.show();
            } else {
                mProgress.hide();
            }
        });
    }

    @Override
    public boolean isProgressBarShowing() {
        return mProgress.isShowing();
    }

    @Override
    public void focusOnContent() {
        if (mPageFrame == null || !Utils.checkActivity(getActivity())) {
            return;
        }

        View page = mFragment != null ? mFragment.getView() : null;
        if (page == null || !page.requestFocus()) {
            mPageFrame.requestFocus();
        }
    }

    @Override
    public boolean isEmpty() {
        return mFactory.isEmpty() && !mHomeRows.hasWaiting();
    }

    @Override
    public void updateBadge() {
        // No logo in the page
    }
}
