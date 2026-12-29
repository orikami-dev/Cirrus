package com.liskovsoft.smartyoutubetv2.common.misc;

import android.content.Context;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.R;

/** MOD: Cirrus: « 212 comments » where SmartTube puts an emoji: the design charter has no emoji in place of an icon. */
public final class CommentCount {
    private static final int MANY = 100;

    private CommentCount() {
    }

    /** In one piece, so that a long line is not cut in the middle. */
    public static CharSequence inWords(Context context, String count) {
        int quantity = Helpers.isInteger(count) ? Helpers.parseInt(count) : MANY; // « 1.1K »
        return context.getResources().getQuantityString(R.plurals.cirrus_comments, quantity, count).replace(" ", Helpers.NON_BREAKING_SPACE);
    }
}
