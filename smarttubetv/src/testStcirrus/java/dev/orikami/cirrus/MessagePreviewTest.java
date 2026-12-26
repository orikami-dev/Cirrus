package dev.orikami.cirrus;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.CategoryEmptyError;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.SignInError;

import org.junit.Test;

/** The word of welcome, and the pages that have nothing to show. */
public class MessagePreviewTest extends BrowsePreview {
    @Test
    public void messages() throws Exception {
        start();
        open(MediaGroup.TYPE_HOME);
        mFragment.showProgressBar(false);
        mFragment.showError(new SignInError(mActivity));
        Preview.idle(800);
        Preview.shoot(mActivity, "message-0-welcome");

        open(MediaGroup.TYPE_SUBSCRIPTIONS);
        mFragment.showProgressBar(false);
        mFragment.showError(new SignInError(mActivity));
        Preview.idle(800);
        Preview.shoot(mActivity, "message-1-sign-in");

        open(MediaGroup.TYPE_HISTORY);
        mFragment.showProgressBar(false);
        mFragment.showError(new CategoryEmptyError(mActivity, new IllegalStateException("Connection closed")));
        Preview.idle(800);
        Preview.shoot(mActivity, "message-2-error");
    }
}
