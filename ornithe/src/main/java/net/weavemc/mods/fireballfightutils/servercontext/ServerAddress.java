package net.weavemc.mods.fireballfightutils.servercontext;

import java.net.IDN;
import java.util.Locale;

public final class ServerAddress {
    private static final int DEFAULT_MINECRAFT_PORT = 25565;

    private final String host;
    private final int port;

    private ServerAddress(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public String host() {
        return host;
    }

    public int port() {
        return port;
    }

    public static ServerAddress parse(String rawAddress) {
        if (rawAddress == null) {
            return null;
        }

        String trimmed = rawAddress.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        String hostPart = trimmed;
        int port = DEFAULT_MINECRAFT_PORT;

        if (trimmed.startsWith("[")) {
            int closingBracket = trimmed.indexOf(']');
            if (closingBracket <= 1) {
                return null;
            }

            hostPart = trimmed.substring(1, closingBracket);
            String remainder = trimmed.substring(closingBracket + 1).trim();
            if (!remainder.isEmpty()) {
                if (!remainder.startsWith(":")) {
                    return null;
                }
                Integer parsedPort = parsePort(remainder.substring(1));
                if (parsedPort == null) {
                    return null;
                }
                port = parsedPort.intValue();
            }
        } else {
            int firstColon = trimmed.indexOf(':');
            int lastColon = trimmed.lastIndexOf(':');
            if (firstColon >= 0 && firstColon == lastColon) {
                hostPart = trimmed.substring(0, firstColon);
                Integer parsedPort = parsePort(trimmed.substring(firstColon + 1));
                if (parsedPort == null) {
                    return null;
                }
                port = parsedPort.intValue();
            }
        }

        String normalizedHost = normalizeHost(hostPart);
        if (normalizedHost == null) {
            return null;
        }

        return new ServerAddress(normalizedHost, port);
    }

    private static Integer parsePort(String rawPort) {
        String trimmed = rawPort == null ? "" : rawPort.trim();
        if (trimmed.isEmpty()) {
            return Integer.valueOf(DEFAULT_MINECRAFT_PORT);
        }

        try {
            int parsed = Integer.parseInt(trimmed);
            if (parsed < 1 || parsed > 65535) {
                return null;
            }
            return Integer.valueOf(parsed);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String normalizeHost(String rawHost) {
        if (rawHost == null) {
            return null;
        }

        String candidate = rawHost.trim();
        while (candidate.endsWith(".")) {
            candidate = candidate.substring(0, candidate.length() - 1);
        }

        if (candidate.isEmpty() || candidate.indexOf(' ') >= 0) {
            return null;
        }

        try {
            String ascii = IDN.toASCII(candidate, IDN.ALLOW_UNASSIGNED);
            String normalized = ascii.toLowerCase(Locale.ROOT);
            return normalized.isEmpty() ? null : normalized;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
