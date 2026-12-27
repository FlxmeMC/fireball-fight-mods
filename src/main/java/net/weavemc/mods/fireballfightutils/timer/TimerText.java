package net.weavemc.mods.fireballfightutils.timer;

public final class TimerText {
    private TimerText() {
    }

    public static String formatElapsed(long elapsedMillis) {
        long clamped = elapsedMillis > 0L ? elapsedMillis : 0L;
        long minutes = clamped / 60_000L;
        long seconds = (clamped % 60_000L) / 1_000L;
        long millis = clamped % 1_000L;
        if (minutes >= 100L) {
            StringBuilder out = new StringBuilder(16);
            out.append(minutes);
            out.append(':');
            out.append((char) ('0' + (seconds / 10L)));
            out.append((char) ('0' + (seconds % 10L)));
            out.append('.');
            out.append((char) ('0' + (millis / 100L)));
            out.append((char) ('0' + ((millis / 10L) % 10L)));
            out.append((char) ('0' + (millis % 10L)));
            return out.toString();
        }
        char[] buf = new char[9];
        buf[0] = (char) ('0' + (minutes / 10L));
        buf[1] = (char) ('0' + (minutes % 10L));
        buf[2] = ':';
        buf[3] = (char) ('0' + (seconds / 10L));
        buf[4] = (char) ('0' + (seconds % 10L));
        buf[5] = '.';
        buf[6] = (char) ('0' + (millis / 100L));
        buf[7] = (char) ('0' + ((millis / 10L) % 10L));
        buf[8] = (char) ('0' + (millis % 10L));
        return new String(buf);
    }
}
