package dev.orikami.cirrus.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import dev.orikami.cirrus.ui.CardBadge;
import dev.orikami.cirrus.ui.FocusRing;
import dev.orikami.cirrus.ui.Pictures;
import dev.orikami.cirrus.ui.RoundedFrame;
import dev.orikami.cirrus.ui.Ui;

/** Large card: the name of the video is on its picture, which gets darker at the bottom. */
class FeatureCard extends FrameLayout {
    private static final int WIDTH_DP = 388;
    private static final int HEIGHT_DP = 204;
    private static final int PADDING_DP = 17;

    private final FocusRing mRing;
    private final ImageView mPicture;
    private final TextView mTitle;
    private final TextView mSubtitle;
    private final CardBadge mBadge;
    private final int mWidth;
    private final int mHeight;

    FeatureCard(Context context) {
        super(context);

        float scale = MainUIData.instance(context).getVideoGridScale();
        mWidth = Ui.dp(context, WIDTH_DP * scale);
        mHeight = Ui.dp(context, HEIGHT_DP * scale);
        setLayoutParams(new ViewGroup.LayoutParams(mWidth, mHeight));
        mRing = new FocusRing(context, getResources().getDimension(R.dimen.cirrus_card_radius));

        RoundedFrame frame = new RoundedFrame(context);
        frame.setBackgroundColor(Ui.card());
        addView(frame, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        mPicture = new ImageView(context);
        mPicture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mPicture.setForeground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{Ui.alpha(Ui.bg(), 0xE6), Ui.alpha(Ui.bg(), 0x99), Ui.alpha(Ui.bg(), 0), Ui.alpha(Ui.bg(), 0)}));
        frame.addView(mPicture, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        int padding = Ui.dp(context, PADDING_DP);
        mSubtitle = Ui.text(context, 13, Ui.MEDIUM, Ui.labelSoft());
        mSubtitle.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams subtitleParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        subtitleParams.setMargins(padding, 0, padding + Ui.dp(context, 58), padding);
        frame.addView(mSubtitle, subtitleParams);

        mTitle = Ui.text(context, 18.5f, Ui.BOLD, Ui.WHITE);
        mTitle.setMaxLines(2);
        mTitle.setLetterSpacing(-0.01f);
        mTitle.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams titleParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        titleParams.setMargins(padding, 0, padding, padding + Ui.dp(context, 22));
        frame.addView(mTitle, titleParams);

        mBadge = new CardBadge(context);
        mBadge.setTextSize(11);
        mBadge.setTypeface(Ui.font(context, Ui.SEMIBOLD));
        mBadge.setTextColor(Ui.label());
        mBadge.setIncludeFontPadding(false);
        mBadge.setPadding(Ui.dp(context, 7), Ui.dp(context, 3), Ui.dp(context, 7), Ui.dp(context, 3));
        LayoutParams badgeParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
        badgeParams.setMargins(0, 0, Ui.dp(context, 10), Ui.dp(context, 14));
        frame.addView(mBadge, badgeParams);

        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(true);
        setWillNotDraw(false);
        Ui.plainFocus(this);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        FocusRing.unclipParents(this, 3);
    }

    void bind(Video video) {
        mTitle.setText(video.getTitle());
        mSubtitle.setText(video.getSecondTitle());
        setContentDescription(video.getTitle());

        String badge = video.isLive ? getContext().getString(R.string.badge_live) : video.badge;
        mBadge.setText(badge);
        mBadge.setVisibility(TextUtils.isEmpty(badge) ? GONE : VISIBLE);
        mBadge.setBackgroundColor(video.isLive || video.isUpcoming ? 0xFFE5343D : 0xFF000000);

        Glide.with(getContext().getApplicationContext())
                .load(Pictures.getLarge(video, MainUIData.instance(getContext()).getThumbQuality()))
                .override(mWidth, mHeight)
                .centerCrop()
                .error(Glide.with(getContext().getApplicationContext())
                        .load(video.getCardImageUrl()).override(mWidth, mHeight).centerCrop())
                .into(mPicture);
    }

    /** Lets the picture go when the card leaves the screen. */
    void clear() {
        Glide.with(getContext().getApplicationContext()).clear(mPicture);
    }

    /** Called by Leanback with the focus. */
    @Override
    public void dispatchSetSelected(boolean selected) {
        super.dispatchSetSelected(selected);
        invalidate();
    }

    @Override
    public void draw(Canvas canvas) {
        if (isSelected()) {
            mRing.drawGlow(canvas, getWidth(), getHeight());
        }

        super.draw(canvas);

        if (isSelected()) {
            mRing.drawLine(canvas, getWidth(), getHeight());
        }
    }
}
