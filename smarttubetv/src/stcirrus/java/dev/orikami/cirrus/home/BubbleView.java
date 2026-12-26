package dev.orikami.cirrus.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.liskovsoft.smartyoutubetv2.tv.R;

import dev.orikami.cirrus.ui.Ui;

/** A round choice of the strip, with its name: a channel, with a dot when it has something new, or a section of the library. */
class BubbleView extends FrameLayout implements StripView.Cell, Ui.Themed {
    static final int PICTURE_DP = 52;
    private static final int ICON_DP = 26;
    private static final int WIDTH_DP = 84;
    /** The names of the sections are never cut. */
    private static final int MAX_WIDTH_DP = 120;
    private static final float ZOOM = 1.08f;
    private static final int ZOOM_MS = 90;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ImageView mPicture;
    private final GradientDrawable mCircle;
    private final TextView mName;
    private boolean mIsCurrent;
    private boolean mHasNew;

    BubbleView(Context context) {
        super(context);

        mPicture = new ImageView(context);
        mCircle = Ui.shape(Ui.fill(), Ui.dpf(context, PICTURE_DP / 2f));
        mPicture.setBackground(mCircle);
        addView(mPicture, new LayoutParams(Ui.dp(context, PICTURE_DP), Ui.dp(context, PICTURE_DP), Gravity.TOP | Gravity.CENTER_HORIZONTAL));

        mName = Ui.text(context, 13, Ui.SEMIBOLD, Ui.secondary());
        mName.setGravity(Gravity.CENTER_HORIZONTAL);
        mName.setEllipsize(TextUtils.TruncateAt.END);
        mName.setMinWidth(Ui.dp(context, WIDTH_DP));
        LayoutParams nameParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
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
        mName.setMaxWidth(Ui.dp(getContext(), item.isChannel() ? WIDTH_DP : MAX_WIDTH_DP));
        setContentDescription(item.title);
        mHasNew = item.isChannel() && item.channel.hasNewContent;

        String picture = item.isChannel() ? item.channel.getCardImageUrl() : item.section.getIconUrl(); // null: no picture of its own
        if (item.isChannel() || picture != null) {
            showPicture(picture, item.isChannel() ? R.drawable.cirrus_ic_account : Sections.getIcon(item.section.getId()));
        } else {
            showIcon(Sections.getIcon(item.section.getId()), Sections.getColor(item.section.getId()));
        }
        invalidate();
    }

    private void showPicture(String url, int fallback) {
        mCircle.setColor(Ui.fill());
        mPicture.setPadding(0, 0, 0, 0);
        Glide.with(getContext().getApplicationContext())
                .load(url)
                .apply(RequestOptions.circleCropTransform())
                .error(fallback)
                .into(mPicture);
    }

    private void showIcon(int icon, int color) {
        int padding = Ui.dp(getContext(), (PICTURE_DP - ICON_DP) / 2f);
        Glide.with(getContext().getApplicationContext()).clear(mPicture); // the cell may have been the one of a channel
        mCircle.setColor(color);
        mPicture.setPadding(padding, padding, padding, padding);
        mPicture.setImageResource(icon);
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
