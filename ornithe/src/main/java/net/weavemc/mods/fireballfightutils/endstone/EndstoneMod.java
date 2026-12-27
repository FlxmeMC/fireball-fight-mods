package net.weavemc.mods.fireballfightutils.endstone;

import net.minecraft.client.Minecraft;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

public final class EndstoneMod {
    private static final EndstoneCommand COMMAND = new EndstoneCommand();
    private static Boolean lastServerAllowed;

    private EndstoneMod() {
    }

    public static void init() {
        ServerContext.addAllowedChangeListener(EndstoneFeature::refreshActiveState);
        MinecraftClientEvents.READY.register(EndstoneFeature::onClientReady);
        MinecraftClientEvents.TICK_START.register(EndstoneMod::onTickStart);
        MinecraftClientEvents.STOP.register(EndstoneMod::onStop);
    }

    public static EndstoneCommand getCommand() {
        return COMMAND;
    }

    private static void onTickStart(Minecraft mc) {
        EndstoneFeature.clearCompileContextIfNeeded();
        EndstoneFeature.ensureResourceReloadListenerRegistered(mc);
        EndstoneFeature.refreshActiveState();

        boolean allowed = ServerContext.isAllowed();
        if (lastServerAllowed == null) {
            lastServerAllowed = Boolean.valueOf(allowed);
            return;
        }
        if (lastServerAllowed.booleanValue() != allowed) {
            lastServerAllowed = Boolean.valueOf(allowed);
            if (FireballFightConfig.isEndstoneEnabled()) {
                EndstoneFeature.reloadRenderers();
            }
        }
    }

    private static void onStop(Minecraft mc) {
        lastServerAllowed = null;
        EndstoneFeature.clearCompileContextIfNeeded();
        EndstoneFeature.refreshActiveState();
    }
}
