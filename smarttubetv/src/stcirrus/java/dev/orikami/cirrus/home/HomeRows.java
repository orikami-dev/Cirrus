package dev.orikami.cirrus.home;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.reactivex.disposables.Disposable;

/**
 * The home page of Cirrus: « Continue watching » and « Subscriptions » first, then the rows of YouTube.
 * The rows of YouTube wait for ours for a short time, so that nothing jumps under the focus.
 */
class HomeRows {
    interface Output {
        void show(VideoGroup group);
    }

    private static final String TAG = HomeRows.class.getSimpleName();
    private static final int MAX_WAIT_MS = 2_500;
    private static final int MAX_RESUME = 14;
    private static final float MIN_PERCENT = 3;
    private static final float MAX_PERCENT = 95;

    private final Context mContext;
    private final Output mOutput;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mTimeout = this::release;
    private final List<VideoGroup> mWaiting = new ArrayList<>();
    private final Set<Integer> mPlaced = new HashSet<>();
    private VideoGroup mResume;
    private VideoGroup mSubscriptions;
    private boolean mResumeDone;
    private boolean mSubscriptionsDone;
    private boolean mReleased = true;
    private int mShown;
    private Disposable mResumeAction;
    private Disposable mSubscriptionsAction;

    HomeRows(Context context, Output output) {
        mContext = context.getApplicationContext();
        mOutput = output;
    }

    /** True when rows are ready but not shown yet: the page only looks empty. */
    boolean hasWaiting() {
        return !mWaiting.isEmpty() || (!mReleased && (mResume != null || mSubscriptions != null));
    }

    /** New content of the home page, from the presenter. */
    void update(VideoGroup group) {
        if (group.getAction() == VideoGroup.ACTION_REPLACE && group.getPosition() == -1) {
            // The page starts again
            stop();
            mOutput.show(group);
            start(group.getSection());
            return;
        }

        if (!mReleased) {
            mWaiting.add(group);
            return;
        }

        place(group);
    }

    void stop() {
        mHandler.removeCallbacks(mTimeout);
        RxHelper.disposeActions(mResumeAction, mSubscriptionsAction);
        mWaiting.clear();
        mPlaced.clear();
        mResume = null;
        mSubscriptions = null;
        mShown = 0;
        mReleased = true;
    }

    private void start(BrowseSection section) {
        mReleased = false;
        mResumeDone = false;
        mSubscriptionsDone = false;
        mHandler.postDelayed(mTimeout, MAX_WAIT_MS);

        if (!YouTubeServiceManager.instance().getSignInService().isSigned()) {
            setResume(findStarted(getLocalHistory()), section);
            onSubscriptionsDone(null);
            return;
        }

        ContentService service = YouTubeServiceManager.instance().getContentService();
        mResumeAction = RxHelper.execute(service.getHistoryObserve(),
                history -> setResume(findStarted(VideoGroup.from(history, section).getVideos()), section),
                error -> {
                    Log.e(TAG, "History isn't available: %s", error.getMessage());
                    setResume(findStarted(getLocalHistory()), section);
                });
        mSubscriptionsAction = RxHelper.execute(service.getSubscriptionsObserve(),
                subscriptions -> onSubscriptionsDone(createSubscriptions(subscriptions, section)),
                error -> {
                    Log.e(TAG, "Subscriptions aren't available: %s", error.getMessage());
                    onSubscriptionsDone(null);
                });
    }

    private List<Video> getLocalHistory() {
        List<Video> result = new ArrayList<>();
        for (VideoStateService.State state : VideoStateService.instance(mContext).getStates()) {
            if (state.video != null) {
                Video video = state.video.copy();
                video.sync(state);
                result.add(0, video); // the last watched first
            }
        }
        return result;
    }

    private static List<Video> findStarted(List<Video> videos) {
        List<Video> result = new ArrayList<>();
        for (Video video : videos) {
            if (video.videoId != null && !video.isLive && !video.isShorts
                    && video.percentWatched >= MIN_PERCENT && video.percentWatched <= MAX_PERCENT) {
                result.add(video);
            }
            if (result.size() == MAX_RESUME) {
                break;
            }
        }
        return result;
    }

    private void setResume(List<Video> videos, BrowseSection section) {
        if (mResumeDone) {
            return;
        }

        mResumeDone = true;

        if (!videos.isEmpty()) {
            VideoGroup group = VideoGroup.from(videos, section, 0);
            group.setId(group.hashCode());
            group.setTitle(mContext.getString(R.string.cirrus_continue_watching));
            mResume = group;
        }

        onRowReady();
    }

    private VideoGroup createSubscriptions(MediaGroup subscriptions, BrowseSection section) {
        VideoGroup group = VideoGroup.from(subscriptions, section, 0);
        group.setTitle(mContext.getString(R.string.cirrus_subscriptions));
        return group.isEmpty() ? null : group;
    }

    private void onSubscriptionsDone(VideoGroup group) {
        if (mSubscriptionsDone) {
            return;
        }

        mSubscriptionsDone = true;
        mSubscriptions = group;
        onRowReady();
    }

    private void onRowReady() {
        if (mReleased) { // too late to come first: added above the rows that are already there
            showOwnRows();
        } else if (mResumeDone && mSubscriptionsDone) {
            release();
        }
    }

    private void release() {
        mHandler.removeCallbacks(mTimeout);
        mReleased = true;
        showOwnRows();

        List<VideoGroup> waiting = new ArrayList<>(mWaiting);
        mWaiting.clear();
        for (VideoGroup group : waiting) {
            place(group);
        }
    }

    private void showOwnRows() {
        if (mResume != null && mPlaced.add(mResume.getId())) {
            mResume.setPosition(0);
            mShown++;
            mOutput.show(mResume);
        }

        if (mSubscriptions != null && mPlaced.add(mSubscriptions.getId())) {
            mSubscriptions.setPosition(mResume != null ? 1 : 0);
            mShown++;
            mOutput.show(mSubscriptions);
        }
    }

    private void place(VideoGroup group) {
        // The presenter counts the rows of YouTube from 0. A row that goes on keeps its place.
        if (group.getAction() == VideoGroup.ACTION_APPEND && group.getPosition() != -1 && mPlaced.add(group.getId())) {
            group.setPosition(group.getPosition() + mShown);
        }

        mOutput.show(group);
    }
}
