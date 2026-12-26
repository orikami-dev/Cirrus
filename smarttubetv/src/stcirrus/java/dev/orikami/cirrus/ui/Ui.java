package dev.orikami.cirrus.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Visual tokens of the interface shared with Breeze and Atoll: colors, Inter font, round shapes. */
public final class Ui {
    public static final int WHITE = 0xFFFFFFFF;

    public static final int REGULAR = R.font.inter_regular;
    public static final int MEDIUM = R.font.inter_medium;
    public static final int SEMIBOLD = R.font.inter_semibold;
    public static final int BOLD = R.font.inter_bold;

    private static int sBg = 0xFF08090D;
    private static int sCard = 0xFF14161D;
    private static int sFill = 0xFF1F222B;
    private static int sFillHigh = 0xFF2A2E39;
    private static int sLabel = 0xFFF5F6FA;
    private static int sLabelSoft = 0xFFD9DBE3;
    private static int sSecondary = 0xFF9A9DAB;
    private static int sSeparator = 0xFF262A35;
    private static int sGlassLine = 0xFF3A3E4A;
    private static int sAccent = 0xFF6F86FF;
    private static int sOnAccent = WHITE;

    /** View that keeps something made with the colors of the theme, not only drawn with them. */
    public interface Themed {
        void onThemeChanged();
    }

    private Ui() {
    }

    public static int dp(Context context, float value) {
        return Math.round(dpf(context, value));
    }

    public static float dpf(Context context, float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.getResources().getDisplayMetrics());
    }

    public static int alpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    // Colors of the current theme. Read them when drawing: they change while the views are there.

    /** Page. */
    public static int bg() {
        return sBg;
    }

    /** Group of lines. */
    public static int card() {
        return sCard;
    }

    /** Button at rest. */
    public static int fill() {
        return sFill;
    }

    /** Line with the focus. */
    public static int fillHigh() {
        return sFillHigh;
    }

    public static int label() {
        return sLabel;
    }

    /** Between the first and the second text: over a picture, or for a longer text. */
    public static int labelSoft() {
        return sLabelSoft;
    }

    public static int secondary() {
        return sSecondary;
    }

    public static int separator() {
        return sSeparator;
    }

    /** Edge of what floats over the page. */
    public static int glassLine() {
        return sGlassLine;
    }

    public static int accent() {
        return sAccent;
    }

    /** Text and icons put on the accent. */
    public static int onAccent() {
        return sOnAccent;
    }

    public static void readTheme(Context context) {
        sBg = themeColor(context, R.attr.cirrusBg, sBg);
        sCard = themeColor(context, R.attr.cirrusCard, sCard);
        sFill = themeColor(context, R.attr.cirrusFill, sFill);
        sFillHigh = themeColor(context, R.attr.cirrusFillHigh, sFillHigh);
        sLabel = themeColor(context, R.attr.cirrusLabel, sLabel);
        sLabelSoft = themeColor(context, R.attr.cirrusLabelSoft, sLabelSoft);
        sSecondary = themeColor(context, R.attr.cirrusSecondary, sSecondary);
        sSeparator = themeColor(context, R.attr.cirrusSeparator, sSeparator);
        sGlassLine = themeColor(context, R.attr.cirrusGlassLine, sGlassLine);
        sAccent = themeColor(context, R.attr.cirrusAccent, sAccent);
        sOnAccent = themeColor(context, R.attr.cirrusOnAccent, sOnAccent);
    }

    private static int themeColor(Context context, int attr, int fallback) {
        TypedArray array = context.obtainStyledAttributes(new int[]{attr});
        try {
            return array.getColor(0, fallback);
        } finally {
            array.recycle();
        }
    }

    /** Inter in the given weight, or the closest system font if it can't be loaded. */
    public static Typeface font(Context context, int fontRes) {
        Typeface typeface = null;
        try {
            typeface = ResourcesCompat.getFont(context, fontRes);
        } catch (RuntimeException e) {
            // Broken font support of the firmware
        }

        if (typeface != null) {
            return typeface;
        }

        return Typeface.create(fontRes == REGULAR ? "sans-serif" : "sans-serif-medium", fontRes == BOLD ? Typeface.BOLD : Typeface.NORMAL);
    }

    public static TextView text(Context context, float sp, int fontRes, int color) {
        TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(color);
        view.setTypeface(font(context, fontRes));
        view.setIncludeFontPadding(false);
        view.setMaxLines(1);
        return view;
    }

    public static GradientDrawable shape(int color, float radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    /** No system highlight: each element draws its own focused state. */
    public static void plainFocus(View view) {
        if (Build.VERSION.SDK_INT >= 26) {
            view.setDefaultFocusHighlightEnabled(false);
        }
    }
}
