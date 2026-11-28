package net.weavemc.mods.fireballfightutils.timer;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TimerTest {
    @Test
    public void formatsElapsedMillisecondsAccurately() {
        assertEquals("00:00.000", TimerText.formatElapsed(0L));
        assertEquals("01:05.042", TimerText.formatElapsed(65_042L));
        assertEquals("12:34.567", TimerText.formatElapsed(754_567L));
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
