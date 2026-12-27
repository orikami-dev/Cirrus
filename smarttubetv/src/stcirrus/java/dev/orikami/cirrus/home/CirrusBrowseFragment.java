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
import com.liskovsoft.smartyoutubetv2.common.app.presenters.service.SidebarService;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.VideoSection;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.MultiVideoGridFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.ShortsGridFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoGridFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoRowsFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.fragments.GridFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.ArrayList;
import java.util.List;

import dev.orikami.cirrus.settings.SettingsFragment;

/**
 * Home screen: the rail on the left, one page on the right, with a strip at the top when the page holds several
 * sections. Replaces BrowseFragment and answers the same presenter, so the sections, the content and the settings
 * stay those of SmartTube.
 */
public class CirrusBrowseFragment extends Fragment implements BrowseView, RailView.Listener, StripView.Listener {
    private static final int SCRIM_MS = 180;

    private final List<BrowseSection> mSections = new ArrayList<>();
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private BrowsePresenter mPresenter;
    private CrashRestorer mCrashRestorer;
    private ProgressBarManager mProgress;
    private HomeRows mHomeRows;
    private ChannelList mChannels;
    private boolean mIsCreated;
    /** Until the presenter has chosen the first page. */
    private boolean mIsStarting;

    private BrowseFrameLayout mRoot;
    private FrameLayout mPageFrame;
    private RailView mRail;
    private View mScrim;
    private View mHeader;
    private TextView mTitle;
    private StripView mStrip;
    private HeroView mHero;

    /** Section on screen. */
    private BrowseSection mSection;
    /** Channel on screen, in the section of the channels. */
    private Video mChannel;
    /** Where the user was in Explore. */
    private BrowseSection mLastExplored;
    /** Fragment on screen. */
    private Fragment mFragment;
    /** Fragment of the current section. Another one than mFragment while a message is on screen. */
    private Fragment mSectionFragment;
    /** The presenter has to fill the fragment as soon as it is there. */
    private boolean mIsPageLoading;
    private boolean mIsLoadExpected;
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
        mHomeRows = new HomeRows(requireContext(), this::updatePage);
        mChannels = new ChannelList(requireContext(), channels -> updateStrip());
        Sections.arrange(SidebarService.instance(requireContext()));
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        mRoot = (BrowseFrameLayout) inflater.inflate(R.layout.cirrus_browse, container, false);
        mPageFrame = mRoot.findViewById(R.id.cirrus_page);
        mRail = mRoot.findViewById(R.id.cirrus_rail);
        mScrim = mRoot.findViewById(R.id.cirrus_scrim);
        mHeader = mRoot.findViewById(R.id.cirrus_header);
        mTitle = mRoot.findViewById(R.id.cirrus_title);
        mStrip = mRoot.findViewById(R.id.cirrus_strip);
        mHero = mRoot.findViewById(R.id.cirrus_hero);

        mStrip.setListener(this);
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
        mHero.setPaused(false);

        if (!mIsCreated) {
            mPresenter.onViewResumed();
        }

        mIsCreated = false;
        updateAccount();
    }

    @Override
    public void onPause() {
        super.onPause();
        mHero.setPaused(true);

        if (!mIsCreated) {
            mPresenter.onViewPaused();
        }
    }

    @Override
    public void onDestroyView() {
        mRoot.getViewTreeObserver().removeOnGlobalFocusChangeListener(mFocusListener);
        mRoot.getViewTreeObserver().removeOnPreDrawListener(mPreDrawListener);
        mHandler.removeCallbacksAndMessages(null);
        mHomeRows.stop();
        mChannels.stop();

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
            default:
                openPage(page, true);
                break;
        }
    }

    @Override
    public boolean onRailLongClicked(Page page) {
        BrowseSection section = findSection(page);

        if (section == null || page.hasStrip()) { // the strip has the menus of its sections
            return false;
        }

        mPresenter.onSectionLongPressed(section.getId());
        return true;
    }

    private void openPage(Page page, boolean focusOnContent) {
        boolean isThere = mSection != null && Page.of(mSection) == page;
        BrowseSection section = isThere && mChannel == null ? mSection
                : page == Page.EXPLORE && mSections.contains(mLastExplored) ? mLastExplored
                : findSection(page);

        if (section != null) {
            showSection(section, focusOnContent);
        } else { // hidden in the settings: the presenter shows it again
            mPresenter.selectSection(page.getMainSection());
        }
    }

    /** First section of a page. */
    private BrowseSection findSection(Page page) {
        List<BrowseSection> sections = getSections(page);
        return sections.isEmpty() ? null : sections.get(0);
    }

    /** Sections of a page. The channels are not one of them, each of them has its place in the strip. */
    private List<BrowseSection> getSections(Page page) {
        List<BrowseSection> result = new ArrayList<>();
        for (BrowseSection section : mSections) {
            if (Page.of(section) == page && section.getId() != MediaGroup.TYPE_CHANNEL_UPLOADS) {
                result.add(section);
            }
        }
        return result;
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

    // ------------------------------------------------------------------ strip

    private final Runnable mUpdateStrip = this::updateStrip;

    private void updateStripLater() {
        mHandler.removeCallbacks(mUpdateStrip);
        mHandler.post(mUpdateStrip);
    }

    private void updateStrip() {
        Page page = mSection != null ? Page.of(mSection) : Page.HOME;
        mStrip.setVisibility(page.hasStrip() ? View.VISIBLE : View.GONE);
        mHeader.setVisibility(page.hasStrip() ? View.GONE : View.VISIBLE);

        if (!page.hasStrip()) {
            return;
        }

        List<StripItem> items = new ArrayList<>();
        for (BrowseSection section : getSections(page)) {
            items.add(StripItem.of(requireContext(), section));
        }

        BrowseSection channels = page == Page.LIBRARY ? findChannelSection() : null;
        if (channels != null) {
            for (Video channel : mChannels.get()) {
                items.add(StripItem.of(channel));
            }
            mChannels.load(channels);
        }

        mStrip.setItems(items);
        mStrip.setCurrent(mChannel != null ? StripItem.of(mChannel) : StripItem.of(requireContext(), mSection));
    }

    /** Null when the user has hidden the channels in the settings. */
    private BrowseSection findChannelSection() {
        for (BrowseSection section : mSections) {
            if (section.getId() == MediaGroup.TYPE_CHANNEL_UPLOADS) {
                return section;
            }
        }
        return null;
    }

    /** The channels to follow, when they come from elsewhere than their own request. */
    void showChannels(List<Video> channels) {
        mChannels.set(channels);
    }

    @Override
    public void onStripItemChosen(StripItem item) {
        openStripItem(item, false);
    }

    @Override
    public void onStripItemClicked(StripItem item) {
        openStripItem(item, true);
    }

    @Override
    public void onStripItemLongClicked(StripItem item) {
        if (item.isChannel()) {
            mPresenter.onVideoItemLongClicked(item.channel);
        } else {
            mPresenter.onSectionLongPressed(item.section.getId());
        }
    }

    private void openStripItem(StripItem item, boolean focusOnContent) {
        if (item.isChannel()) {
            showChannel(item.channel, focusOnContent);
        } else {
            showSection(item.section, focusOnContent);
        }
    }

    /** To the top of the page, with the focus on the choice that is on screen. */
    private void focusOnStrip() {
        VerticalGridView grid = findGrid();
        if (grid != null && grid.getSelectedPosition() > 0) {
            grid.setSelectedPosition(0);
        }
        mStrip.requestFocus();
    }

    private boolean hasStrip() {
        return mStrip.getVisibility() == View.VISIBLE;
    }

    // ------------------------------------------------------------------ pages

    private void showSection(BrowseSection section, boolean focusOnContent) {
        if (section.getId() == MediaGroup.TYPE_CHANNEL_UPLOADS && findSection(Page.LIBRARY) != null) {
            section = findSection(Page.LIBRARY); // the channels are in the strip
        }

        boolean isSame = mChannel == null && section.equals(mSection) && mSectionFragment != null;

        mSection = section;
        mChannel = null;
        if (Page.of(section) == Page.EXPLORE) {
            mLastExplored = section;
        }

        if (isSame) {
            // Same page again: load it again
            if (focusOnContent) {
                focusOnContent();
            }
            updateStrip();
            mPresenter.onSectionFocused(section.getId());
            return;
        }

        showPage(createPage(section), focusOnContent);
    }

    private void showChannel(Video channel, boolean focusOnContent) {
        BrowseSection section = findChannelSection();

        if (section == null) {
            return;
        }

        boolean isSame = channel.equals(mChannel);
        boolean canStay = mChannel != null && mFragment == mSectionFragment && mFragment instanceof VideoWall;

        mSection = section;
        mChannel = channel;

        if (canStay) {
            updateStrip();
            if (!isSame) {
                loadPage();
            }
            if (focusOnContent) {
                focusOnContent();
            }
            return;
        }

        showPage(new VideoWall(), focusOnContent);
    }

    private void showPage(Fragment fragment, boolean focusOnContent) {
        mHomeRows.stop();
        showProgressBar(false);
        mRail.setCurrent(Page.of(mSection));
        updateStrip();

        mSectionFragment = fragment;
        mIsLoadExpected = true;
        showFragment(fragment, getTitle(mSection), focusOnContent);
    }

    private Fragment createPage(BrowseSection section) {
        Page page = Page.of(section);

        switch (section.getType()) {
            case BrowseSection.TYPE_SETTINGS_GRID:
                return new SettingsFragment();
            case BrowseSection.TYPE_ERROR:
                return MessageFragment.create((ErrorFragmentData) section.getData(), false, () -> mPresenter.refresh());
            case BrowseSection.TYPE_SHORTS_GRID:
                return new ShortsGridFragment();
            case BrowseSection.TYPE_MULTI_GRID: // only when all the other sections of the library are hidden
                return new MultiVideoGridFragment();
            case BrowseSection.TYPE_ROW:
                if (page == Page.HOME) {
                    HomePage home = new HomePage();
                    home.setListener(mHero);
                    return home;
                }
                return page == Page.EXPLORE ? new ExploreRows() : new VideoRowsFragment();
            default:
                return page == Page.LIBRARY ? new VideoWall() : new VideoGridFragment();
        }
    }

    private void loadPage() {
        if (mSection == null) {
            return;
        }

        mIsPageLoading = true;

        if (mChannel != null) {
            mPresenter.onChannelFocused(mChannel);
            if (mChannel.hasNewContent) { // seen now
                mChannel.hasNewContent = false;
                mStrip.updateCells();
            }
        } else {
            mPresenter.onSectionFocused(mSection.getId());
        }
    }

    /** New content for the page of the current section. */
    private void updatePage(VideoGroup group) {
        if (mSectionFragment instanceof VideoSection) {
            ((VideoSection) mSectionFragment).update(group);
        }
    }

    private String getTitle(BrowseSection section) {
        // The home page starts with its rows
        return section.getId() == MediaGroup.TYPE_HOME ? "" : Sections.getTitle(requireContext(), section);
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

        VerticalGridView grid = findGrid();
        if (hasStrip() && mFragment instanceof GridFragment && grid != null) {
            int margin = getResources().getDimensionPixelSize(R.dimen.cirrus_page_top) - getResources().getDimensionPixelSize(R.dimen.cirrus_rows_top);
            grid.setPadding(grid.getPaddingLeft(), getPageTop() + margin, grid.getPaddingRight(), grid.getPaddingBottom());
        }

        updateHero();

        if (mFocusOnContent) {
            mFocusOnContent = false;
            focusOnContent();
        }

        if (mIsLoadExpected && mFragment == mSectionFragment) {
            mIsLoadExpected = false;
            loadPage();
        }
    }

    /** The rows of the home page disappear under the showcase when they go up. */
    private void updateHero() {
        boolean isShown = mFragment instanceof HomePage;
        mHero.setVisibility(isShown ? View.VISIBLE : View.GONE);
        if (!isShown) {
            mHero.clear();
        }

        int top = getResources().getDimensionPixelSize(R.dimen.cirrus_home_clip);
        mPageFrame.setClipBounds(isShown ? new Rect(0, top, Short.MAX_VALUE, Short.MAX_VALUE) : null);
    }

    private int getPageTop() {
        switch (mSection != null ? Page.of(mSection) : Page.HOME) {
            case HOME:
                return getResources().getDimensionPixelSize(R.dimen.cirrus_home_top);
            case EXPLORE:
                return getResources().getDimensionPixelSize(R.dimen.cirrus_explore_top);
            case LIBRARY:
                return getResources().getDimensionPixelSize(R.dimen.cirrus_library_top);
            default:
                return getResources().getDimensionPixelSize(R.dimen.cirrus_rows_top);
        }
    }

    /** The strip, or the title and the clock, leave the screen with the top of the page. */
    private void moveHeader() {
        if (mFragment instanceof HomePage) { // the showcase stays, and the clock with it
            mHeader.setTranslationY(0);
            return;
        }

        View header = hasStrip() ? mStrip : mHeader;
        int height = header.getBottom();
        VerticalGridView grid = findGrid();
        float offset = 0;

        if (grid != null && grid.getChildCount() > 0) {
            RecyclerView.ViewHolder first = grid.findViewHolderForAdapterPosition(0);

            if (first == null) {
                offset = -height;
            } else {
                int top = first.itemView.getTop();
                if (grid.getSelectedPosition() <= 0 && grid.getScrollState() == RecyclerView.SCROLL_STATE_IDLE) {
                    mFirstRowTop = top; // at rest
                }
                offset = Math.max(-height, Math.min(0, top - mFirstRowTop));
            }
        }

        if (header.getTranslationY() != offset) {
            header.setTranslationY(offset);
        }
    }

    private VerticalGridView findGrid() {
        if (mFragment instanceof RowsSupportFragment) {
            return ((RowsSupportFragment) mFragment).getVerticalGridView();
        } else if (mFragment instanceof GridFragment) {
            return ((GridFragment) mFragment).getBrowseGrid();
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

        if (mStrip.hasFocus()) {
            switch (direction) {
                case View.FOCUS_LEFT:
                    return mRail.getEntry();
                case View.FOCUS_DOWN:
                    mStrip.chooseNow();
                    View page = mFragment != null ? mFragment.getView() : null;
                    return page != null && page.hasFocusable() ? page : mPageFrame;
                default:
                    return focused;
            }
        }

        if (focused == mPageFrame) { // the page is still empty
            return direction == View.FOCUS_LEFT ? mRail.getEntry()
                    : direction == View.FOCUS_UP && hasStrip() ? mStrip : focused;
        }

        View next = FocusFinder.getInstance().findNextFocus(mPageFrame, focused, direction);

        if (next != null && next != mPageFrame && (!isHorizontal(direction) || isOnSameLine(focused, next))) {
            return next;
        }

        return direction == View.FOCUS_LEFT ? mRail.getEntry()
                : direction == View.FOCUS_UP && hasStrip() ? mStrip : focused;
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
        if (mRoot == null || mSection == null) {
            return false;
        }

        Page page = Page.of(mSection);

        if (mFragment instanceof SettingsFragment && ((SettingsFragment) mFragment).onBackPressed()) {
            return true;
        }

        if (!mRail.hasFocus()) {
            // Up to the strip first, then to its start when the user is among the channels
            if (hasStrip() && !mStrip.hasFocus()) {
                focusOnStrip();
            } else if (!hasStrip() || !mStrip.goToStart()) {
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
        updateStripLater();
    }

    @Override
    public void removeSection(BrowseSection section) {
        if (mSections.remove(section)) {
            updateStripLater();
        }
    }

    @Override
    public void removeAllSections() {
        mSections.clear();
        mChannels.clear();
        updateStripLater();
        updateAccount(); // the profile may have changed

        if (Sections.arrange(SidebarService.instance(getContext()))) { // first time for this profile
            mHandler.post(() -> mPresenter.updateSections());
        }
    }

    @Override
    public void selectSection(int index, boolean focusOnContent) {
        if (index < 0 || mSections.isEmpty()) {
            return;
        }

        BrowseSection section = mSections.get(Math.min(index, mSections.size() - 1));

        if (mIsStarting && section.getId() == MediaGroup.TYPE_MUSIC && findSection(Page.HOME) != null
                && !YouTubeServiceManager.instance().getSignInService().isSigned()) {
            // First start. Upstream opens the music, because the home page is empty without an account.
            // Ours has a word of welcome and the button to sign in.
            section = findSection(Page.HOME);
        }

        if (!focusOnContent && mChannel != null && section.getId() == MediaGroup.TYPE_CHANNEL_UPLOADS) {
            return; // the presenter only refreshed the list of the sections
        }

        if (!mSections.contains(mSection)) {
            mSection = null; // hidden or unpinned in the meantime
        }

        showSection(section, focusOnContent);
    }

    @Override
    public void updateSection(VideoGroup group) {
        if (group == null || mSection == null || removeChannels(group)
                || group.getSection() != null && !group.getSection().equals(mSection)) { // late answer
            return;
        }

        if (mChannel != null && group.getPosition() == 0) {
            // The presenter has loaded its whole section again: these are the channels, their videos come after
            if (!group.isEmpty()) {
                mChannels.set(group.getVideos());
                loadPage();
            }
            return;
        }

        restoreSectionFragment();

        if (mSection.getId() == MediaGroup.TYPE_HOME) {
            mHomeRows.update(group);
        } else {
            updatePage(group);
        }
    }

    /** The user has just left a channel, from the strip. */
    private boolean removeChannels(VideoGroup group) {
        if (group.getAction() != VideoGroup.ACTION_REMOVE || group.isEmpty() || !mChannels.get().contains(group.get(0))) {
            return false;
        }

        Video channel = group.get(0);
        mChannels.remove(channel);

        if (channel.equals(mChannel)) {
            openPage(Page.LIBRARY, false);
        }

        return true;
    }

    @Override
    public void updateSection(SettingsGroup group) {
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
        if (mSectionFragment instanceof VideoSection) {
            ((VideoSection) mSectionFragment).clear();
        }
    }

    @Override
    public void selectSectionItem(int index) {
        if (index >= 0 && mSectionFragment instanceof VideoSection) {
            ((VideoSection) mSectionFragment).setPosition(index);
        }
    }

    @Override
    public void selectSectionItem(Video item) {
        if (item != null && mSectionFragment instanceof VideoSection) {
            ((VideoSection) mSectionFragment).selectItem(item);
        }
    }

    @Override
    public void showError(ErrorFragmentData data) {
        if (mSection == null) {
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
            if (!show) {
                mIsPageLoading = false;
            }
            if (show && (mIsPageLoading || !hasVideos())) { // the end of a list loads without a ring over the videos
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
        return mSectionFragment instanceof VideoSection && !hasVideos() && !mHomeRows.hasWaiting();
    }

    private boolean hasVideos() {
        return mSectionFragment instanceof VideoSection && !((VideoSection) mSectionFragment).isEmpty();
    }

    @Override
    public void updateBadge() {
        // No logo in the page
    }
}
