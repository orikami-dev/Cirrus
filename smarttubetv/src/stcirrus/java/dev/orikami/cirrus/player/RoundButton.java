package dev.orikami.cirrus.player;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.liskovsoft.smartyoutubetv2.tv.R;

import dev.orikami.cirrus.ui.FocusRing;
import dev.orikami.cirrus.ui.Glow;
import dev.orikami.cirrus.ui.Ui;

/**
 * Button of the player: a dark glass disc that turns white, grows and shows its name when focused.
 * Built from lb_control_button_secondary.xml, whose views are filled by ControlButtonPresenterSelector.
 */
public class RoundButton extends FrameLayout {
    private static final float ZOOM = 0.15f;
    private static final long DURATION_MS = 120;

    private final Paint mDisc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mText = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mBox = new RectF();
    private final Glow mGlow;
    private final int mAccent;
    private final float mBlur;
    private final float mTextGap;
    private final float mTextWidth;
    private final ValueAnimator mAnimator = new ValueAnimator();
    private Face mFace;
    private Icon mIcon;
    private boolean mIsFocused;
    private float mFocus; // from 0 to 1

    public RoundButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        setClipChildren(false);

        mAccent = Ui.accent(context);
        mGlow = new Glow(mAccent);
        mBlur = Ui.dpf(context, 13);
        mLine.setStyle(Paint.Style.STROKE);
        mLine.setStrokeWidth(Ui.dpf(context, 1));
        mText.setTypeface(Ui.font(context, Ui.SEMIBOLD));
        mText.setTextSize(Ui.dpf(context, 12.5f));
        mText.setTextAlign(Paint.Align.CENTER);
        mTextGap = Ui.dpf(context, 17);
        mTextWidth = Ui.dpf(context, 320);
        mAnimator.setDuration(DURATION_MS);
        mAnimator.addUpdateListener(animation -> setFocus((float) animation.getAnimatedValue()));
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

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        mAnimator.cancel();
        setFocus(mIsFocused ? 1 : 0);
    }

    @Override
    public void childDrawableStateChanged(View child) {
        super.childDrawableStateChanged(child);

        if (mFace != null && mFace.isFocused() != mIsFocused) {
            mIsFocused = !mIsFocused;
            mIcon.setOnWhite(mIsFocused);
            mAnimator.cancel();
            mAnimator.setFloatValues(mFocus, mIsFocused ? 1 : 0);
            mAnimator.start();
        }
    }

    private void setFocus(float focus) {
        mFocus = focus;
        mIcon.setScaleX(1 + ZOOM * focus);
        mIcon.setScaleY(1 + ZOOM * focus);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float x = getWidth() / 2f;
        float y = getHeight() / 2f;
        float radius = mFace.getWidth() / 2f * (1 + ZOOM * mFocus);

        if (mFocus > 0) {
            // The size of the halo doesn't follow the animation: it is computed only once
            float halo = mFace.getWidth() / 2f * (1 + ZOOM);
            mBox.set(x - halo, y - halo, x + halo, y + halo);
            mGlow.setColor(Ui.alpha(mAccent, Math.round(0xE0 * mFocus)));
            mGlow.draw(canvas, mBox, halo, mBlur);
        }

        mDisc.setColor(mIsFocused ? Ui.WHITE : Ui.alpha(Ui.FILL, 0xCC));
        canvas.drawCircle(x, y, radius, mDisc);

        if (!mIsFocused) {
            float inset = mLine.getStrokeWidth() / 2;
            mLine.setColor(0xFF4A4D57);
            canvas.drawCircle(x, y, radius - inset, mLine);
        }

        CharSequence label = mFace.getLabel();
        if (mIsFocused && label != null) {
            mText.setColor(Ui.alpha(Ui.WHITE, Math.round(0xFF * mFocus)));
            String text = TextUtils.ellipsize(label, mText, mTextWidth, TextUtils.TruncateAt.END).toString();
            canvas.drawText(text, x, getHeight() + (mFace.getWidth() / 2f * ZOOM) + mTextGap, mText);
        }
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

    /** White icons become dark on the white disc. The ones with a color (active state, channel) keep it. */
    public static class Icon extends ImageView {
        private boolean mIsOnWhite;

        public Icon(Context context, AttributeSet attrs) {
            super(context, attrs);
        }

        void setOnWhite(boolean isOnWhite) {
            mIsOnWhite = isOnWhite;
            updateTint();
        }

        @Override
        public void setImageDrawable(Drawable drawable) {
            super.setImageDrawable(drawable);
            updateTint();
        }

        private void updateTint() {
            if (mIsOnWhite && isGrey(getDrawable())) {
                setColorFilter(Ui.BG, PorterDuff.Mode.SRC_ATOP);
            } else {
                clearColorFilter();
            }
        }

        private static boolean isGrey(Drawable drawable) {
            Bitmap bitmap = drawable instanceof BitmapDrawable ? ((BitmapDrawable) drawable).getBitmap() : null;

            if (bitmap == null) {
                return false;
            }

            if (bitmap.getConfig() == Bitmap.Config.ALPHA_8) {
                return true;
            }

            int step = Math.max(1, bitmap.getWidth() / 16);
            for (int y = step / 2; y < bitmap.getHeight(); y += step) {
                for (int x = step / 2; x < bitmap.getWidth(); x += step) {
                    int color = bitmap.getPixel(x, y);
                    int max = Math.max(Color.red(color), Math.max(Color.green(color), Color.blue(color)));
                    int min = Math.min(Color.red(color), Math.min(Color.green(color), Color.blue(color)));
                    if (Color.alpha(color) > 0x40 && (max - min > 24 || min < 0x80)) {
                        return false;
                    }
                }
            }

            return true;
        }
    }
}
