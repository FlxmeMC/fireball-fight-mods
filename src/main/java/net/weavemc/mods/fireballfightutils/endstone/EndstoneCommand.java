package net.weavemc.mods.fireballfightutils.endstone;

import net.minecraft.text.Formatting;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.FireballFightUtilsOrnithe;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

import java.util.Locale;

public final class EndstoneCommand {
    private static final String PREFIX = Formatting.DARK_GRAY + "[" + Formatting.GOLD + "EndStone" + Formatting.DARK_GRAY + "] " + Formatting.RESET;

    public void execute(String[] args) {
        if (!ServerContext.isAllowed()) {
            sendChat(Formatting.RED + "End Stone Glass works on Minemen Club only.");
            return;
        }

        if (args.length == 0) {
            boolean enabled = !FireballFightConfig.isEndstoneRawEnabled();
            FireballFightConfig.setEndstoneEnabled(enabled);
            sendStatus();
            return;
        }

        String sub = args[0].trim().toLowerCase(Locale.ROOT);
        if ("on".equals(sub) || "enable".equals(sub)) {
            FireballFightConfig.setEndstoneEnabled(true);
            sendStatus();
        } else if ("off".equals(sub) || "disable".equals(sub)) {
            FireballFightConfig.setEndstoneEnabled(false);
            sendStatus();
        } else if ("toggle".equals(sub)) {
            FireballFightConfig.setEndstoneEnabled(!FireballFightConfig.isEndstoneRawEnabled());
            sendStatus();
        } else if ("3".equals(sub) || "3blocks".equals(sub)) {
            FireballFightConfig.setEndstoneMode(EndstoneMode.RADIUS_3);
            FireballFightConfig.setEndstoneEnabled(true);
            sendStatus();
        } else if ("5".equals(sub) || "5blocks".equals(sub)) {
            FireballFightConfig.setEndstoneMode(EndstoneMode.RADIUS_5);
            FireballFightConfig.setEndstoneEnabled(true);
            sendStatus();
        } else if ("always".equals(sub) || "all".equals(sub)) {
            FireballFightConfig.setEndstoneMode(EndstoneMode.ALWAYS);
            FireballFightConfig.setEndstoneEnabled(true);
            sendStatus();
        } else if ("radius".equals(sub) || "mode".equals(sub)) {
            if (args.length < 2) {
                sendUsage();
                return;
            }
            applyModeArg(args[1]);
        } else if ("status".equals(sub)) {
            sendStatus();
        } else {
            sendUsage();
        }
    }

    private void applyModeArg(String rawMode) {
        String normalized = rawMode.trim().toLowerCase(Locale.ROOT);
        if ("3".equals(normalized)) {
            FireballFightConfig.setEndstoneMode(EndstoneMode.RADIUS_3);
            sendStatus();
        } else if ("5".equals(normalized)) {
            FireballFightConfig.setEndstoneMode(EndstoneMode.RADIUS_5);
            sendStatus();
        } else if ("always".equals(normalized) || "all".equals(normalized)) {
            FireballFightConfig.setEndstoneMode(EndstoneMode.ALWAYS);
            sendStatus();
        } else {
            sendUsage();
        }
    }

    private void sendStatus() {
        String state = FireballFightConfig.isEndstoneEnabled()
                ? Formatting.GREEN + "Enabled"
                : Formatting.RED + "Disabled";
        String mode = Formatting.YELLOW + FireballFightConfig.getEndstoneMode().label();
        sendChat(Formatting.GRAY + "End Stone Glass: " + state + Formatting.GRAY + " (Radius: " + mode + Formatting.GRAY + ")");
    }

    private void sendUsage() {
        sendChat(Formatting.YELLOW + "Usage: /endstone [on|off|toggle|3|5|always|status]");
    }

    private void sendChat(String message) {
        FireballFightUtilsOrnithe.sendClientMessage(PREFIX + message);
    }
}
