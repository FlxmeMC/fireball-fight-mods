package net.weavemc.mods.fireballfightutils.timer;

import java.util.function.LongSupplier;

public final class TimerState {
    private static final long POST_MATCH_CLEAR_DELAY_MS = 10_000L;

    private final LongSupplier clock;
    private volatile boolean running;
    private volatile boolean visible;
    private boolean autoManaged;
    private volatile boolean waitingForPostMatchTeleport;
    private long startTimeMillis;
    private long stoppedElapsedMillis;
    private long clearAtMillis;

    public TimerState() {
        this(System::currentTimeMillis);
    }

    public TimerState(LongSupplier clock) {
        this.clock = clock;
    }

    public synchronized boolean toggle() {
        long now = clock.getAsLong();
        if (running) {
            stopManual(now);
            return false;
        }

        startManual(now);
        return true;
    }

    public synchronized void start() {
        startManual(clock.getAsLong());
    }

    public synchronized void stop() {
        stopManual(clock.getAsLong());
    }

    public synchronized void startAutomatic() {
        long now = clock.getAsLong();
        startTimeMillis = now;
        stoppedElapsedMillis = 0L;
        clearAtMillis = 0L;
        running = true;
        visible = true;
        autoManaged = true;
        waitingForPostMatchTeleport = false;
    }

    public synchronized void stopAutomaticForMatchEnd() {
        if (!running || !autoManaged) {
            return;
        }

        long now = clock.getAsLong();
        stoppedElapsedMillis = Math.max(0L, now - startTimeMillis);
        running = false;
        visible = true;
        waitingForPostMatchTeleport = true;
        clearAtMillis = 0L;
    }

    public void onPostMatchTeleport() {
        if (!waitingForPostMatchTeleport) {
            return;
        }
        synchronized (this) {
            if (!autoManaged || !waitingForPostMatchTeleport) {
                return;
            }

            waitingForPostMatchTeleport = false;
            clearAtMillis = clock.getAsLong() + POST_MATCH_CLEAR_DELAY_MS;
        }
    }

    public synchronized void tick() {
        if (clearAtMillis > 0L && clock.getAsLong() >= clearAtMillis) {
            reset();
        }
    }

    public synchronized void reset() {
        running = false;
        visible = false;
        autoManaged = false;
        waitingForPostMatchTeleport = false;
        startTimeMillis = 0L;
        stoppedElapsedMillis = 0L;
        clearAtMillis = 0L;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isVisible() {
        return visible;
    }

    public synchronized long getElapsedMillis() {
        if (!visible) {
            return 0L;
        }

        if (running) {
            return Math.max(0L, clock.getAsLong() - startTimeMillis);
        }

        return stoppedElapsedMillis;
    }

    private void startManual(long now) {
        startTimeMillis = now;
        stoppedElapsedMillis = 0L;
        clearAtMillis = 0L;
        running = true;
        visible = true;
        autoManaged = false;
        waitingForPostMatchTeleport = false;
    }

    private void stopManual(long now) {
        if (running) {
            stoppedElapsedMillis = Math.max(0L, now - startTimeMillis);
        }

        running = false;
        visible = true;
        autoManaged = false;
        waitingForPostMatchTeleport = false;
        clearAtMillis = 0L;
    }
}
