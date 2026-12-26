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

import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;

import dev.orikami.cirrus.ui.Ui;

/** Category of settings: colored icon and name. Filled when it is the selected one, outlined when it has the focus. */
class SettingsRow extends LinearLayout {
    private static final int RADIUS_DP = 16;
    private final ImageView mIcon;
    private final TextView mTitle;
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mBox = new RectF();
    private final int mAccent;

    SettingsRow(Context context) {
        super(context);

        mAccent = Ui.accent(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(Ui.dp(context, 12), 0, Ui.dp(context, 10), 0);
        setWillNotDraw(false);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(true);
        Ui.plainFocus(this);

        mIcon = new ImageView(context);
        int iconPadding = Ui.dp(context, 6.5f);
        mIcon.setPadding(iconPadding, iconPadding, iconPadding, iconPadding);
        mIcon.setImageTintList(ColorStateList.valueOf(Ui.WHITE));
        addView(mIcon, new LayoutParams(Ui.dp(context, 34), Ui.dp(context, 34)));

        mTitle = Ui.text(context, 15.5f, Ui.SEMIBOLD, Ui.LABEL);
        mTitle.setSingleLine(true);
        mTitle.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams titleParams = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
        titleParams.leftMargin = Ui.dp(context, 13);
        addView(mTitle, titleParams);
    }

    void bind(SettingsItem item) {
        SettingsCategory category = SettingsCategory.of(item.imageResId);
        mIcon.setImageResource(category.iconRes);
        mIcon.setBackground(Ui.shape(category.color, Ui.dpf(getContext(), 10)));
        mTitle.setText(item.title);
        setContentDescription(item.title);
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        // The end of a long name scrolls
        mTitle.setEllipsize(gainFocus ? TextUtils.TruncateAt.MARQUEE : TextUtils.TruncateAt.END);
        mTitle.setSelected(gainFocus);
        invalidate();
    }

    @Override
    public void setActivated(boolean activated) {
        super.setActivated(activated);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!isFocused() && !isActivated()) {
            return;
        }

        float radius = Ui.dpf(getContext(), RADIUS_DP);
        float line = Ui.dpf(getContext(), 2.5f);
        mBox.set(line / 2, line / 2, getWidth() - line / 2, getHeight() - line / 2);
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(isFocused() ? Ui.FILL_HIGH : Ui.FILL);
        canvas.drawRoundRect(mBox, radius, radius, mPaint);

        if (isFocused()) {
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(line);
            mPaint.setColor(mAccent);
            canvas.drawRoundRect(mBox, radius, radius, mPaint);
        }
    }
}
