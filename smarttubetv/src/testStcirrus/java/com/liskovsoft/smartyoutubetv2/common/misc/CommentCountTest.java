package com.liskovsoft.smartyoutubetv2.common.misc;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

/** The number of comments is written in words: no emoji in place of an icon (design charter). */
@RunWith(RobolectricTestRunner.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = 30, qualifiers = "fr")
public class CommentCountTest {
    @Test
    public void inFrench() {
        assertEquals("212\u00A0commentaires", inWords("212"));
        assertEquals("1\u00A0commentaire", inWords("1"));
        assertEquals("as YouTube words it, in one piece", "1,1\u00A0k\u00A0commentaires", inWords("1,1 k"));
    }

    @Test
    @Config(qualifiers = "en")
    public void inEnglish() {
        assertEquals("1.1K\u00A0comments", inWords("1.1K"));
        assertEquals("1\u00A0comment", inWords("1"));
        assertEquals("0\u00A0comments", inWords("0"));
    }

    private static String inWords(String count) {
        return CommentCount.inWords(RuntimeEnvironment.getApplication(), count).toString();
    }
}
