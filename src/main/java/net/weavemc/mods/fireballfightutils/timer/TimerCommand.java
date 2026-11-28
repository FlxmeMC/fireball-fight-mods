package net.weavemc.mods.fireballfightutils.timer;

import net.minecraft.text.Formatting;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.FireballFightUtilsOrnithe;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

import java.util.Locale;

public final class TimerCommand {
    private static final String PREFIX = Formatting.DARK_GRAY + "[" + Formatting.AQUA + "Timer" + Formatting.DARK_GRAY + "] " + Formatting.RESET;

    private final TimerState state;

    public TimerCommand(TimerState state) {
        this.state = state;
    }

    public void execute(String[] args) {
        if (!ServerContext.isAllowed()) {
            state.reset();
            sendChat(Formatting.RED + "Timer works on Minemen Club only.");
            return;
        }

        if (!FireballFightConfig.isTimerEnabled()) {
            state.reset();
            sendChat(Formatting.RED + "Timer is disabled in Fireball Fight Utils settings.");
            return;
        }

        if (args.length == 0 || "toggle".equalsIgnoreCase(args[0])) {
            boolean running = state.toggle();
            if (running) {
                sendChat(Formatting.GREEN + "Started.");
            } else {
                sendChat(Formatting.YELLOW + "Stopped at " + Formatting.AQUA + TimerText.formatElapsed(state.getElapsedMillis()) + Formatting.YELLOW + ".");
            }
            return;
        }

        String action = args[0].toLowerCase(Locale.ROOT);
        if ("start".equals(action)) {
            state.start();
            sendChat(Formatting.GREEN + "Started from 00:00.000.");
        } else if ("stop".equals(action)) {
            state.stop();
            sendChat(Formatting.YELLOW + "Stopped at " + Formatting.AQUA + TimerText.formatElapsed(state.getElapsedMillis()) + Formatting.YELLOW + ".");
        } else if ("reset".equals(action) || "clear".equals(action) || "hide".equals(action)) {
            state.reset();
            sendChat(Formatting.GRAY + "Cleared.");
        } else {
            sendChat(Formatting.RED + "Usage: /timer [start|stop|reset]");
        }
    }

    private void sendChat(String message) {
        FireballFightUtilsOrnithe.sendClientMessage(PREFIX + message);
    }
}
