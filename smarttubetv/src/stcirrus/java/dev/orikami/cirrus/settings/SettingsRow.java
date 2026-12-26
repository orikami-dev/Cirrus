package dev.orikami.cirrus.settings;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import dev.orikami.cirrus.ui.Ui;

/** Category of settings: colored icon and name. Filled with the accent when it has the focus, with a grey when its page is shown. */
class SettingsRow extends LinearLayout implements Ui.Themed {
    private static final int RADIUS_DP = 16;
    private static final float FOCUS_SCALE = 1.04f;
    private static final int FOCUS_MS = 120;
    private final ImageView mIcon;
    private final TextView mTitle;
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mBox = new RectF();
    private int mColor;
    private boolean mHasDot;

    SettingsRow(Context context) {
        super(context);

        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(Ui.dp(context, 12), 0, Ui.dp(context, 10), 0);
        setWillNotDraw(false);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(true);
        Ui.plainFocus(this);

        mIcon = new ImageView(context);
        int iconPadding = Ui.dp(context, 6);
        mIcon.setPadding(iconPadding, iconPadding, iconPadding, iconPadding);
        mIcon.setImageTintList(ColorStateList.valueOf(Ui.WHITE));
        addView(mIcon, new LayoutParams(Ui.dp(context, 32), Ui.dp(context, 32)));

        mTitle = Ui.text(context, 15, Ui.SEMIBOLD, Ui.label());
        mTitle.setSingleLine(true);
        mTitle.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams titleParams = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
        titleParams.leftMargin = Ui.dp(context, 13);
        addView(mTitle, titleParams);
    }

    void bind(SettingsCategory category, boolean hasDot) {
        mColor = category.color;
        mIcon.setImageResource(category.iconRes);
        mTitle.setText(category.titleRes);
        setContentDescription(mTitle.getText());
        mHasDot = hasDot;
        updateColors();
    }

    private void updateColors() {
        mIcon.setBackground(Ui.shape(isFocused() ? 0x40FFFFFF : mColor, Ui.dpf(getContext(), 9)));
        int color = isFocused() ? Ui.onAccent() : Ui.label();
        mTitle.setTextColor(color);
        mIcon.setImageTintList(ColorStateList.valueOf(isFocused() ? color : Ui.WHITE));
        invalidate();
    }

    @Override
    public void onThemeChanged() {
        updateColors();
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        // The end of a long name scrolls
        mTitle.setEllipsize(gainFocus ? TextUtils.TruncateAt.MARQUEE : TextUtils.TruncateAt.END);
        mTitle.setSelected(gainFocus);
        float scale = gainFocus ? FOCUS_SCALE : 1;
        animate().scaleX(scale).scaleY(scale).setDuration(FOCUS_MS).start();
        updateColors();
    }

    @Override
    public void setActivated(boolean activated) {
        super.setActivated(activated);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float dot = Ui.dpf(getContext(), 4);
        float end = getWidth() - dot * 4;

        if (isFocused() || isActivated()) {
            float radius = Ui.dpf(getContext(), RADIUS_DP);
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setColor(isFocused() ? Ui.accent() : Ui.fill());
            mBox.set(0, 0, getWidth(), getHeight());
            canvas.drawRoundRect(mBox, radius, radius, mPaint);
        }

        if (mHasDot) { // an update is waiting
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setColor(isFocused() ? Ui.onAccent() : Ui.accent());
            canvas.drawCircle(end, getHeight() / 2f, dot, mPaint);
        }
    }
}
