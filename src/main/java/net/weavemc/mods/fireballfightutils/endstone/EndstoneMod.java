package net.weavemc.mods.fireballfightutils.endstone;

import net.minecraft.client.Minecraft;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

public final class EndstoneMod {
    private static final EndstoneCommand COMMAND = new EndstoneCommand();
    private static Boolean lastServerAllowed;

    private EndstoneMod() {
    }

    public static void init() {
        MinecraftClientEvents.TICK_START.register(EndstoneMod::onTickStart);
    }

    public static EndstoneCommand getCommand() {
        return COMMAND;
    }

    private static void onTickStart(Minecraft mc) {
        boolean allowed = ServerContext.isAllowed();
        if (lastServerAllowed == null) {
            lastServerAllowed = Boolean.valueOf(allowed);
            return;
        }
        if (lastServerAllowed.booleanValue() != allowed) {
            lastServerAllowed = Boolean.valueOf(allowed);
            EndstoneFeature.reloadRenderers();
        }
    }
}
