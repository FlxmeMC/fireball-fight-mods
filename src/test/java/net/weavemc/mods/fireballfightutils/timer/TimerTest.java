package net.weavemc.mods.fireballfightutils.timer;

import org.junit.Test;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TimerTest {
    private static final Pattern LEGACY_FORMAT_PATTERN = Pattern.compile("(?i)\\u00a7[0-9A-FK-OR]");
    private static final Pattern LEGACY_WS_PATTERN = Pattern.compile("\\s+");

    @Test
    public void formatsElapsedMillisecondsAccurately() {
        assertEquals("00:00.000", TimerText.formatElapsed(0L));
        assertEquals("01:05.042", TimerText.formatElapsed(65_042L));
        assertEquals("12:34.567", TimerText.formatElapsed(754_567L));
    }

    @Test
    public void matchesStringFormatAcrossBoundariesAndLongDurations() {
        long[] values = new long[]{
                Long.MIN_VALUE, -5_000L, -1L, 0L, 1L, 9L, 10L, 99L, 100L, 999L,
                1_000L, 59_999L, 60_000L, 60_001L, 599_999L, 600_000L,
                5_999_999L, 6_000_000L, 6_059_999L, 60_000_000L,
                Integer.MAX_VALUE, Long.MAX_VALUE
        };
        for (long v : values) {
            long clamped = Math.max(0L, v);
            String expected = String.format(
                    Locale.ROOT,
                    "%02d:%02d.%03d",
                    Long.valueOf(clamped / 60_000L),
                    Long.valueOf((clamped % 60_000L) / 1_000L),
                    Long.valueOf(clamped % 1_000L)
            );
            assertEquals("Mismatch for " + v, expected, TimerText.formatElapsed(v));
        }
    }

    @Test
    public void normalizesChatMessagesEquivalentlyToLegacyRegex() {
        String[] samples = new String[]{
                null,
                "",
                "   ",
                "\t\n\r\f\u000B",
                "The match has started!",
                "The match has started! ",
                " The match has started!",
                "The match has started! \u00A7a",
                "\u00A7aThe\u00A7r  \tmatch\n has   \u00A7lstarted!\u00A7r   ",
                "Winner: \u00A7cPlayerOne \u00A77",
                "trailing section \u00A7",
                "invalid code \u00A7zkeep",
                "\u00A7a\u00A7b\u00A7c"
        };
        for (String sample : samples) {
            String expected = sample == null
                    ? ""
                    : LEGACY_WS_PATTERN.matcher(LEGACY_FORMAT_PATTERN.matcher(sample).replaceAll(""))
                            .replaceAll(" ").trim();
            assertEquals("Mismatch for [" + sample + "]", expected, MatchLifecycleParser.normalize(sample));
        }
    }

    @Test
    public void classifiesMatchLifecycleChatSignals() {
        assertEquals(MatchLifecycleParser.Signal.START, MatchLifecycleParser.classifyChatMessage("\u00A7aThe match has started!"));
        assertEquals(MatchLifecycleParser.Signal.END, MatchLifecycleParser.classifyChatMessage("Winner: PlayerOne"));
        assertEquals(MatchLifecycleParser.Signal.CLEAR, MatchLifecycleParser.classifyChatMessage("Sending you to lobby-1..."));
        assertEquals(MatchLifecycleParser.Signal.NONE, MatchLifecycleParser.classifyChatMessage("PlayerOne: The match has started!"));
    }

    @Test
    public void managesAutomaticMatchTimerAndPostMatchClear() {
        final AtomicLong now = new AtomicLong(1_000L);
        TimerState state = new TimerState(now::get);

        state.startAutomatic();
        assertTrue(state.isRunning());
        assertTrue(state.isVisible());

        now.set(46_250L);
        assertEquals(45_250L, state.getElapsedMillis());

        state.stopAutomaticForMatchEnd();
        assertFalse(state.isRunning());
        assertTrue(state.isVisible());
        assertEquals(45_250L, state.getElapsedMillis());

        state.onPostMatchTeleport();
        now.set(56_249L);
        state.tick();
        assertTrue(state.isVisible());

        now.set(56_250L);
        state.tick();
        assertFalse(state.isVisible());
    }
}
