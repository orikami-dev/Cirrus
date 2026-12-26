package dev.orikami.cirrus.link;

import android.app.Activity;
import android.app.Application;
import android.content.ContentProviderClient;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService.State;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Tells Atoll, the home screen with the same interface, which video to resume. Sent each time Cirrus leaves the
 * screen, and only to the real Atoll. The data stays on the TV.
 */
public class AtollLink implements Application.ActivityLifecycleCallbacks {
    private static final String TAG = AtollLink.class.getSimpleName();
    private static final String PACKAGE = "dev.orikami.atoll";
    private static final String AUTHORITY = "dev.orikami.atoll.reprise";
    private static final String CERTIFICATE = "96e803efad58a3342896add0a5e866fa9089b25a90ac57a31b41f42cb119fc6f";
    private static final String METHOD_VIDEO = "video";
    private static final String METHOD_CLEAR = "effacer";
    private static final String PREFS = "atoll";
    private static final String PREF_SENT = "sent";
    /** The player saves the position while it stops. */
    private static final long DELAY_MS = 1_000;
    private static final int IMAGE_WIDTH = 320;
    private static final int IMAGE_HEIGHT = 180;
    private static final int IMAGE_MAX_BYTES = 40_000;
    private static final long MIN_POSITION_MS = 10_000;
    private static final long MIN_REMAINING_MS = 30_000;

    private final Context mContext;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();
    private final Runnable mSync = this::sync;
    private int mStarted;

    public AtollLink(Context context) {
        mContext = context.getApplicationContext();
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        mStarted++;
        mHandler.removeCallbacks(mSync);
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
        mStarted = Math.max(0, mStarted - 1);

        if (mStarted == 0) {
            mHandler.removeCallbacks(mSync);
            mHandler.postDelayed(mSync, DELAY_MS);
        }
    }

    private void sync() {
        VideoStateService service = VideoStateService.instance(mContext);
        SharedPreferences prefs = mContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String sent = prefs.getString(PREF_SENT, null);

        boolean isHistoryEnabled = GeneralData.instance(mContext).getHistoryState() != GeneralData.HISTORY_DISABLED;
        State last = isHistoryEnabled ? findLast(service.getStates(), service.getSessionStartTimeMs()) : null;
        State state = last != null && isUnfinished(last) ? last : null;
        String key = state != null ? state.video.videoId + ":" + state.positionMs / 1_000 : null;

        if (state != null) {
            // Atoll has a button to remove the video: don't bring it back when nothing changed here
            if (key.equals(sent)) {
                return;
            }
        } else if (sent == null || (last == null && isHistoryEnabled && service.getByVideoId(sent.split(":")[0]) != null)) {
            return; // nothing to remove, or nothing watched since
        }

        mExecutor.execute(() -> {
            try {
                if (isAtoll() && send(state)) {
                    prefs.edit().putString(PREF_SENT, key).apply();
                }
            } catch (Exception e) {
                // Atoll is missing, older, or refuses: nothing to do
                Log.d(TAG, "Not sent to Atoll: %s", e.getMessage());
            }
        });
    }

    /**
     * The last video watched since the start of the app: for the older ones, nothing says if they were private.
     * The clips opened by Breeze don't count.
     */
    @Nullable
    static State findLast(List<State> states, long sessionStartMs) {
        for (int i = states.size() - 1; i >= 0; i--) {
            State state = states.get(i);
            Video video = state.video;

            if (state.timestamp <= sessionStartMs) {
                return null;
            }

            if (video != null && video.videoId != null && video.getTitleFull() != null && !video.finishOnEnded
                    && !video.isWatchedIncognito && !video.isLive && !video.isShorts) {
                return state;
            }
        }

        return null;
    }

    static boolean isUnfinished(State state) {
        return state.positionMs >= MIN_POSITION_MS
                && state.durationMs - state.positionMs >= Math.max(MIN_REMAINING_MS, state.durationMs / 20);
    }

    /** @param state the video to resume, or null to remove the one that Atoll has */
    private boolean send(@Nullable State state) throws RemoteException {
        Bundle extras = state != null ? toBundle(state) : null;
        ContentProviderClient client =
                mContext.getContentResolver().acquireUnstableContentProviderClient(Uri.parse("content://" + AUTHORITY));

        if (client == null) {
            return false;
        }

        try {
            Bundle result = client.call(state != null ? METHOD_VIDEO : METHOD_CLEAR, null, extras);
            return result != null && result.getBoolean("ok");
        } finally {
            client.release();
        }
    }

    /** What the user watches must not go to another app that would take the same name. */
    private boolean isAtoll() {
        if (Build.VERSION.SDK_INT < 28) {
            return false;
        }

        PackageManager manager = mContext.getPackageManager();
        ProviderInfo provider = manager.resolveContentProvider(AUTHORITY, 0);
        return provider != null && PACKAGE.equals(provider.packageName)
                && manager.hasSigningCertificate(PACKAGE, toBytes(CERTIFICATE), PackageManager.CERT_INPUT_SHA256);
    }

    private Bundle toBundle(State state) {
        Bundle extras = new Bundle();
        extras.putString("id", state.video.videoId);
        extras.putString("titre", state.video.getTitleFull());
        extras.putString("chaine", state.video.getAuthor());
        extras.putLong("position", state.positionMs);
        extras.putLong("duree", state.durationMs);
        extras.putLong("heure", state.timestamp);

        byte[] image = loadImage("https://i.ytimg.com/vi/" + state.video.videoId + "/mqdefault.jpg");
        if (image != null) {
            extras.putByteArray("image", image);
        }

        return extras;
    }

    @Nullable
    private byte[] loadImage(String url) {
        try {
            Bitmap bitmap = Glide.with(mContext).asBitmap().load(url).centerCrop()
                    .submit(IMAGE_WIDTH, IMAGE_HEIGHT).get(10, TimeUnit.SECONDS);

            for (int quality = 85; quality >= 40; quality -= 15) {
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output);
                if (output.size() <= IMAGE_MAX_BYTES) {
                    return output.toByteArray();
                }
            }
        } catch (Exception e) {
            Log.d(TAG, "No picture for Atoll: %s", e.getMessage());
        }

        return null;
    }

    private static byte[] toBytes(String hex) {
        byte[] result = new byte[hex.length() / 2];
        for (int i = 0; i < result.length; i++) {
            result[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return result;
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
    }
}
