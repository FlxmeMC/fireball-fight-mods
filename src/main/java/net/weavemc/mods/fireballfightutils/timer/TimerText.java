package net.weavemc.mods.fireballfightutils.timer;

import java.util.Locale;

public final class TimerText {
    private TimerText() {
    }

    public static String formatElapsed(long elapsedMillis) {
        long clamped = Math.max(0L, elapsedMillis);
        long minutes = clamped / 60_000L;
        long seconds = (clamped % 60_000L) / 1_000L;
        long millis = clamped % 1_000L;
        return String.format(Locale.ROOT, "%02d:%02d.%03d", Long.valueOf(minutes), Long.valueOf(seconds), Long.valueOf(millis));
    }
}
