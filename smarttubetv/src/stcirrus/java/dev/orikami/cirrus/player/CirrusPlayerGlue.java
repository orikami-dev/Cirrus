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
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.TwoStateAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.other.VideoPlayerGlue;

import java.util.ArrayList;
import java.util.List;

import dev.orikami.cirrus.link.BreezeLink;
import dev.orikami.cirrus.settings.PlaybackModes;
import dev.orikami.cirrus.ui.Ui;

/**
 * Same actions as upstream, arranged as in Breeze: one row with previous, play, next and the useful ones,
 * the others in a panel opened by the last button.
 */
public class CirrusPlayerGlue extends VideoPlayerGlue {
    /** Order of the buttons after « next ». The user can still hide some of them in the settings. */
    private static final int[] IN_ROW = {
            R.id.action_thumbs_up, R.id.action_playlist_add, R.id.lb_control_closed_captioning};
    /** First lines of the panel, the other actions come after. */
    private static final int[] IN_PANEL = {
            R.id.lb_control_high_quality, R.id.action_video_speed, R.id.action_repeat, R.id.action_chat, R.id.action_channel,
            R.id.action_subscribe, R.id.action_thumbs_down, R.id.action_info, R.id.action_search};
    private static final int AVATAR_DP = 44;

    private final Action mMore;
    private final Drawable mNoAvatar;
    private final List<Action> mOthers = new ArrayList<>();
    private CustomTarget<Drawable> mAvatar;
    private String mQuality;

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

    /** The other actions, with their icon and their current value. */
    private void showOthers() {
        AppDialogPresenter dialog = AppDialogPresenter.instance(getContext());

        for (Action action : getOthers()) {
            append(dialog, getLabel(action), getValue(action), getIcon(action), () -> {
                if (action.getId() == R.id.action_repeat || action.getId() == R.id.action_video_speed) {
                    onActionLongClicked(action); // the whole list, a click only takes another value
                } else {
                    onActionClicked(action);
                }

                if (!hasPanel(action)) {
                    dialog.closeDialog();
                }
            });

            if (action.getId() == R.id.action_chat) {
                appendBreeze(dialog);
            }
        }

        dialog.showDialog(mMore.getLabel1());
    }

    private List<Action> getOthers() {
        List<Action> result = new ArrayList<>();
        for (int id : IN_PANEL) {
            Action action = find(id);
            if (action != null) {
                result.add(action);
            }
        }

        for (Action action : mOthers) {
            if (!result.contains(action)) {
                result.add(action);
            }
        }

        return result;
    }

    private void appendBreeze(AppDialogPresenter dialog) {
        Video video = PlaybackPresenter.instance(getContext()).getVideo();

        if (video != null && !video.isLive && BreezeLink.isInstalled(getContext())) {
            append(dialog, getContext().getString(R.string.cirrus_listen_in_breeze), null,
                    ContextCompat.getDrawable(getContext(), R.drawable.cirrus_ic_music), () -> {
                        pause();
                        dialog.closeDialog();
                        BreezeLink.listen(getContext(), video.videoId);
                    });
        }
    }

    private static void append(AppDialogPresenter dialog, CharSequence label, CharSequence value, Drawable icon, Runnable onClick) {
        dialog.appendSingleButton(UiOptionItem.from(label, value, option -> onClick.run(), false, icon));
    }

    /** These ones replace the content of the panel, BACK returns to the list. */
    private static boolean hasPanel(Action action) {
        long id = action.getId();
        return id == R.id.lb_control_high_quality || id == R.id.action_video_speed || id == R.id.action_chat
                || id == R.id.action_repeat || id == R.id.action_info || id == R.id.action_share
                || id == R.id.action_seek_interval || id == R.id.action_video_zoom || id == R.id.action_playback_queue;
    }

    /** The subscription says what the click does, not its state. */
    private CharSequence getLabel(Action action) {
        long id = action.getId();
        return id == R.id.action_subscribe
                ? string(isOn(action) ? R.string.unsubscribe_from_channel : R.string.subscribe_to_channel)
                : id == R.id.lb_control_high_quality ? string(R.string.cirrus_set_quality)
                : id == R.id.action_video_speed ? string(R.string.cirrus_set_speed)
                : id == R.id.action_repeat ? string(R.string.cirrus_set_next)
                : action.getLabel1();
    }

    private CharSequence getValue(Action action) {
        long id = action.getId();

        if (id == R.id.lb_control_high_quality) {
            return mQuality;
        } else if (id == R.id.action_video_speed) {
            PlaybackView player = PlaybackPresenter.instance(getContext()).getPlayer();
            float speed = player != null ? player.getSpeed() : 1;
            return Helpers.floatEquals(speed, 1) || speed <= 0 ? string(R.string.cirrus_set_speed_normal) : "x " + Helpers.formatFloat(speed);
        } else if (id == R.id.action_repeat) {
            return string(PlaybackModes.getName(PlayerData.instance(getContext()).getPlaybackMode()));
        }

        return id != R.id.action_subscribe && isOn(action) ? string(R.string.cirrus_player_on) : null;
    }

    private boolean isOn(Action action) {
        return action instanceof TwoStateAction && getButtonState((int) action.getId()) == PlayerUI.BUTTON_ON;
    }

    private Drawable getIcon(Action action) {
        int icon = RoundButton.iconOf(action);
        return icon != 0 ? ContextCompat.getDrawable(getContext(), icon) : action.getIcon();
    }

    private String string(int resId) {
        return getContext().getString(resId);
    }

    @Override
    public void setQualityInfo(String info) {
        super.setQualityInfo(info);
        mQuality = info;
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
