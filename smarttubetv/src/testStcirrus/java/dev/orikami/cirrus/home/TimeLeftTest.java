package dev.orikami.cirrus.home;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TimeLeftTest {
    @Test
    public void minutes() {
        assertEquals(4, TimeLeft.getMinutes("18:52", 79));
        assertEquals(36, TimeLeft.getMinutes("1:12:09", 50));
        assertEquals("never 0 min left", 1, TimeLeft.getMinutes("0:40", 50));
    }

    @Test
    public void nothingToSay() {
        assertEquals("not started", 0, TimeLeft.getMinutes("18:52", -1));
        assertEquals("finished", 0, TimeLeft.getMinutes("18:52", 97));
        assertEquals("live", 0, TimeLeft.getMinutes("LIVE", 50));
        assertEquals(0, TimeLeft.getMinutes(null, 50));
    }
}
