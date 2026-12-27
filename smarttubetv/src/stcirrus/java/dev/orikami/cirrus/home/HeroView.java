package dev.orikami.cirrus.home;

import android.content.Context;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import dev.orikami.cirrus.ui.Pictures;
import dev.orikami.cirrus.ui.Ui;

/**
 * Showcase of the home page: the chosen video, large, above the rows. It changes only when the focus rests on a video.
 * Nothing plays by itself, unless the previews are on in the settings.
 */
public class HeroView extends FrameLayout implements HomePage.Listener, Ui.Themed {
    private static final int REST_MS = 300;
    private static final int TEXT_MS = 160;
    private static final int PICTURE_WIDTH_DP = 660;
    private static final int TEXT_WIDTH_DP = 480;
    /** Between the texts and the title of the first row. */
    private static final int TEXT_BOTTOM_DP = 74;

    private final HeroPicture mPicture;
    private final HeroPreview mPreview;
    private final LinearLayout mTexts;
    private final TextView mLabel;
    private final TextView mTitle;
    private final TextView mSubtitle;
    private final Runnable mShow = this::showNext;
    private Video mVideo;
    private Video mNext;
    private String mNextRow;

    public HeroView(Context context, AttributeSet attrs) {
        super(context, attrs);

        mPicture = new HeroPicture(context);
        addView(mPicture, new LayoutParams(Ui.dp(context, PICTURE_WIDTH_DP), LayoutParams.MATCH_PARENT, Gravity.END));

        mPreview = new HeroPreview(context);
        addView(mPreview, new LayoutParams(Ui.dp(context, PICTURE_WIDTH_DP), LayoutParams.MATCH_PARENT, Gravity.END));

        mTexts = new LinearLayout(context);
        mTexts.setOrientation(LinearLayout.VERTICAL);
        LayoutParams params = new LayoutParams(Ui.dp(context, TEXT_WIDTH_DP), LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        int overhang = Ui.dp(context, 3); // some letters start a little before their line
        params.leftMargin = getResources().getDimensionPixelSize(R.dimen.cirrus_content_start) - overhang;
        params.bottomMargin = Ui.dp(context, TEXT_BOTTOM_DP);
        addView(mTexts, params);

        mLabel = Ui.text(context, 13, Ui.SEMIBOLD, Ui.accent());
        mLabel.setEllipsize(TextUtils.TruncateAt.END);
        mLabel.setPadding(overhang, 0, 0, 0);
        mTexts.addView(mLabel);

        mTitle = Ui.text(context, 30, Ui.BOLD, Ui.label());
        mTitle.setLetterSpacing(-0.025f);
        mTitle.setMaxLines(2);
        mTitle.setEllipsize(TextUtils.TruncateAt.END);
        mTitle.setPadding(overhang, Ui.dp(context, 7), 0, Ui.dp(context, 9));
        mTexts.addView(mTitle);

        mSubtitle = Ui.text(context, 14.5f, Ui.MEDIUM, Ui.labelSoft());
        mSubtitle.setEllipsize(TextUtils.TruncateAt.END);
        mSubtitle.setPadding(overhang, 0, 0, 0);
        mTexts.addView(mSubtitle);

        clear();
    }

    /** The focus is on this video. It is shown if it stays there. */
    @Override
    public void onVideoSelected(Video video, String rowTitle) {
        removeCallbacks(mShow);
        mNext = video;
        mNextRow = rowTitle;

        if (mVideo == null) {
            showNext();
        } else if (mVideo != video) {
            mPreview.stop(false);
            postDelayed(mShow, REST_MS);
        } else {
            mPreview.play(video);
        }
    }

    @Override
    public void onVideoClicked() {
        mPreview.stop(true);
    }

    void setPaused(boolean isPaused) {
        mPreview.setPaused(isPaused);
    }

    void clear() {
        removeCallbacks(mShow);
        mVideo = null;
        mTexts.setVisibility(INVISIBLE);
        mPreview.stop(false);
        mPicture.clear();
    }

    private void showNext() {
        mVideo = mNext;

        mLabel.setText(getLabel(mVideo, mNextRow));
        mLabel.setVisibility(TextUtils.isEmpty(mLabel.getText()) ? GONE : VISIBLE);
        mTitle.setText(mVideo.getTitle());
        mSubtitle.setText(mVideo.getSecondTitle());
        mTexts.setVisibility(VISIBLE);
        mTexts.setAlpha(0);
        mTexts.animate().alpha(1).setDuration(TEXT_MS).start();

        mPicture.show(Pictures.getLarge(mVideo, MainUIData.instance(getContext()).getThumbQuality()), mVideo.getCardImageUrl());
        mPreview.play(mVideo);
    }

    /** « Continue watching · 4 min left », or the name of the row. */
    private String getLabel(Video video, String rowTitle) {
        int minutes = TimeLeft.getMinutes(video.badge, video.percentWatched);
        return minutes > 0 ? getResources().getString(R.string.cirrus_time_left, minutes) : rowTitle;
    }

    @Override
    public void onThemeChanged() {
        mLabel.setTextColor(Ui.accent());
    }

    @Override
    protected void onDetachedFromWindow() {
        clear();
        super.onDetachedFromWindow();
    }
}
