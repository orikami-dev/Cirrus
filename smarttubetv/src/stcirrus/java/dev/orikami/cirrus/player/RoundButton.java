package dev.orikami.cirrus.player;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.PlaybackControlsRow.PlayPauseAction;
import androidx.leanback.widget.PlaybackControlsRow.SkipNextAction;
import androidx.leanback.widget.PlaybackControlsRow.SkipPreviousAction;

import com.liskovsoft.smartyoutubetv2.tv.R;

import dev.orikami.cirrus.ui.FocusRing;
import dev.orikami.cirrus.ui.Ui;

/**
 * Button of the player, as in Breeze: a light glass disc that turns white, grows and shows its name when focused.
 * Built from lb_control_button_secondary.xml, whose views are filled by ControlButtonPresenterSelector.
 */
public class RoundButton extends FrameLayout implements Ui.Accented {
    private static final int PLAY_DP = 54;
    private static final int SKIP_DP = 44;
    private static final int OTHER_DP = 40;
    private static final float ZOOM = 1.12f;

    private final Paint mDisc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mText = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final float mTextBaseline;
    private final float mTextWidth;
    private Face mFace;
    private ImageView mIcon;
    private boolean mIsFocused;
    private boolean mIsActive;

    public RoundButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        setClipChildren(false);

        mLine.setStyle(Paint.Style.STROKE);
        mText.setTypeface(Ui.font(context, Ui.BOLD));
        mText.setTextSize(Ui.dpf(context, 15));
        mText.setTextAlign(Paint.Align.CENTER);
        mText.setColor(Ui.WHITE);
        mTextBaseline = Ui.dpf(context, 8 + 15);
        mTextWidth = Ui.dpf(context, 320);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mFace = findViewById(R.id.button);
        mIcon = findViewById(R.id.icon);
        Ui.plainFocus(mFace);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        FocusRing.unclipParents(this, 6);
    }

    /** The presenter gives the action after its icon, each time one of them changes. */
    @Override
    public void setTag(Object tag) {
        super.setTag(tag);

        if (tag instanceof Action) {
            bind((Action) tag);
        }
    }

    /** Previous, play and next: a little apart from the others. */
    public boolean isTransport() {
        return isPlay() || getTag() instanceof SkipPreviousAction || getTag() instanceof SkipNextAction;
    }

    public boolean isPlay() {
        return getTag() instanceof PlayPauseAction;
    }

    private void bind(Action action) {
        int size = Ui.dp(getContext(), isPlay() ? PLAY_DP : isTransport() ? SKIP_DP : OTHER_DP);

        if (mFace.getLayoutParams().width != size) {
            mFace.setLayoutParams(new LayoutParams(size, size, Gravity.CENTER));
            mIcon.setLayoutParams(new LayoutParams(size / 2, size / 2, Gravity.CENTER));
        }

        int color = stateColor(action.getIcon());
        mIsActive = color == Ui.accent();
        mIcon.setAlpha(color == Color.GRAY ? 0.4f : 1);

        int icon = iconOf(action);
        if (icon != 0) {
            mIcon.setImageDrawable(ContextCompat.getDrawable(getContext(), icon));
        }

        update();
    }

    @Override
    public void childDrawableStateChanged(View child) {
        super.childDrawableStateChanged(child);

        if (mFace != null && mFace.isFocused() != mIsFocused) {
            mIsFocused = !mIsFocused;
            update();
        }
    }

    @Override
    public void onAccentChanged() {
        update();
    }

    private void update() {
        float zoom = mIsFocused ? ZOOM : 1;
        int color = mIsFocused ? (mIsActive ? Ui.accent() : Color.BLACK)
                : mIsActive ? ColorUtils.blendARGB(Ui.accent(), Ui.WHITE, 0.25f) : Ui.WHITE;
        mIcon.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        mIcon.setScaleX(zoom);
        mIcon.setScaleY(zoom);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float x = getWidth() / 2f;
        float y = getHeight() / 2f;
        float radius = mFace.getWidth() / 2f * (mIsFocused ? ZOOM : 1);

        mDisc.setColor(mIsFocused ? Ui.WHITE : Ui.alpha(Ui.WHITE, mIsActive ? 0x3D : 0x1F));
        canvas.drawCircle(x, y, radius, mDisc);

        if (!mIsFocused) {
            mLine.setStrokeWidth(Ui.dpf(getContext(), mIsActive ? 2 : 1));
            mLine.setColor(mIsActive ? Ui.alpha(Ui.accent(), 0xE6) : Ui.alpha(Ui.WHITE, 0x29));
            canvas.drawCircle(x, y, radius - mLine.getStrokeWidth() / 2, mLine);
            return;
        }

        CharSequence label = mFace.getLabel();
        if (label != null) {
            String text = TextUtils.ellipsize(label, mText, mTextWidth, TextUtils.TruncateAt.END).toString();
            canvas.drawText(text, x, getHeight() + mTextBaseline, mText);
        }
    }

    /** Icons of Breeze. The actions without one keep the icon of upstream. */
    static int iconOf(Action action) {
        if (action instanceof PlayPauseAction) {
            return ((PlayPauseAction) action).getIndex() == PlayPauseAction.INDEX_PAUSE
                    ? R.drawable.cirrus_player_pause : R.drawable.cirrus_player_play;
        } else if (action instanceof SkipPreviousAction) {
            return R.drawable.cirrus_player_prev;
        } else if (action instanceof SkipNextAction) {
            return R.drawable.cirrus_player_next;
        }

        long id = action.getId();
        return id == R.id.action_thumbs_up ? R.drawable.cirrus_player_like
                : id == R.id.action_thumbs_down ? R.drawable.cirrus_player_dislike
                : id == R.id.action_playlist_add ? R.drawable.cirrus_player_save
                : id == R.id.action_chat ? R.drawable.cirrus_player_comments
                : id == R.id.lb_control_closed_captioning ? R.drawable.cirrus_player_captions
                : id == R.id.lb_control_high_quality ? R.drawable.cirrus_player_quality
                : id == R.id.action_video_speed ? R.drawable.cirrus_player_rate
                : id == R.id.action_repeat ? R.drawable.cirrus_ic_queue
                : id == R.id.action_search ? R.drawable.cirrus_ic_search
                : id == R.id.action_channel ? R.drawable.cirrus_ic_account
                : id == R.id.action_subscribe ? R.drawable.cirrus_ic_bell
                : id == R.id.action_info ? R.drawable.cirrus_ic_info
                : id == R.id.cirrus_player_more ? R.drawable.cirrus_player_more : 0;
    }

    /**
     * Upstream only tells the state of an action by the color of its icon: white when off, colored when on,
     * dark when it can't be used.
     */
    private int stateColor(Drawable drawable) {
        Bitmap bitmap = drawable instanceof BitmapDrawable ? ((BitmapDrawable) drawable).getBitmap() : null;

        if (bitmap == null || bitmap.getConfig() == Bitmap.Config.ALPHA_8) {
            return Ui.WHITE;
        }

        int step = Math.max(1, bitmap.getWidth() / 16);
        for (int y = step / 2; y < bitmap.getHeight(); y += step) {
            for (int x = step / 2; x < bitmap.getWidth(); x += step) {
                int color = bitmap.getPixel(x, y);
                if (Color.alpha(color) < 0xC0) {
                    continue;
                }
                int max = Math.max(Color.red(color), Math.max(Color.green(color), Color.blue(color)));
                int min = Math.min(Color.red(color), Math.min(Color.green(color), Color.blue(color)));
                return max - min > 24 ? Ui.accent() : max < 0x80 ? Color.GRAY : Ui.WHITE;
            }
        }

        return Ui.WHITE;
    }

    /** The view that takes the focus and the clicks. */
    public static class Face extends View {
        private boolean mHasTooltip;

        public Face(Context context, AttributeSet attrs) {
            super(context, attrs);
        }

        /** Name shown under the button, unless the user turned the tooltips off. */
        CharSequence getLabel() {
            return mHasTooltip && !TextUtils.isEmpty(getContentDescription()) ? getContentDescription() : null;
        }

        /** Only set by the tooltips: the button shows its name itself, no popup is needed. */
        @Override
        public void setOnFocusChangeListener(OnFocusChangeListener listener) {
            mHasTooltip = listener != null;
            invalidateButton();
        }

        @Override
        public void setContentDescription(CharSequence contentDescription) {
            super.setContentDescription(contentDescription);
            invalidateButton();
        }

        private void invalidateButton() {
            if (getParent() instanceof View) {
                ((View) getParent()).invalidate();
            }
        }
    }
}
