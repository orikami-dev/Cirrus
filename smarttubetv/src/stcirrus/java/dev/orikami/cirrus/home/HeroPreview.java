package dev.orikami.cirrus.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.FrameLayout;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.embedplayer.EmbedPlayerView;

import dev.orikami.cirrus.ui.Ui;

/**
 * Plays the video of the showcase over its picture, when the previews are on in the settings. Same player and same
 * rhythm as in the cards of the other pages (ComplexImageView).
 */
class HeroPreview extends FrameLayout implements Ui.Themed {
    /** With the wait of the showcase, two seconds after the focus has come. */
    private static final int START_MS = 1_700;
    /** The player takes a moment to close: after the animations of the focus. */
    private static final int RELEASE_MS = 500;
    private static final int RETRY_MS = 1_000;

    private final Edges mEdges;
    private final Runnable mStart = this::start;
    private Video mVideo;
    private Player mPlayer;
    private boolean mIsPaused;

    HeroPreview(Context context) {
        super(context);
        mEdges = new Edges(context);
        mEdges.setVisibility(INVISIBLE);
        addView(mEdges, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    /** Starts in a moment. Nothing happens if this video already plays. */
    void play(Video video) {
        if (video == mVideo) {
            return;
        }

        stop(false);

        if (!mIsPaused && getType() != MainUIData.CARD_PREVIEW_DISABLED && video.videoId != null) {
            mVideo = video;
            postDelayed(mStart, START_MS);
        }
    }

    private int getType() {
        return MainUIData.instance(getContext()).getCardPreviewType();
    }

    private void start() {
        if (!hasWindowFocus()) { // under a window of the app or of the TV
            postDelayed(mStart, RETRY_MS);
            return;
        }

        mPlayer = new Player(getContext());
        mPlayer.setQuality(EmbedPlayerView.QUALITY_HIGH);
        mPlayer.setUseController(false);
        mPlayer.setMute(getType() == MainUIData.CARD_PREVIEW_MUTED);
        mPlayer.setBackgroundColor(Color.BLACK);
        addView(mPlayer, 0, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)); // under the edges
        mPlayer.openVideo(mVideo);
    }

    /** The picture is back at once. @param now also closes the player at once, for the one that comes on the whole screen */
    void stop(boolean now) {
        removeCallbacks(mStart);
        mVideo = null;

        if (mPlayer == null) {
            return;
        }

        Player player = mPlayer;
        mPlayer = null;
        mEdges.setVisibility(INVISIBLE);
        player.setAlpha(0);
        player.setMute(true);

        if (now) {
            release(player);
        } else {
            postDelayed(() -> release(player), RELEASE_MS);
        }
    }

    private void release(Player player) {
        player.finish();
        removeView(player);
    }

    /** Paused behind another screen. The focus of the window doesn't tell it: the volume panel of the TV takes it too. */
    void setPaused(boolean isPaused) {
        mIsPaused = isPaused;

        if (isPaused) {
            stop(true);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stop(true);
        super.onDetachedFromWindow();
    }

    @Override
    public void onThemeChanged() {
        mEdges.update();
    }

    /** Transparent until its first pictures are there. */
    private final class Player extends EmbedPlayerView {
        Player(Context context) {
            super(context);
        }

        @Override
        public void setAlpha(float alpha) {
            super.setAlpha(alpha);
            if (this == mPlayer) { // not from the constructor
                mEdges.setVisibility(alpha > 0 ? VISIBLE : INVISIBLE);
            }
        }
    }

    /** The picture has its edges in its bitmap, a video needs them over it. */
    private static final class Edges extends View {
        private Melt mMelt;

        Edges(Context context) {
            super(context);
        }

        @Override
        protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            update();
        }

        void update() {
            mMelt = getWidth() > 0 ? new Melt(getWidth(), getHeight(), Ui.bg()) : null;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (mMelt != null) {
                mMelt.draw(canvas);
            }
        }
    }
}
