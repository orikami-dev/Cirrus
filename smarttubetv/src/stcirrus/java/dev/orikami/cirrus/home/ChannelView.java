package dev.orikami.cirrus.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.liskovsoft.smartyoutubetv2.tv.R;

import dev.orikami.cirrus.ui.Ui;

/** A channel in the strip: its round picture, a dot when it has something new, and its name. */
class ChannelView extends FrameLayout implements StripView.Cell, Ui.Themed {
    static final int PICTURE_DP = 52;
    private static final int WIDTH_DP = 74;
    private static final float ZOOM = 1.08f;
    private static final int ZOOM_MS = 90;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ImageView mPicture;
    private final TextView mName;
    private boolean mIsCurrent;
    private boolean mHasNew;

    ChannelView(Context context) {
        super(context);

        mPicture = new ImageView(context);
        mPicture.setBackground(Ui.shape(Ui.fill(), Ui.dpf(context, PICTURE_DP / 2f)));
        addView(mPicture, new LayoutParams(Ui.dp(context, PICTURE_DP), Ui.dp(context, PICTURE_DP), Gravity.TOP | Gravity.CENTER_HORIZONTAL));

        mName = Ui.text(context, 11, Ui.SEMIBOLD, Ui.secondary());
        mName.setGravity(Gravity.CENTER_HORIZONTAL);
        mName.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams nameParams = new LayoutParams(Ui.dp(context, WIDTH_DP), LayoutParams.WRAP_CONTENT, Gravity.TOP);
        nameParams.topMargin = Ui.dp(context, PICTURE_DP + 8);
        addView(mName, nameParams);

        setClipChildren(false);
        setWillNotDraw(false);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(true);
        Ui.plainFocus(this);
    }

    @Override
    public void bind(StripItem item) {
        mName.setText(item.title);
        setContentDescription(item.title);
        mHasNew = item.channel.hasNewContent;
        Glide.with(getContext().getApplicationContext())
                .load(item.channel.getCardImageUrl())
                .apply(RequestOptions.circleCropTransform())
                .error(R.drawable.cirrus_ic_account)
                .into(mPicture);
        invalidate();
    }

    @Override
    public void setCurrent(boolean current) {
        if (mIsCurrent != current) {
            mIsCurrent = current;
            updateName();
            invalidate();
        }
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        // The picture grows, the names stay on one line
        mPicture.animate().scaleX(gainFocus ? ZOOM : 1).scaleY(gainFocus ? ZOOM : 1).setDuration(ZOOM_MS)
                .setUpdateListener(animation -> invalidate()).start();
        updateName();
        invalidate();
    }

    private void updateName() {
        mName.setTextColor(isFocused() || mIsCurrent ? Ui.label() : Ui.secondary());
    }

    @Override
    public void onThemeChanged() {
        invalidate();
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);

        float x = mPicture.getLeft() + mPicture.getWidth() / 2f;
        float y = mPicture.getTop() + mPicture.getHeight() / 2f;
        float radius = mPicture.getWidth() / 2f * mPicture.getScaleX();

        if (isFocused() || mIsCurrent) {
            float line = Ui.dpf(getContext(), isFocused() ? 3 : 2);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(line);
            mPaint.setColor(isFocused() ? Ui.WHITE : Ui.accent());
            canvas.drawCircle(x, y, radius + line / 2 + (isFocused() ? -1 : Ui.dpf(getContext(), 2)), mPaint);
        }

        if (mHasNew) {
            float offset = radius * 0.72f;
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setColor(Ui.bg());
            canvas.drawCircle(x + offset, y - offset, Ui.dpf(getContext(), 7), mPaint);
            mPaint.setColor(Ui.accent());
            canvas.drawCircle(x + offset, y - offset, Ui.dpf(getContext(), 4.5f), mPaint);
        }
    }
}
