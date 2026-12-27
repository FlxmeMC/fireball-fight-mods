package net.weavemc.mods.fireballfightutils.servercontext;

import java.util.function.Predicate;

public final class ConnectionSession {
    private final Predicate<String> addressEvaluator;
    private volatile String activeAddress;
    private volatile boolean allowed;
    private boolean connected;

    public ConnectionSession() {
        this(MinemenDestination::isAllowedAddress);
    }

    ConnectionSession(Predicate<String> addressEvaluator) {
        this.addressEvaluator = addressEvaluator != null ? addressEvaluator : MinemenDestination::isAllowedAddress;
    }

    public synchronized boolean update(
            String currentServerIp,
            boolean hasWorld,
            boolean singleplayer,
            boolean terminalDisconnectScreen
    ) {
        if (singleplayer || (terminalDisconnectScreen && !hasWorld)) {
            return resetInternal();
        }

        if (currentServerIp != null && currentServerIp.equals(activeAddress)) {
            boolean changed = connected != hasWorld;
            connected = hasWorld;
            return changed;
        }

        String normalizedAddress = normalize(currentServerIp);
        if (normalizedAddress != null) {
            boolean sameAddress = normalizedAddress.equals(activeAddress);
            boolean nextAllowed = sameAddress ? allowed : addressEvaluator.test(normalizedAddress);
            boolean changed = !sameAddress
                    || allowed != nextAllowed
                    || connected != hasWorld;
            activeAddress = normalizedAddress;
            allowed = nextAllowed;
            connected = hasWorld;
            return changed;
        }

        if (!hasWorld) {
            return resetInternal();
        }

        if (activeAddress == null) {
            boolean changed = allowed || connected;
            allowed = false;
            connected = false;
            return changed;
        }

        boolean changed = !connected;
        connected = true;
        return changed;
    }

    public synchronized void reset() {
        resetInternal();
    }

    public boolean isAllowed() {
        return allowed;
    }

    public String activeAddress() {
        return activeAddress;
    }

    private boolean resetInternal() {
        boolean changed = activeAddress != null || allowed || connected;
        activeAddress = null;
        allowed = false;
        connected = false;
        return changed;
    }

    private static String normalize(String rawAddress) {
        if (rawAddress == null) {
            return null;
        }

        String trimmed = rawAddress.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
