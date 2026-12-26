package dev.orikami.cirrus.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The dialogs of SmartTube, turned into pages of the settings. */
@RunWith(RobolectricTestRunner.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(application = Application.class, qualifiers = "fr")
public class OptionSettingsTest implements SettingsNavigator {
    private final List<SettingsPage> mPages = new ArrayList<>();
    private final List<String> mChosen = new ArrayList<>();
    private final OptionSettings mOptions = new OptionSettings(RuntimeEnvironment.getApplication(), this);

    @Override
    public void open(SettingsPage page) {
        mPages.add(page);
    }

    @Override
    public void close(SettingsPage page) {
        mPages.remove(page);
    }

    @Test
    public void aListShowsItsChoice() {
        Setting line = mOptions.setting(OptionCategory.radioList("Size", Arrays.asList(option("Small", false), option("Big", true))));
        assertEquals("Size", line.title);
        assertEquals("Big", line.value.get());

        line.action.run();
        SettingsPage page = mPages.get(0);
        assertEquals("the focus is on the current choice", 1, page.getStart());
        page.settings.get(0).action.run();

        assertEquals(Collections.singletonList("Small=true"), mChosen);
        assertTrue("the page stays open", mPages.isEmpty());
        assertEquals("Small", line.value.get());
    }

    @Test
    public void severalChoicesShowTheirNumber() {
        Setting line = mOptions.setting(OptionCategory.checkedList("Rows",
                Arrays.asList(option("Music", true), option("News", false), option("Sports", true))));
        assertEquals("2 sur 3", line.value.get());

        line.action.run();
        Setting news = mPages.get(0).settings.get(1);
        assertEquals(Setting.Mark.SWITCH, news.mark);
        news.action.run();
        assertTrue(news.isOn());
        assertEquals("3 sur 3", line.value.get());
    }

    @Test
    public void aSwitchTurnsTheOthersOff() {
        OptionItem first = option("First", true);
        OptionItem second = option("Second", false);
        second.setRadio(first);
        mOptions.setting(OptionCategory.singleSwitch(second)).action.run();
        assertTrue(second.isSelected());
        assertFalse(first.isSelected());
    }

    @Test
    public void aButtonActs() {
        mOptions.setting(OptionCategory.singleButton(option("Clean", false))).action.run();
        assertEquals(Collections.singletonList("Clean=true"), mChosen);
        assertTrue(mPages.isEmpty());
    }

    @Test
    public void aSingleListIsShownAtOnce() {
        List<OptionCategory> dialog = Collections.singletonList(
                OptionCategory.radioList("Size", Arrays.asList(option("Small", false), option("Big", true))));
        assertEquals(2, mOptions.page("Dialog", dialog, true).settings.size());
        assertEquals(1, mOptions.page("Dialog", dialog, false).settings.size());
    }

    @Test
    public void theCardHasRoundEnds() {
        SettingsPage page = mOptions.page("Dialog", Arrays.asList(
                OptionCategory.singleButton(option("One", false)),
                OptionCategory.checkedList("Empty", new ArrayList<>()),
                OptionCategory.singleButton(option("Two", false))), true);
        assertEquals(2, page.settings.size());
        assertTrue(page.settings.get(0).isFirst);
        assertFalse(page.settings.get(0).isLast);
        assertTrue(page.settings.get(1).isLast);
    }

    @Test
    public void aLongTextIsCutInParagraphs() {
        List<Setting> lines = OptionSettings.paragraphs("One\nline\n\n  Two \n");
        assertEquals(2, lines.size());
        assertEquals("One line", lines.get(0).title);
        assertEquals("Two", lines.get(1).title);
        assertNull(lines.get(0).action);
    }

    @Test
    public void theChatKeepsItsWindow() {
        assertFalse(OptionSettings.canShow(Collections.singletonList(OptionCategory.chat("Chat", option("Chat", false)))));
        assertTrue(OptionSettings.canShow(Collections.singletonList(OptionCategory.singleButton(option("One", false)))));
    }

    /** Read without a window, and the settings get their dialogs again after. */
    @Test
    public void aDialogIsReadWithoutShowingIt() {
        AppDialogPresenter dialog = AppDialogPresenter.instance(RuntimeEnvironment.getApplication());
        AppDialogPresenter.DialogHost host = new AppDialogPresenter.DialogHost() {
            @Override
            public boolean onShow(List<OptionCategory> categories, CharSequence title, boolean isExpandable, List<Runnable> onFinish) {
                throw new AssertionError("shown");
            }

            @Override
            public void onClose() {
            }

            @Override
            public void onGoBack() {
            }
        };
        AppDialogPresenter.setHost(host);
        try {
            DialogCapture capture = DialogCapture.of(() -> {
                dialog.appendRadioCategory("Size: Big", Arrays.asList(option("Small", false), option("Big", true)));
                dialog.appendSingleButton(option("Clean", false));
                dialog.showDialog("Dialog", () -> mChosen.add("closed"));
            });
            assertSame(host, AppDialogPresenter.getHost());
            assertEquals(2, capture.find("Size").options.size());
            assertNull(capture.find("Color"));
            assertTrue(mChosen.isEmpty());
            capture.finish();
            assertEquals(Collections.singletonList("closed"), mChosen);
        } finally {
            AppDialogPresenter.setHost(null);
        }
    }

    private OptionItem option(String title, boolean isOn) {
        return UiOptionItem.from(title, item -> mChosen.add(title + "=" + item.isSelected()), isOn);
    }
}
