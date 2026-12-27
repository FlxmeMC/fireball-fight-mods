package net.weavemc.mods.fireballfightutils.endstone;

import net.minecraft.text.Formatting;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.command.CommandChat;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

import java.util.Locale;

public final class EndstoneCommand {
    private final CommandChat chat = new CommandChat(Formatting.GOLD, "EndStone");

    public void execute(String[] args) {
        if (!ServerContext.isAllowed()) {
            chat.error("End Stone Glass works on Minemen Club only.");
            return;
        }

        String action = args.length == 0 ? "toggle" : args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "toggle":
                FireballFightConfig.setEndstoneEnabled(!FireballFightConfig.isEndstoneRawEnabled());
                break;
            case "on":
            case "enable":
                FireballFightConfig.setEndstoneEnabled(true);
                break;
            case "off":
            case "disable":
                FireballFightConfig.setEndstoneEnabled(false);
                break;
            case "status":
                break;
            case "radius":
            case "mode":
                EndstoneMode selected = args.length < 2 ? null : parseMode(args[1]);
                if (selected == null) {
                    sendUsage();
                    return;
                }
                FireballFightConfig.setEndstoneMode(selected);
                break;
            default:
                EndstoneMode shortcut = parseMode(action);
                if (shortcut == null) {
                    sendUsage();
                    return;
                }
                FireballFightConfig.setEndstoneMode(shortcut);
                FireballFightConfig.setEndstoneEnabled(true);
        }
        sendStatus();
    }

    static EndstoneMode parseMode(String raw) {
        switch (raw.toLowerCase(Locale.ROOT)) {
            case "3":
            case "3blocks":
                return EndstoneMode.RADIUS_3;
            case "5":
            case "5blocks":
                return EndstoneMode.RADIUS_5;
            case "always":
            case "all":
                return EndstoneMode.ALWAYS;
            default:
                return null;
        }
    }

    private void sendStatus() {
        String state = FireballFightConfig.isEndstoneEnabled()
                ? Formatting.GREEN + "Enabled"
                : Formatting.RED + "Disabled";
        chat.info("End Stone Glass: " + state + Formatting.GRAY + " (Radius: "
                + Formatting.YELLOW + FireballFightConfig.getEndstoneMode().label() + Formatting.GRAY + ")");
    }

    private void sendUsage() {
        chat.usage("/endstone [on|off|toggle|3|5|always|status]");
    }
}
