package dev.orikami.cirrus.player;

import android.content.Context;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.media.PlaybackGlueHost;
import androidx.leanback.media.PlayerAdapter;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.PlaybackControlsRow.PlayPauseAction;
import androidx.leanback.widget.PlaybackControlsRow.SkipNextAction;
import androidx.leanback.widget.PlaybackControlsRow.SkipPreviousAction;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.other.VideoPlayerGlue;

import java.util.ArrayList;
import java.util.List;

import dev.orikami.cirrus.link.BreezeLink;
import dev.orikami.cirrus.ui.Ui;

/**
 * Same actions as upstream, arranged as in Breeze: one row with previous, play, next and the useful ones,
 * the others in a panel opened by the last button.
 */
public class CirrusPlayerGlue extends VideoPlayerGlue {
    /** Order of the buttons after « next ». The user can still hide some of them in the settings. */
    private static final int[] IN_ROW = {
            R.id.action_thumbs_up, R.id.action_thumbs_down, R.id.action_playlist_add, R.id.action_chat,
            R.id.lb_control_closed_captioning, R.id.lb_control_high_quality, R.id.action_video_speed};
    private static final int AVATAR_DP = 44;

    private final Action mMore;
    private final Drawable mNoAvatar;
    private final List<Action> mOthers = new ArrayList<>();
    private CustomTarget<Drawable> mAvatar;

    public CirrusPlayerGlue(Context context, PlayerAdapter playerAdapter, OnActionClickedListener listener) {
        super(context, playerAdapter, listener);
        mMore = new Action(R.id.cirrus_player_more, context.getString(R.string.cirrus_player_more), null,
                ContextCompat.getDrawable(context, R.drawable.cirrus_player_more));
        mNoAvatar = ContextCompat.getDrawable(context, R.drawable.cirrus_player_avatar);
    }

    /** The row of the controls doesn't exist before. */
    @Override
    protected void onAttachedToHost(PlaybackGlueHost host) {
        super.onAttachedToHost(host);
        setArt(mNoAvatar);
    }

    @Override
    protected void onCreatePrimaryActions(ArrayObjectAdapter adapter) {
        ArrayObjectAdapter all = new ArrayObjectAdapter();
        super.onCreatePrimaryActions(all);
        super.onCreateSecondaryActions(all);

        mOthers.clear();
        for (int i = 0; i < all.size(); i++) {
            mOthers.add((Action) all.get(i));
        }

        move(find(SkipPreviousAction.class), adapter);
        move(find(PlayPauseAction.class), adapter);
        move(find(SkipNextAction.class), adapter);
        for (int id : IN_ROW) {
            move(find(id), adapter);
        }

        if (!mOthers.isEmpty()) {
            adapter.add(mMore);
        }
    }

    /** There is only one row. */
    @Override
    protected void onCreateSecondaryActions(ArrayObjectAdapter adapter) {
    }

    private void move(Action action, ArrayObjectAdapter adapter) {
        if (action != null) {
            mOthers.remove(action);
            adapter.add(action);
        }
    }

    private Action find(Class<? extends Action> type) {
        for (Action action : mOthers) {
            if (type.isInstance(action)) {
                return action;
            }
        }

        return null;
    }

    private Action find(int id) {
        for (Action action : mOthers) {
            if (action.getId() == id) {
                return action;
            }
        }

        return null;
    }

    @Override
    public void onActionClicked(Action action) {
        if (action == mMore) {
            showOthers();
        } else {
            super.onActionClicked(action);
        }
    }

    private void showOthers() {
        AppDialogPresenter dialog = AppDialogPresenter.instance(getContext());
        Video video = PlaybackPresenter.instance(getContext()).getVideo();

        if (video != null && !video.isLive && BreezeLink.isInstalled(getContext())) {
            dialog.appendSingleButton(UiOptionItem.from(getContext().getString(R.string.cirrus_listen_in_breeze), option -> {
                pause();
                dialog.closeDialog();
                BreezeLink.listen(getContext(), video.videoId);
            }));
        }

        for (Action action : mOthers) {
            dialog.appendSingleButton(UiOptionItem.from(getLabel(action), option -> {
                if (action.getId() == R.id.action_repeat) {
                    onActionLongClicked(action); // the list of the modes, a click only takes the next one
                } else {
                    onActionClicked(action);
                }

                if (!hasPanel(action)) {
                    dialog.closeDialog();
                }
            }));
        }

        dialog.showDialog(mMore.getLabel1());
    }

    /** These ones replace the content of the panel, BACK returns to the list. */
    private static boolean hasPanel(Action action) {
        long id = action.getId();
        return id == R.id.action_repeat || id == R.id.action_info || id == R.id.action_share
                || id == R.id.action_seek_interval || id == R.id.action_video_zoom || id == R.id.action_playback_queue;
    }

    /** The subscription says what the click does, not its state. */
    private CharSequence getLabel(Action action) {
        if (action.getId() == R.id.action_subscribe) {
            return getContext().getString(getButtonState(R.id.action_subscribe) == PlayerUI.BUTTON_ON
                    ? R.string.unsubscribe_from_channel : R.string.subscribe_to_channel);
        }

        return action.getLabel1();
    }

    /** The picture of the channel is beside the title. */
    @Override
    public void setChannelIcon(String iconUrl) {
        super.setChannelIcon(iconUrl);

        if (mAvatar != null) {
            Glide.with(getContext()).clear(mAvatar);
            mAvatar = null;
        }

        if (iconUrl == null) {
            setArt(mNoAvatar);
            return;
        }

        int size = Ui.dp(getContext(), AVATAR_DP);
        mAvatar = Glide.with(getContext()).load(iconUrl).circleCrop().into(new CustomTarget<Drawable>(size, size) {
            @Override
            public void onResourceReady(@NonNull Drawable resource, @Nullable Transition<? super Drawable> transition) {
                setArt(resource);
            }

            @Override
            public void onLoadCleared(@Nullable Drawable placeholder) {
                setArt(mNoAvatar);
            }
        });
    }
}
