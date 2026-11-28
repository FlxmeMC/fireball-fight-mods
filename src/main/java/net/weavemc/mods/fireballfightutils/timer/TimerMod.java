package net.weavemc.mods.fireballfightutils.timer;

import net.minecraft.client.Minecraft;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.PlayerMoveS2CPacket;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

public final class TimerMod {
    private static final TimerState STATE = new TimerState();
    private static final TimerRenderer RENDERER = new TimerRenderer(STATE);
    private static final TimerCommand COMMAND = new TimerCommand(STATE);
    private static boolean hadWorld;

    private TimerMod() {
    }

    public static void init() {
        MinecraftClientEvents.TICK_START.register(TimerMod::onTickStart);
    }

    public static TimerState getState() {
        return STATE;
    }

    public static TimerRenderer getRenderer() {
        return RENDERER;
    }

    public static TimerCommand getCommand() {
        return COMMAND;
    }

    private static void onTickStart(Minecraft mc) {
        if (mc == null) {
            return;
        }
        boolean hasWorld = mc.world != null && mc.player != null;
        if (!hasWorld) {
            if (hadWorld) {
                STATE.reset();
            }
            hadWorld = false;
            return;
        }
        hadWorld = true;

        if (!ServerContext.isAllowed() || !FireballFightConfig.isTimerEnabled()) {
            STATE.reset();
            return;
        }
        STATE.tick();
    }

    public static void onChatMessage(String unformattedText) {
        if (!ServerContext.isAllowed() || !FireballFightConfig.isTimerEnabled()) {
            STATE.reset();
            return;
        }
        MatchLifecycleParser.Signal signal = MatchLifecycleParser.classifyChatMessage(unformattedText);
        if (signal == MatchLifecycleParser.Signal.START) {
            STATE.startAutomatic();
        } else if (signal == MatchLifecycleParser.Signal.END) {
            STATE.stopAutomaticForMatchEnd();
        } else if (signal == MatchLifecycleParser.Signal.CLEAR) {
            STATE.reset();
        }
    }

    public static void onPacketReceive(Packet<?> packet) {
        if (!ServerContext.isAllowed() || !FireballFightConfig.isTimerEnabled()) {
            return;
        }
        if (packet instanceof PlayerMoveS2CPacket) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null) {
                mc.executeTask(new Runnable() {
                    @Override
                    public void run() {
                        STATE.onPostMatchTeleport();
                    }
                });
            }
        }
    }
}
