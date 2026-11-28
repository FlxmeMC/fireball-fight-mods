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

    private static final Pattern FORMATTING_CODE_PATTERN = Pattern.compile("(?i)\\u00a7[0-9A-FK-OR]");
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");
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

        String withoutFormatting = FORMATTING_CODE_PATTERN.matcher(rawMessage).replaceAll("");
        return WHITESPACE_PATTERN.matcher(withoutFormatting).replaceAll(" ").trim();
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
