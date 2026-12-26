package dev.orikami.cirrus.home;

import android.content.Context;
import android.os.SystemClock;

import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.ArrayList;
import java.util.List;

import io.reactivex.Observable;
import io.reactivex.disposables.Disposable;

/** The channels the user follows, for the strip of the library. Asked again when they are more than some minutes old. */
class ChannelList {
    interface Output {
        void show(List<Video> channels);
    }

    private static final String TAG = ChannelList.class.getSimpleName();
    private static final long MAX_AGE_MS = 5 * 60_000;

    private final Context mContext;
    private final Output mOutput;
    private final List<Video> mChannels = new ArrayList<>();
    private long mLoadedMs = -1;
    private Disposable mAction;

    ChannelList(Context context, Output output) {
        mContext = context.getApplicationContext();
        mOutput = output;
    }

    /** The last ones known. */
    List<Video> get() {
        return mChannels;
    }

    void load(BrowseSection section) {
        if (RxHelper.isAnyActionRunning(mAction)
                || mLoadedMs != -1 && SystemClock.elapsedRealtime() - mLoadedMs < MAX_AGE_MS) {
            return;
        }

        mAction = RxHelper.execute(getObservable(),
                channels -> set(VideoGroup.from(channels, section, 0).getVideos()),
                error -> Log.e(TAG, "Channels aren't available: %s", error.getMessage()));
    }

    void set(List<Video> channels) {
        mLoadedMs = SystemClock.elapsedRealtime();
        mChannels.clear();
        if (channels != null) {
            for (Video channel : channels) {
                if (channel != null && channel.getTitle() != null) {
                    mChannels.add(channel);
                }
            }
        }
        mOutput.show(mChannels);
    }

    void remove(Video channel) {
        if (mChannels.remove(channel)) {
            mOutput.show(mChannels);
        }
    }

    /** Another account, for instance. */
    void clear() {
        stop();
        mChannels.clear();
        mLoadedMs = -1;
    }

    void stop() {
        RxHelper.disposeActions(mAction);
    }

    /** In the order chosen in the settings. Same as BrowsePresenter.updateChannelSorting(). */
    private Observable<MediaGroup> getObservable() {
        ContentService service = YouTubeServiceManager.instance().getContentService();

        switch (MainUIData.instance(mContext).getChannelCategorySorting()) {
            case MainUIData.CHANNEL_SORTING_DEFAULT:
                return service.getSubscribedChannelsObserve();
            case MainUIData.CHANNEL_SORTING_NAME:
            case MainUIData.CHANNEL_SORTING_NAME2:
                return service.getSubscribedChannelsByNameObserve();
            case MainUIData.CHANNEL_SORTING_LAST_VIEWED:
                return service.getSubscribedChannelsByLastViewedObserve();
            default:
                return service.getSubscribedChannelsByNewContentObserve();
        }
    }
}
