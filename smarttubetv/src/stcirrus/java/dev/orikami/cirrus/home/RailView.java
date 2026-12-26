package dev.orikami.cirrus.home;

import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.EnumMap;
import java.util.Map;

import dev.orikami.cirrus.ui.Ui;
import dev.orikami.cirrus.update.Updates;

/**
 * The glass rail on the left. It is always laid out at its open width and only draws less of it when it is closed:
 * opening it never measures the page again, so it stays smooth on a slow TV.
 */
public class RailView extends FrameLayout implements Ui.Themed {
    interface Listener {
        void onRailClicked(Page page);

        boolean onRailLongClicked(Page page);
    }

    private static final int ITEM_HEIGHT_DP = 46;
    private static final int ITEM_GAP_DP = 5;
    private static final int PADDING_DP = 10;
    private static final int TOP_DP = 15;
    private static final int ICON_DP = 22;
    private static final int DOT_DP = 4;
    private static final int OPEN_MS = 180;
    private static final int PILL_MS = 120;
    private static final TimeInterpolator EASE = new DecelerateInterpolator(1.6f);

    private final Map<Page, Item> mItems = new EnumMap<>(Page.class);
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGlass = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mBox = new RectF();
    private final int mClosedWidth;
    private Listener mListener;
    private Page mCurrent = Page.HOME;
    private float mOpen;
    private float mPillTop = -1;
    /** A version waits: dot on the settings. */
    private boolean mHasUpdate;
    private ValueAnimator mOpenAnimator;
    private ValueAnimator mPillAnimator;

    public RailView(Context context) {
        this(context, null);
    }

    public RailView(Context context, AttributeSet attrs) {
        super(context, attrs);

        mClosedWidth = getResources().getDimensionPixelSize(R.dimen.cirrus_rail_width);
        setWillNotDraw(false);

        int top = Ui.dp(context, TOP_DP);
        int step = Ui.dp(context, ITEM_HEIGHT_DP + ITEM_GAP_DP);
        for (Page page : new Page[]{Page.HOME, Page.EXPLORE, Page.LIBRARY, Page.HISTORY, Page.SEARCH}) {
            addItem(page, Gravity.TOP, top);
            top += step;
        }
        addItem(Page.SETTINGS, Gravity.BOTTOM, Ui.dp(context, TOP_DP));
        addItem(Page.ACCOUNT, Gravity.BOTTOM, Ui.dp(context, TOP_DP) + step);

        setCurrent(Page.HOME);
    }

    /** The part of the rail that is not drawn belongs to the page (air mouse). */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        boolean inside = event.getX() <= mClosedWidth + (getWidth() - mClosedWidth) * mOpen;
        return (inside || event.getActionMasked() != MotionEvent.ACTION_DOWN) && super.dispatchTouchEvent(event);
    }

    private void addItem(Page page, int gravity, int margin) {
        Item item = new Item(getContext(), page);
        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, Ui.dp(getContext(), ITEM_HEIGHT_DP), gravity);
        params.leftMargin = params.rightMargin = Ui.dp(getContext(), PADDING_DP);
        if (gravity == Gravity.TOP) {
            params.topMargin = margin;
        } else {
            params.bottomMargin = margin;
        }
        mItems.put(page, item);
        addView(item, params);
    }

    void setListener(Listener listener) {
        mListener = listener;
    }

    /** Page shown on the right. */
    void setCurrent(Page page) {
        mCurrent = page;
        updateColors();
    }

    /** Picture and name of the account, or null when nobody is signed in. */
    void setAccount(String name, String avatarUrl) {
        Item item = mItems.get(Page.ACCOUNT);
        item.label.setText(name != null ? name : getContext().getString(R.string.cirrus_sign_in));
        item.isAvatar = avatarUrl != null;

        if (avatarUrl != null) {
            Glide.with(getContext().getApplicationContext())
                    .load(avatarUrl)
                    .apply(RequestOptions.circleCropTransform())
                    .error(R.drawable.cirrus_ic_account)
                    .into(item.icon);
        } else {
            item.icon.setImageResource(R.drawable.cirrus_ic_account);
        }

        updateColors();
    }

    View getItem(Page page) {
        return mItems.get(page);
    }

    /** Entry point when the focus comes from the page. */
    View getEntry() {
        return mItems.get(mCurrent);
    }

    /** Neighbour of the focused item, or the item itself at both ends. */
    View findNext(View focused, int direction) {
        Page[] pages = Page.values();
        for (int i = 0; i < pages.length; i++) {
            if (mItems.get(pages[i]) == focused) {
                int next = i + (direction == View.FOCUS_DOWN ? 1 : -1);
                return next < 0 || next >= pages.length ? focused : mItems.get(pages[next]);
            }
        }
        return focused;
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        return getEntry().requestFocus(direction, previouslyFocusedRect);
    }

    void setOpen(boolean open) {
        float target = open ? 1 : 0;

        if (mOpenAnimator != null) {
            mOpenAnimator.cancel();
        }

        mOpenAnimator = ValueAnimator.ofFloat(mOpen, target);
        mOpenAnimator.setDuration(OPEN_MS);
        mOpenAnimator.setInterpolator(EASE);
        mOpenAnimator.addUpdateListener(animation -> applyOpen((float) animation.getAnimatedValue()));
        mOpenAnimator.start();

        if (!open) {
            mPillTop = -1;
        }
        updateColors();
    }

    private void applyOpen(float open) {
        mOpen = open;
        for (Item item : mItems.values()) {
            item.label.setAlpha(open);
        }
        invalidate();
    }

    private void onItemFocused(Item item) {
        float target = item.getTop();

        if (mPillAnimator != null) {
            mPillAnimator.cancel();
        }

        if (mPillTop < 0) {
            mPillTop = target;
        } else {
            mPillAnimator = ValueAnimator.ofFloat(mPillTop, target);
            mPillAnimator.setDuration(PILL_MS);
            mPillAnimator.setInterpolator(EASE);
            mPillAnimator.addUpdateListener(animation -> {
                mPillTop = (float) animation.getAnimatedValue();
                invalidate();
            });
            mPillAnimator.start();
        }

        updateColors();
    }

    private void updateColors() {
        for (Item item : mItems.values()) {
            boolean focused = item.isFocused();
            int color = focused ? Ui.onAccent() : item.page == mCurrent ? Ui.accent() : 0xFFB4B6C0;
            item.icon.setImageTintList(item.isAvatar ? null : ColorStateList.valueOf(color));
            item.label.setTextColor(color);
        }
        invalidate();
    }

    @Override
    public void onThemeChanged() {
        updateGlass(getHeight());
        updateColors();
    }

    /** When the page comes, and when the window that offers the update goes. */
    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        if (hasWindowFocus) {
            mHasUpdate = Updates.instance(getContext()).getWaitingVersion() != null;
            mItems.get(Page.SETTINGS).invalidate();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateGlass(h);
    }

    private void updateGlass(int height) {
        mGlass.setShader(new LinearGradient(0, 0, 0, Math.max(1, height * 0.45f),
                Ui.alpha(Ui.fill(), 0xF7), Ui.alpha(Ui.card(), 0xF7), Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = mClosedWidth + (getWidth() - mClosedWidth) * mOpen;
        float line = Ui.dpf(getContext(), 1);
        float radius = Ui.dpf(getContext(), 32);

        mBox.set(line / 2, line / 2, width - line / 2, getHeight() - line / 2);
        canvas.drawRoundRect(mBox, radius, radius, mGlass);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(line);
        mPaint.setColor(Ui.glassLine());
        canvas.drawRoundRect(mBox, radius, radius, mPaint);
        mPaint.setStyle(Paint.Style.FILL);

        Item current = mItems.get(mCurrent);
        boolean hasPill = hasFocus() && mPillTop >= 0;
        if (current != null && !current.isFocused()) {
            drawPill(canvas, current.getTop(), width, Ui.alpha(Ui.accent(), 0x38));
        }
        if (hasPill) {
            drawPill(canvas, mPillTop, width, Ui.accent());
        }
    }

    private void drawPill(Canvas canvas, float top, float width, int color) {
        float padding = Ui.dpf(getContext(), PADDING_DP);
        float height = Ui.dpf(getContext(), ITEM_HEIGHT_DP);
        mPaint.setColor(color);
        mBox.set(padding, top, width - padding, top + height);
        canvas.drawRoundRect(mBox, height / 2, height / 2, mPaint);
    }

    private final class Item extends FrameLayout {
        final Page page;
        final ImageView icon;
        final TextView label;
        boolean isAvatar;

        Item(Context context, Page page) {
            super(context);
            this.page = page;

            int iconSize = Ui.dp(context, page == Page.ACCOUNT ? ICON_DP + 4 : ICON_DP);
            int iconLeft = (mClosedWidth - iconSize) / 2 - Ui.dp(context, PADDING_DP);
            icon = new ImageView(context);
            icon.setImageResource(page.iconRes);
            LayoutParams iconParams = new LayoutParams(iconSize, iconSize, Gravity.CENTER_VERTICAL);
            iconParams.leftMargin = iconLeft;
            addView(icon, iconParams);

            label = Ui.text(context, 16.5f, Ui.SEMIBOLD, Ui.label());
            label.setText(page.titleRes);
            label.setAlpha(0);
            LayoutParams labelParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL);
            labelParams.leftMargin = mClosedWidth - Ui.dp(context, PADDING_DP);
            labelParams.rightMargin = Ui.dp(context, 14);
            label.setEllipsize(TextUtils.TruncateAt.END);
            addView(label, labelParams);

            setFocusable(true);
            setClickable(true);
            setContentDescription(context.getString(page.titleRes));
            Ui.plainFocus(this);
            setOnClickListener(v -> {
                if (mListener != null) {
                    mListener.onRailClicked(page);
                }
            });
            setOnLongClickListener(v -> mListener != null && mListener.onRailLongClicked(page));
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            super.dispatchDraw(canvas);
            if (page == Page.SETTINGS && mHasUpdate) {
                mPaint.setColor(isFocused() ? Ui.onAccent() : Ui.accent());
                canvas.drawCircle(icon.getRight() + Ui.dpf(getContext(), 3), icon.getTop(),
                        Ui.dpf(getContext(), DOT_DP), mPaint);
            }
        }

        @Override
        protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
            super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
            if (gainFocus) {
                onItemFocused(this);
            } else {
                updateColors();
            }
        }
    }
}
