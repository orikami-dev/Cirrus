package dev.orikami.cirrus.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.tv.R;

import dev.orikami.cirrus.ui.FocusRing;
import dev.orikami.cirrus.ui.Ui;

/** Colored tile that opens a section: name at the bottom, icon at the top. Same size and focus as a video card. */
class HubTile extends FrameLayout {
    private static final int ICON_DP = 30;
    private static final int PADDING_DP = 14;
    private static final float ZOOM = 1.06f;
    private final FocusRing mRing;
    private final ImageView mIcon;
    private final TextView mTitle;

    HubTile(Context context) {
        super(context);

        mRing = new FocusRing(context, getResources().getDimension(R.dimen.cirrus_card_radius));
        int padding = Ui.dp(context, PADDING_DP);

        mIcon = new ImageView(context);
        LayoutParams iconParams = new LayoutParams(Ui.dp(context, ICON_DP), Ui.dp(context, ICON_DP), Gravity.TOP | Gravity.START);
        iconParams.setMargins(padding, padding, padding, 0);
        addView(mIcon, iconParams);

        mTitle = Ui.text(context, 16.5f, Ui.BOLD, Ui.WHITE);
        mTitle.setMaxLines(2);
        mTitle.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams titleParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        titleParams.setMargins(padding, 0, padding, padding);
        addView(mTitle, titleParams);

        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(true);
        setWillNotDraw(false);
        Ui.plainFocus(this);
    }

    void bind(BrowseSection section) {
        TileStyle style = TileStyle.of(section.getId());
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{style.from, style.to});
        background.setCornerRadius(getResources().getDimension(R.dimen.cirrus_card_radius));
        setBackground(background);
        mTitle.setText(TileStyle.getTitle(getContext(), section));
        setContentDescription(TileStyle.getTitle(getContext(), section));

        if (section.getIconUrl() != null) { // pinned channel or playlist
            Glide.with(getContext().getApplicationContext())
                    .load(section.getIconUrl())
                    .apply(RequestOptions.circleCropTransform())
                    .error(style.iconRes)
                    .into(mIcon);
        } else {
            mIcon.setImageResource(style.iconRes);
        }
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        animate().scaleX(gainFocus ? ZOOM : 1).scaleY(gainFocus ? ZOOM : 1).setDuration(150).start();
        invalidate();
    }

    @Override
    public void draw(Canvas canvas) {
        if (isFocused()) {
            mRing.drawGlow(canvas, getWidth(), getHeight());
        }

        super.draw(canvas);

        if (isFocused()) {
            mRing.drawLine(canvas, getWidth(), getHeight());
        }
    }
}
