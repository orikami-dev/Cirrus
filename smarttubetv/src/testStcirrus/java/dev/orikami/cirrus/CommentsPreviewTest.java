package dev.orikami.cirrus;

import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;

import com.liskovsoft.mediaserviceinterfaces.data.CommentGroup;
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.AbstractCommentsReceiver;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogActivity;

import org.junit.Test;
import org.robolectric.Robolectric;

import java.util.ArrayList;
import java.util.List;

/** The comments of a video. */
public class CommentsPreviewTest extends BrowsePreview {
    private static final String[][] COMMENTS = {
            {"@randonneuse", "il y a 2 jours", "Quel courage ! Le passage du col sous la neige m'a donné des frissons.", "1,2 k", "14"},
            {"@paul.montagne", "il y a 3 jours", "Merci pour la liste du matériel, elle m'a servi le mois dernier.", "318", "2"},
            {"@lac_bleu", "il y a 3 jours", "La musique de la fin, c'est quoi ?", "42", "5"},
            {"@curieuse", "il y a 1 semaine", "J'ai regardé les trois épisodes à la suite. On sent le froid à travers l'écran, "
                    + "et la lumière du matin sur le glacier est magnifique.", "27", null},
            {"@vieux_refuge", "il y a 1 semaine", "À refaire en été, c'est un autre monde.", "9", null},
    };

    @Test
    public void comments() throws Exception {
        start();
        AppDialogPresenter presenter = AppDialogPresenter.instance(mActivity);
        String title = "Traverser les Alpes à pied en dix jours";
        presenter.appendCommentsCategory(title, UiOptionItem.from(title, new AbstractCommentsReceiver(mActivity) {
            @Override
            public void onStart() {
                new Handler(Looper.getMainLooper()).postDelayed(() -> addCommentGroup(sample()), 300); // as from the network
            }

            @Override
            public void onLoadMore(CommentGroup group) {
            }
        }));
        presenter.showDialog();
        AppDialogActivity dialog = Robolectric.buildActivity(AppDialogActivity.class).setup().get();
        Preview.idle(1200);
        Preview.shoot(dialog, "comments-0");
        Preview.press(dialog, KeyEvent.KEYCODE_DPAD_DOWN);
        Preview.shoot(dialog, "comments-1-down");
    }

    private static CommentGroup sample() {
        List<CommentItem> items = new ArrayList<>();
        for (int page = 0; page < 4; page++) { // about as many as in an answer of YouTube
            for (String[] comment : COMMENTS) {
                items.add(new Comment(page, comment));
            }
        }
        return new CommentGroup() {
            @Override
            public List<CommentItem> getComments() {
                return items;
            }

            @Override
            public String getNextCommentsKey() {
                return null;
            }
        };
    }

    private static final class Comment implements CommentItem {
        private final int mPage;
        private final String[] mValues;

        Comment(int page, String[] values) {
            mPage = page;
            mValues = values;
        }

        @Override
        public String getId() {
            return mPage + mValues[0];
        }

        @Override
        public String getMessage() {
            return mValues[2];
        }

        @Override
        public String getAuthorName() {
            return mValues[0];
        }

        @Override
        public String getAuthorPhoto() {
            return Samples.thumb("12");
        }

        @Override
        public String getPublishedDate() {
            return mValues[1];
        }

        @Override
        public String getNestedCommentsKey() {
            return null;
        }

        @Override
        public boolean isLiked() {
            return false;
        }

        @Override
        public String getLikeCount() {
            return mValues[3];
        }

        @Override
        public String getReplyCount() {
            return mValues[4];
        }

        @Override
        public boolean isEmpty() {
            return false;
        }
    }
}
