package net.weavemc.mods.fireballfightutils.spawnprot;

import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DeathChatHandler {
    private static final String PLAYER_NAME = "[A-Za-z0-9_]{3,16}";
    private static final Pattern DEATH_PATTERN = Pattern.compile(
            "^(" + PLAYER_NAME + ") (?:fell into the void"
                    + "|was (?:hit|knocked) into the void by " + PLAYER_NAME
                    + "|was (?:killed|slain) by " + PLAYER_NAME
                    + "|died)[!.]?(?: FINAL KILL)?$",
            Pattern.CASE_INSENSITIVE);
    private static final String[] COLOR_STRINGS = {
            "0", "1", "2", "3", "4", "5", "6", "7",
            "8", "9", "a", "b", "c", "d", "e", "f"
    };

    public static final class DeathInfo {
        public final String playerName;
        public final String colorCode;

        public DeathInfo(String playerName, String colorCode) {
            this.playerName = playerName;
            this.colorCode = colorCode;
        }
    }

    public interface PlayerLookup {
        String colorFor(String playerName);

        boolean isOtherPlayerInWorld(String playerName);
    }

    public void onChatMessage(
            String formattedText,
            String localPlayerName,
            String localTeamColor,
            long receivedAtMs
    ) {
        onChatMessage(formattedText, localPlayerName, Collections.<String>emptyList(),
                localTeamColor, receivedAtMs, null);
    }

    public void onChatMessage(
            String formattedText,
            String localPlayerName,
            Collection<String> localAliases,
            String localTeamColor,
            long receivedAtMs,
            PlayerLookup playerLookup
    ) {
        if (formattedText == null) {
            return;
        }
        if (SpawnProtState.isMatchEndMessage(formattedText)) {
            SpawnProtState.clearAll();
            return;
        }

        DeathInfo death = serverDeathInfo(formattedText, localPlayerName, localAliases);
        if (death != null) {
            String resolvedTeamColor = localTeamColor;
            if (resolvedTeamColor == null && localPlayerName != null) {
                resolvedTeamColor = colorBeforePlayer(formattedText, localPlayerName);
            }
            if (resolvedTeamColor == null && playerLookup != null) {
                resolvedTeamColor = playerLookup.colorFor(localPlayerName);
            }
            String victimTeamColor = death.colorCode;
            if (playerLookup != null) {
                String entityColor = playerLookup.colorFor(death.playerName);
                if (entityColor != null) {
                    victimTeamColor = entityColor;
                }
            }
            boolean teammate = sameTeamColor(resolvedTeamColor, victimTeamColor);
            boolean unseen = playerLookup != null
                    && !playerLookup.isOtherPlayerInWorld(death.playerName);
            SpawnProtState.onPlayerDeath(death.playerName, teammate, receivedAtMs, unseen);
        }
    }

    public static boolean sameTeamColor(String first, String second) {
        String firstTeam = canonicalTeamColor(first);
        return firstTeam != null && firstTeam.equals(canonicalTeamColor(second));
    }

    private static String canonicalTeamColor(String color) {
        if (color == null) {
            return null;
        }
        if ("4".equalsIgnoreCase(color) || "c".equalsIgnoreCase(color)) {
            return "red";
        }
        if ("1".equalsIgnoreCase(color) || "9".equalsIgnoreCase(color)) {
            return "blue";
        }
        return color.toLowerCase(Locale.ROOT);
    }

    public static String serverDeathPlayer(String formattedText, String localPlayerName) {
        DeathInfo info = serverDeathInfo(formattedText, localPlayerName);
        return info == null ? null : info.playerName;
    }

    public static DeathInfo serverDeathInfo(String formattedText, String localPlayerName) {
        return serverDeathInfo(formattedText, localPlayerName, Collections.<String>emptyList());
    }

    public static DeathInfo serverDeathInfo(
            String formattedText,
            String localPlayerName,
            Collection<String> localAliases
    ) {
        if (formattedText == null) {
            return null;
        }
        String stripped = SpawnProtState.stripColorCodes(formattedText).trim();
        if (SpawnProtState.shouldIgnoreChat(stripped)) {
            return null;
        }
        Matcher matcher = DEATH_PATTERN.matcher(stripped);
        if (!matcher.matches()) {
            return null;
        }
        String playerName = matcher.group(1);
        if (isLocalName(playerName, localPlayerName, localAliases)) {
            return null;
        }
        return new DeathInfo(playerName, colorBeforePlayer(formattedText, playerName));
    }

    private static boolean isLocalName(
            String playerName,
            String localPlayerName,
            Collection<String> localAliases
    ) {
        if (localPlayerName != null && localPlayerName.equalsIgnoreCase(playerName)) {
            return true;
        }
        if (localAliases != null) {
            for (String alias : localAliases) {
                if (alias != null && alias.equalsIgnoreCase(playerName)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean mightBeDeathMessage(String formattedText) {
        if (formattedText == null) {
            return false;
        }
        String stripped = SpawnProtState.stripColorCodes(formattedText).trim();
        if (SpawnProtState.shouldIgnoreChat(stripped) || stripped.length() < 3) {
            return false;
        }
        if (!isPlayerNameChar(stripped.charAt(0))) {
            return false;
        }
        return DEATH_PATTERN.matcher(stripped).matches();
    }

    public static boolean isPlayerName(String name) {
        if (name == null) {
            return false;
        }
        int len = name.length();
        if (len < 3 || len > 16) {
            return false;
        }
        for (int i = 0; i < len; i++) {
            if (!isPlayerNameChar(name.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isPlayerNameChar(char c) {
        return (c >= 'A' && c <= 'Z')
                || (c >= 'a' && c <= 'z')
                || (c >= '0' && c <= '9')
                || c == '_';
    }

    public static String colorBeforePlayer(String formattedText, String playerName) {
        if (formattedText == null || playerName == null || playerName.isEmpty()) {
            return null;
        }
        int textLen = formattedText.length();
        int nameLen = playerName.length();
        int start = 0;
        while (start <= textLen) {
            if (start == 0 || isRegexWhitespace(formattedText.charAt(start - 1))) {
                int p = start;
                while (p + 1 < textLen
                        && formattedText.charAt(p) == '\u00A7'
                        && SpawnProtState.isFormatCode(formattedText.charAt(p + 1))) {
                    p += 2;
                }
                int after = p + nameLen;
                if (after <= textLen
                        && equalsAsciiIgnoreCase(formattedText, p, playerName, nameLen)
                        && isPlayerBoundary(formattedText, after, textLen)) {
                    return lastColorCode(formattedText, start, p);
                }
            }
            start++;
        }
        return null;
    }

    private static boolean isPlayerBoundary(String text, int index, int len) {
        if (index == len) {
            return true;
        }
        char next = text.charAt(index);
        return isRegexWhitespace(next) || next == '!' || next == '.' || next == ',';
    }

    private static boolean isRegexWhitespace(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\u000B' || c == '\f' || c == '\r';
    }

    private static boolean equalsAsciiIgnoreCase(String text, int offset, String target, int length) {
        for (int i = 0; i < length; i++) {
            char a = text.charAt(offset + i);
            char b = target.charAt(i);
            if (a != b && toAsciiLower(a) != toAsciiLower(b)) {
                return false;
            }
        }
        return true;
    }

    private static char toAsciiLower(char c) {
        return (c >= 'A' && c <= 'Z') ? (char) (c + ('a' - 'A')) : c;
    }

    public static String lastColorCode(String codes) {
        if (codes == null) {
            return null;
        }
        return lastColorCode(codes, 0, codes.length());
    }

    private static String lastColorCode(String text, int start, int end) {
        String color = null;
        for (int index = start; index + 1 < end; index++) {
            if (text.charAt(index) == '\u00A7') {
                char code = toAsciiLower(text.charAt(index + 1));
                if (code >= '0' && code <= '9') {
                    color = COLOR_STRINGS[code - '0'];
                } else if (code >= 'a' && code <= 'f') {
                    color = COLOR_STRINGS[10 + (code - 'a')];
                } else if (code == 'r') {
                    color = null;
                }
                index++;
            }
        }
        return color;
    }
}
