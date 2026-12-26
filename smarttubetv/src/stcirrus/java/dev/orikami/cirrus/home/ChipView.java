package dev.orikami.cirrus.home;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;

import dev.orikami.cirrus.ui.Ui;

/** A section in the strip: icon and name in a pill. Full accent when focused, tinted when its page is on screen. */
class ChipView extends LinearLayout implements StripView.Cell, Ui.Themed {
    static final int HEIGHT_DP = 40;
    private static final int ICON_DP = 18;
    private static final int MAX_TEXT_DP = 220;
    private static final float ZOOM = 1.05f;
    private static final int ZOOM_MS = 90;

    private final ImageView mIcon;
    private final TextView mTitle;
    private final GradientDrawable mPill;
    private boolean mIsCurrent;
    private boolean mHasPicture;

    ChipView(Context context) {
        super(context);

        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(Ui.dp(context, 14), 0, Ui.dp(context, 17), 0);
        mPill = Ui.shape(Ui.card(), Ui.dpf(context, HEIGHT_DP / 2f));
        setBackground(mPill);

        mIcon = new ImageView(context);
        LayoutParams iconParams = new LayoutParams(Ui.dp(context, ICON_DP), Ui.dp(context, ICON_DP));
        iconParams.rightMargin = Ui.dp(context, 9);
        addView(mIcon, iconParams);

        mTitle = Ui.text(context, 15, Ui.SEMIBOLD, Ui.label());
        mTitle.setMaxWidth(Ui.dp(context, MAX_TEXT_DP));
        mTitle.setEllipsize(TextUtils.TruncateAt.END);
        addView(mTitle);

        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(true);
        Ui.plainFocus(this);
        updateColors();
    }

    @Override
    public void bind(StripItem item) {
        String picture = item.section.getIconUrl(); // pinned channel or playlist
        int icon = Sections.getIcon(item.section.getId());
        mHasPicture = picture != null;
        mTitle.setText(item.title);
        setContentDescription(item.title);

        if (mHasPicture) {
            Glide.with(getContext().getApplicationContext())
                    .load(picture)
                    .apply(RequestOptions.circleCropTransform())
                    .error(icon)
                    .into(mIcon);
        } else {
            mIcon.setImageResource(icon);
        }

        updateColors();
    }

    @Override
    public void setCurrent(boolean current) {
        if (mIsCurrent != current) {
            mIsCurrent = current;
            updateColors();
        }
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        animate().scaleX(gainFocus ? ZOOM : 1).scaleY(gainFocus ? ZOOM : 1).setDuration(ZOOM_MS).start();
        updateColors();
    }

    @Override
    public void onThemeChanged() {
        updateColors();
    }

    private void updateColors() {
        boolean focused = isFocused();
        int icon = focused ? Ui.onAccent() : mIsCurrent ? Ui.accent() : Ui.secondary();
        mPill.setColor(focused ? Ui.accent() : mIsCurrent ? Ui.alpha(Ui.accent(), 0x40) : Ui.card());
        mTitle.setTextColor(focused ? Ui.onAccent() : mIsCurrent ? Ui.label() : Ui.labelSoft());
        mIcon.setImageTintList(mHasPicture ? null : ColorStateList.valueOf(icon));
    }
}
