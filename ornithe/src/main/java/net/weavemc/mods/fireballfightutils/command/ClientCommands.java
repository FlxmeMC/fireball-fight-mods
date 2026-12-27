package net.weavemc.mods.fireballfightutils.command;

import net.weavemc.mods.fireballfightutils.endstone.EndstoneMod;
import net.weavemc.mods.fireballfightutils.timer.TimerMod;

import java.util.Arrays;
import java.util.Locale;

/** Routes outgoing chat to the mod's client-side commands. */
public final class ClientCommands {
    private static final FbfCommand FBF = new FbfCommand();

    private ClientCommands() {
    }

    /** Returns true if the message was one of ours and must not be sent to the server. */
    public static boolean dispatch(String message) {
        String[] parts = parse(message);
        if (parts == null) {
            return false;
        }

        String[] args = tail(parts);
        switch (parts[0].toLowerCase(Locale.ROOT)) {
            case "fbf":
                FBF.execute(args);
                return true;
            case "timer":
                TimerMod.getCommand().execute(args);
                return true;
            case "endstone":
                EndstoneMod.getCommand().execute(args);
                return true;
            default:
                return false;
        }
    }

    /** Splits "/name arg arg" into its words, or returns null if the message is not a command. */
    static String[] parse(String message) {
        if (message == null) {
            return null;
        }
        String trimmed = message.trim();
        if (trimmed.length() < 2 || trimmed.charAt(0) != '/' || Character.isWhitespace(trimmed.charAt(1))) {
            return null;
        }
        return trimmed.substring(1).split("\\s+");
    }

    static String[] tail(String[] words) {
        return words.length <= 1 ? new String[0] : Arrays.copyOfRange(words, 1, words.length);
    }
}
