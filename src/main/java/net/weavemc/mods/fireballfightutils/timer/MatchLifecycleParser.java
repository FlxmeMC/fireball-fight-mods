package net.weavemc.mods.fireballfightutils.timer;

import java.util.Locale;
import java.util.regex.Pattern;

public final class MatchLifecycleParser {
    public enum Signal {
        NONE,
        START,
        END,
        CLEAR
    }

    private static final Pattern END_SUMMARY_PATTERN = Pattern.compile("(?i)^(?:winner|winners|loser|losers):\\s+.+$");
    private static final Pattern END_BANNER_PATTERN = Pattern.compile("(?i)^(?:victory|defeat|game over|match over|draw|tie)!?$");
    private static final Pattern END_SENTENCE_PATTERN = Pattern.compile("(?i)^.+\\s+won the (?:game|match|duel)!?$");

    private MatchLifecycleParser() {
    }

    public static Signal classifyChatMessage(String rawMessage) {
        String normalized = normalize(rawMessage);
        if (normalized.isEmpty()) {
            return Signal.NONE;
        }

        String lower = normalized.toLowerCase(Locale.ROOT);
        if (isQueueReturnMessage(lower)) {
            return Signal.CLEAR;
        }

        if (looksLikePlayerChat(normalized, lower)) {
            return Signal.NONE;
        }

        if (isMatchStartMessage(lower)) {
            return Signal.START;
        }

        if (isMatchEndMessage(normalized)) {
            return Signal.END;
        }

        return Signal.NONE;
    }

    public static String normalize(String rawMessage) {
        if (rawMessage == null) {
            return "";
        }
        int len = rawMessage.length();
        if (len == 0) {
            return "";
        }

        if (isAlreadyNormalized(rawMessage, len)) {
            return rawMessage;
        }

        // Single pass: strip section color codes, collapse ASCII whitespace runs to a single space, and trim.
        StringBuilder out = new StringBuilder(len);
        boolean inWhitespace = false;
        boolean hasOutput = false;
        for (int i = 0; i < len; i++) {
            char c = rawMessage.charAt(i);
            if (c == '\u00A7' && i + 1 < len && isFormatCode(rawMessage.charAt(i + 1))) {
                i++;
                continue;
            }
            if (isRegexWhitespace(c)) {
                inWhitespace = true;
                continue;
            }
            if (inWhitespace && hasOutput) {
                out.append(' ');
            }
            inWhitespace = false;
            hasOutput = true;
            out.append(c);
        }
        return hasOutput ? out.toString() : "";
    }

    private static boolean isAlreadyNormalized(String s, int len) {
        if (isRegexWhitespace(s.charAt(0)) || isRegexWhitespace(s.charAt(len - 1))) {
            return false;
        }
        boolean prevSpace = false;
        for (int i = 0; i < len; i++) {
            char c = s.charAt(i);
            if (c == '\u00A7' && i + 1 < len && isFormatCode(s.charAt(i + 1))) {
                return false;
            }
            if (c == ' ') {
                if (prevSpace) {
                    return false;
                }
                prevSpace = true;
            } else if (isRegexWhitespace(c)) {
                return false;
            } else {
                prevSpace = false;
            }
        }
        return true;
    }

    private static boolean isFormatCode(char c) {
        return (c >= '0' && c <= '9')
                || (c >= 'a' && c <= 'f')
                || (c >= 'A' && c <= 'F')
                || (c >= 'k' && c <= 'o')
                || (c >= 'K' && c <= 'O')
                || c == 'r'
                || c == 'R';
    }

    private static boolean isRegexWhitespace(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\u000B' || c == '\f' || c == '\r';
    }

    private static boolean looksLikePlayerChat(String normalized, String lower) {
        int colonIndex = normalized.indexOf(':');
        if (colonIndex < 0) {
            return false;
        }

        return !lower.startsWith("winner:")
                && !lower.startsWith("winners:")
                && !lower.startsWith("loser:")
                && !lower.startsWith("losers:");
    }

    private static boolean isMatchStartMessage(String lower) {
        return lower.equals("the match has started!")
                || lower.equals("match started!")
                || lower.equals("the game has started!")
                || lower.equals("game started!");
    }

    private static boolean isMatchEndMessage(String normalized) {
        return END_SUMMARY_PATTERN.matcher(normalized).matches()
                || END_BANNER_PATTERN.matcher(normalized).matches()
                || END_SENTENCE_PATTERN.matcher(normalized).matches();
    }

    private static boolean isQueueReturnMessage(String lower) {
        return lower.startsWith("you have been sent to ")
                || lower.startsWith("sending you to ")
                || lower.startsWith("warping you to ")
                || lower.startsWith("connecting you to ")
                || lower.contains(" added to the queue")
                || lower.startsWith("you joined the queue")
                || lower.startsWith("you have joined the queue")
                || lower.startsWith("searching for a match")
                || lower.startsWith("found a match");
    }
}
