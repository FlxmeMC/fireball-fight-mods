package net.weavemc.mods.fireballfightutils.timer;

import net.minecraft.text.Formatting;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.command.CommandChat;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

import java.util.Locale;

public final class TimerCommand {
    private final CommandChat chat = new CommandChat(Formatting.AQUA, "Timer");
    private final TimerState state;

    public TimerCommand(TimerState state) {
        this.state = state;
    }

    public void execute(String[] args) {
        if (!ServerContext.isAllowed()) {
            state.reset();
            chat.error("Timer works on Minemen Club only.");
            return;
        }
        if (!FireballFightConfig.isTimerEnabled()) {
            state.reset();
            chat.error("Timer is disabled in Fireball Fight Utils settings.");
            return;
        }

        String action = args.length == 0 ? "toggle" : args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "toggle":
                if (state.toggle()) {
                    chat.success("Started.");
                } else {
                    sendStopped();
                }
                break;
            case "start":
                state.start();
                chat.success("Started from 00:00.000.");
                break;
            case "stop":
                state.stop();
                sendStopped();
                break;
            case "reset":
            case "clear":
            case "hide":
                state.reset();
                chat.info("Cleared.");
                break;
            default:
                chat.usage("/timer [start|stop|reset]");
        }
    }

    private void sendStopped() {
        chat.send(Formatting.YELLOW + "Stopped at " + Formatting.AQUA
                + TimerText.formatElapsed(state.getElapsedMillis()) + Formatting.YELLOW + ".");
    }
}
