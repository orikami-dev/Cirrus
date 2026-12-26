package dev.orikami.cirrus.update;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Application;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import com.liskovsoft.sharedutils.helpers.FileHelpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.tv.BuildConfig;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.util.concurrent.Executor;

import dev.orikami.cirrus.home.CirrusBrowseActivity;

/**
 * Updates of Cirrus, published on GitHub. Looks for one at most once a day, when the home screen comes, and offers it
 * there: never over a video. Nothing is downloaded before the user asks, and Android's installer has the last word.
 */
public final class Updates implements Application.ActivityLifecycleCallbacks {
    private static final String TAG = Updates.class.getSimpleName();
    private static final String FILE_NAME = "cirrus-update.apk";
    private static final String APK_TYPE = "application/vnd.android.package-archive";
    /** Left on the TV beside the APK. */
    private static final long SPARE_BYTES = 20L * 1024 * 1024;
    private static final long PROGRESS_MS = 200;
    @SuppressLint("StaticFieldLeak") // the application
    private static Updates sInstance;

    enum State {OFFER, DOWNLOADING, READY, FAILED, REFUSED, NO_SPACE}

    interface Listener {
        void onUpdateChanged();
    }

    interface Clock {
        long now();
    }

    @VisibleForTesting
    UpdateClient mClient = new UpdateClient(url -> (HttpURLConnection) url.openConnection());
    @VisibleForTesting
    Executor mBackground = RxHelper::runAsync;
    @VisibleForTesting
    Clock mClock = System::currentTimeMillis;
    @VisibleForTesting
    String mAbi = getAbi();
    private final Context mContext;
    private final UpdateStore mStore;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    /** Only one download writes in the file, even if the one before is slow to stop. */
    private final Object mFileLock = new Object();
    private Activity mActivity;
    private Listener mListener;
    private UpdateInfo mInfo;
    private State mState = State.OFFER;
    private long mDone;
    private boolean mIsChecking;
    /** The user waits for the answer. */
    private boolean mIsAsked;
    /** The current download: another number stops it. */
    private volatile int mDownload;

    private Updates(Context context) {
        mContext = context.getApplicationContext();
        mStore = new UpdateStore(mContext);
    }

    public static Updates instance(Context context) {
        if (sInstance == null) {
            sInstance = new Updates(context);
        }
        return sInstance;
    }

    /** The APK of the process, not of the processor: a 64-bit TV can run a 32-bit Android. */
    private static String getAbi() {
        String[] abis = Process.is64Bit() ? Build.SUPPORTED_64_BIT_ABIS : Build.SUPPORTED_32_BIT_ABIS;
        return abis.length > 0 ? abis[0] : "";
    }

    public boolean isAutomatic() {
        return mStore.isAutomatic();
    }

    public void setAutomatic(boolean automatic) {
        mStore.setAutomatic(automatic);
    }

    /** The version that the user can install, or null. */
    @Nullable
    public String getWaitingVersion() {
        UpdateInfo info = getPending();
        return info != null && !mStore.isIgnored(info) ? info.version : null;
    }

    @Nullable
    private UpdateInfo getPending() {
        return mStore.getPending(mAbi, BuildConfig.VERSION_NAME);
    }

    /** @param isAsked by the user, who then gets an answer in every case */
    public void check(boolean isAsked) {
        mIsAsked |= isAsked;
        if (mIsChecking) {
            return;
        }

        mIsChecking = true;
        mBackground.execute(() -> {
            UpdateInfo info = null;
            boolean isRead = false;
            try {
                String json = mClient.readCheck();
                info = UpdateInfo.parse(json, mAbi);
                isRead = json == null || info != null;
            } catch (IOException e) {
                Log.d(TAG, "Can't look for an update: %s", e.getMessage());
            }

            UpdateInfo found = info;
            boolean isDone = isRead;
            mHandler.post(() -> onChecked(found, isDone));
        });
    }

    private void onChecked(@Nullable UpdateInfo info, boolean isDone) {
        boolean isAsked = mIsAsked;
        mIsAsked = false;
        mIsChecking = false;

        if (isDone) {
            mStore.onChecked(mClock.now(), info);
        } else {
            mStore.onFailed(mClock.now());
        }

        if (!isAsked) {
            offer();
        } else if (!isDone) {
            MessageHelpers.showMessage(mContext, R.string.cirrus_update_check_failed);
        } else if (getPending() == null) {
            MessageHelpers.showMessage(mContext, R.string.cirrus_update_none);
        } else {
            show(getPending());
        }
    }

    /** On the home screen only, unless the user said later. */
    private void offer() {
        UpdateInfo info = getPending();
        if (mActivity instanceof CirrusBrowseActivity && info != null && mStore.shouldOffer(info, mClock.now())) {
            show(info);
        }
    }

    private void show(UpdateInfo info) {
        if (!(mActivity instanceof FragmentActivity)) {
            return;
        }

        FragmentManager manager = ((FragmentActivity) mActivity).getSupportFragmentManager();
        if (!manager.isStateSaved() && manager.findFragmentByTag(UpdateWindow.TAG) == null) {
            mInfo = info;
            mState = State.OFFER;
            new UpdateWindow().show(manager, UpdateWindow.TAG);
        }
    }

    void setListener(@Nullable Listener listener) {
        mListener = listener;
    }

    @Nullable
    UpdateInfo getInfo() {
        return mInfo;
    }

    State getState() {
        return mState;
    }

    /** Bytes received so far. */
    long getDone() {
        return mDone;
    }

    File getFile() {
        return new File(mContext.getCacheDir(), FILE_NAME); // the installer can read there: see provider_paths.xml
    }

    void download() {
        int download = ++mDownload;
        UpdateInfo info = mInfo;
        mDone = 0;
        setState(State.DOWNLOADING);

        mBackground.execute(() -> {
            State state = download(info, download);
            mHandler.post(() -> {
                if (download == mDownload) {
                    setState(state);
                    if (state == State.READY && mActivity != null) { // otherwise its button is there when the user comes back
                        install();
                    }
                }
            });
        });
    }

    private State download(UpdateInfo info, int download) {
        File file = getFile();
        long[] shownAt = {0};

        synchronized (mFileLock) {
            try {
                if (!UpdateClient.isDownloaded(info, file)) {
                    file.delete();
                    if (file.getParentFile().getUsableSpace() < info.size + SPARE_BYTES) {
                        return State.NO_SPACE;
                    }

                    mClient.download(info, file, done -> {
                        long now = System.nanoTime() / 1_000_000;
                        if (now - shownAt[0] >= PROGRESS_MS || done == info.size) {
                            shownAt[0] = now;
                            mHandler.post(() -> onProgress(download, done));
                        }
                        return download == mDownload;
                    });
                }

                if (ApkCheck.isUpdate(mContext, file)) {
                    return State.READY;
                }
                file.delete();
                return State.REFUSED;
            } catch (UpdateClient.RefusedException e) {
                Log.e(TAG, "Update refused: %s", e.getMessage());
                return State.REFUSED;
            } catch (IOException e) {
                Log.d(TAG, "Update not downloaded: %s", e.getMessage());
                return State.FAILED;
            }
        }
    }

    private void onProgress(int download, long done) {
        if (download == mDownload && mState == State.DOWNLOADING) {
            mDone = done;
            notifyListener();
        }
    }

    /** Android asks to confirm. The first time, it also asks to let Cirrus install apps. */
    void install() {
        Uri uri = FileHelpers.getFileUri(mContext, getFile());
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, APK_TYPE);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            mContext.startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            MessageHelpers.showMessage(mContext, R.string.cirrus_update_no_installer);
        }
    }

    /** The window is closed: it comes back tomorrow. */
    void later() {
        mDownload++;
        if (mInfo != null) {
            mStore.later(mInfo, mClock.now());
        }
    }

    void ignore() {
        if (mInfo != null) {
            mStore.ignore(mInfo);
        }
    }

    private void setState(State state) {
        mState = state;
        notifyListener();
    }

    private void notifyListener() {
        if (mListener != null) {
            mListener.onUpdateChanged();
        }
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        mActivity = activity;

        if (activity instanceof CirrusBrowseActivity) {
            mHandler.post(this::onHome); // once its fragments are resumed too
        }
    }

    private void onHome() {
        if (getPending() == null) {
            deleteOldFile();
        }
        offer();
        if (mStore.shouldCheck(mClock.now())) {
            check(false);
        }
    }

    /** The update is installed: its APK takes room for nothing. */
    private void deleteOldFile() {
        File file = getFile();
        if (file.exists()) {
            file.delete();
        }
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
        if (mActivity == activity) {
            mActivity = null;
        }
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
    }
}
