package net.weavemc.mods.fireballfightutils.servercontext;

import java.util.Objects;

public final class ConnectionSession {
    private String activeAddress;
    private boolean allowed;
    private boolean connected;

    public synchronized boolean update(
            String currentServerIp,
            boolean hasWorld,
            boolean singleplayer,
            boolean terminalDisconnectScreen
    ) {
        String normalizedAddress = normalize(currentServerIp);
        if (singleplayer || (terminalDisconnectScreen && !hasWorld)) {
            return resetInternal();
        }

        if (normalizedAddress != null) {
            boolean nextAllowed = MinemenDestination.isAllowedAddress(normalizedAddress);
            boolean changed = !Objects.equals(activeAddress, normalizedAddress)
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

    public synchronized boolean isAllowed() {
        return allowed;
    }

    public synchronized String activeAddress() {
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
