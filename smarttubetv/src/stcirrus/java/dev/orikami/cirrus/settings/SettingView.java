package dev.orikami.cirrus.settings;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;

import dev.orikami.cirrus.ui.Ui;

/** Line of the settings. The lines of a group draw one card together; the focused one is lighter, with the accent around. */
final class SettingView extends LinearLayout {
    private static final int CARD_RADIUS_DP = 18;
    private static final int FOCUS_RADIUS_DP = 14;
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPath = new Path();
    private final RectF mBox = new RectF();
    private final View mDot;
    private final TextView mTitle;
    private final TextView mSummary;
    private final TextView mValue;
    private final CheckBox mSwitch;
    private final RadioButton mRadio;
    private final ImageView mArrow;
    private Setting mSetting;

    SettingView(Context context) {
        super(context);

        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.cirrus_line_height));
        int side = Ui.dp(context, 18);
        int vertical = Ui.dp(context, 8);
        setPadding(side, vertical, side, vertical);
        setWillNotDraw(false);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(true);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        Ui.plainFocus(this);

        mDot = new View(context);
        LayoutParams dotParams = new LayoutParams(Ui.dp(context, 18), Ui.dp(context, 18));
        dotParams.setMarginEnd(Ui.dp(context, 14));
        addView(mDot, dotParams);

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(VERTICAL);
        mTitle = Ui.text(context, 15, Ui.MEDIUM, Ui.label());
        texts.addView(mTitle);
        mSummary = Ui.text(context, 12.5f, Ui.REGULAR, Ui.secondary());
        mSummary.setMaxLines(2);
        mSummary.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams summaryParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = Ui.dp(context, 3);
        texts.addView(mSummary, summaryParams);
        addView(texts, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

        mValue = Ui.text(context, 13.5f, Ui.REGULAR, Ui.secondary());
        mValue.setEllipsize(TextUtils.TruncateAt.END);
        mValue.setMaxWidth(Ui.dp(context, 240));
        LayoutParams valueParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        valueParams.setMarginStart(Ui.dp(context, 16));
        addView(mValue, valueParams);

        mSwitch = new CheckBox(context);
        addButton(mSwitch, R.drawable.cirrus_toggle);
        mRadio = new RadioButton(context);
        addButton(mRadio, R.drawable.cirrus_radio);

        mArrow = new ImageView(context);
        mArrow.setImageResource(R.drawable.cirrus_ic_chevron);
        LayoutParams arrowParams = new LayoutParams(Ui.dp(context, 16), Ui.dp(context, 16));
        arrowParams.setMarginStart(Ui.dp(context, 8));
        arrowParams.setMarginEnd(Ui.dp(context, -4));
        addView(mArrow, arrowParams);
    }

    private void addButton(CompoundButton button, int drawableRes) {
        button.setButtonDrawable(drawableRes);
        button.setBackground(null);
        button.setFocusable(false);
        button.setClickable(false);
        LayoutParams params = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        params.setMarginStart(Ui.dp(getContext(), 14));
        addView(button, params);
    }

    void bind(Setting setting) {
        boolean isText = setting.mark == Setting.Mark.NONE;
        CharSequence value = setting.value != null ? setting.value.get() : null;

        mSetting = setting;
        mTitle.setText(setting.title);
        mTitle.setMaxLines(isText ? Integer.MAX_VALUE : 2);
        mTitle.setEllipsize(isText ? null : TextUtils.TruncateAt.END);
        mTitle.setTextColor(isText ? Ui.labelSoft() : Ui.label());
        mTitle.setLineSpacing(Ui.dpf(getContext(), isText ? 4 : 1), 1);
        setText(mSummary, setting.summary);
        setText(mValue, value);

        mDot.setVisibility(setting.dot != 0 ? VISIBLE : GONE);
        if (setting.dot != 0) {
            mDot.setBackground(Ui.shape(setting.dot, Ui.dpf(getContext(), 9)));
        }

        mSwitch.setVisibility(setting.mark == Setting.Mark.SWITCH ? VISIBLE : GONE);
        mRadio.setVisibility(setting.mark == Setting.Mark.RADIO ? VISIBLE : GONE);
        mArrow.setVisibility(setting.mark == Setting.Mark.ARROW ? VISIBLE : GONE);
        mSwitch.setChecked(setting.isOn());
        mRadio.setChecked(setting.isOn());

        StringBuilder description = new StringBuilder(setting.title);
        if (!TextUtils.isEmpty(value)) {
            description.append(", ").append(value);
        }
        setContentDescription(description);
        invalidate();
    }

    private static void setText(TextView view, CharSequence text) {
        view.setText(text);
        view.setVisibility(TextUtils.isEmpty(text) ? GONE : VISIBLE);
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mSetting == null) {
            return;
        }

        float radius = Ui.dpf(getContext(), CARD_RADIUS_DP);
        float top = mSetting.isFirst ? radius : 0;
        float bottom = mSetting.isLast ? radius : 0;
        mBox.set(0, 0, getWidth(), getHeight());
        mPath.rewind();
        mPath.addRoundRect(mBox, new float[]{top, top, top, top, bottom, bottom, bottom, bottom}, Path.Direction.CW);
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(Ui.card());
        canvas.drawPath(mPath, mPaint);

        if (isFocused()) {
            float line = Ui.dpf(getContext(), 2.5f);
            float focusRadius = Ui.dpf(getContext(), FOCUS_RADIUS_DP);
            mBox.inset(line / 2, line / 2);
            mPaint.setColor(Ui.fillHigh());
            canvas.drawRoundRect(mBox, focusRadius, focusRadius, mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(line);
            mPaint.setColor(Ui.accent());
            canvas.drawRoundRect(mBox, focusRadius, focusRadius, mPaint);
        } else if (!mSetting.isLast) {
            mPaint.setColor(Ui.separator());
            canvas.drawRect(getPaddingLeft(), getHeight() - 1, getWidth() - getPaddingRight(), getHeight(), mPaint);
        }
    }
}
