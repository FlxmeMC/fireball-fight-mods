package net.weavemc.mods.fireballfightutils.command;

import net.minecraft.text.Formatting;
import net.weavemc.mods.fireballfightutils.FireballFightUtilsOrnithe;

/** Prints local chat feedback behind a "[Name]" prefix. */
public final class CommandChat {
    private final String prefix;

    public CommandChat(Formatting color, String name) {
        this.prefix = Formatting.DARK_GRAY + "[" + color + name + Formatting.DARK_GRAY + "] " + Formatting.RESET;
    }

    public void info(String message) {
        send(Formatting.GRAY + message);
    }

    public void success(String message) {
        send(Formatting.GREEN + message);
    }

    public void error(String message) {
        send(Formatting.RED + message);
    }

    public void usage(String usage) {
        send(Formatting.YELLOW + "Usage: " + usage);
    }

    public void send(String message) {
        FireballFightUtilsOrnithe.sendClientMessage(prefix + message);
    }
}
