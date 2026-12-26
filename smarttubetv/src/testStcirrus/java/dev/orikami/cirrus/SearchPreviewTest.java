package dev.orikami.cirrus;

import android.view.KeyEvent;

import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.SearchTagsActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.SearchTagsFragment;

import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.util.ReflectionHelpers;

import java.util.Arrays;

/** The search page. */
public class SearchPreviewTest extends BrowsePreview {
    @Test
    public void search() throws Exception {
        SearchTagsActivity activity = Robolectric.buildActivity(SearchTagsActivity.class).setup().get();
        Preview.idle(500);
        SearchTagsFragment fragment =
                (SearchTagsFragment) activity.getSupportFragmentManager().findFragmentById(R.id.search_tags_fragment);
        ReflectionHelpers.callInstanceMethod(
                com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.vineyard.SearchTagsFragmentBase.class, fragment, "setSearchTagsProvider",
                ReflectionHelpers.ClassParameter.from(
                        com.liskovsoft.smartyoutubetv2.common.app.models.search.SearchTagsProvider.class,
                        (com.liskovsoft.smartyoutubetv2.common.app.models.search.SearchTagsProvider) (query, callback) -> callback.onResults(Arrays.asList(
                                new Tag("voilier"), new Tag("voilier tour du monde"), new Tag("voilier en bois"),
                                new Tag("voile olympique"), new Tag("voilier de course"), new Tag("voilier autonome")))));
        fragment.startSearch("voilier");
        fragment.updateSearch(Samples.row("Vidéos", null, 0, Samples.videos(1, 8)));
        fragment.updateSearch(Samples.row("Chaînes", null, 1, Samples.videos(7, 8)));
        fragment.showProgressBar(false);
        Preview.idle(800);
        Preview.shoot(activity, "search-0");
        Preview.press(activity, KeyEvent.KEYCODE_DPAD_UP);
        Preview.shoot(activity, "search-1-suggestions");
        Preview.press(activity, KeyEvent.KEYCODE_DPAD_UP);
        Preview.shoot(activity, "search-2-field");
        Preview.press(activity, KeyEvent.KEYCODE_DPAD_RIGHT);
        Preview.shoot(activity, "search-3-orb");
        fragment.showProgressBar(true);
        Preview.idle(1500);
        Preview.shoot(activity, "search-4-loading");
    }
}
