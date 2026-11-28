package net.weavemc.mods.fireballfightutils.servercontext;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.menu.TitleScreen;
import net.minecraft.client.gui.screen.menu.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.menu.multiplayer.DisconnectedScreen;
import net.minecraft.client.gui.screen.menu.multiplayer.MultiplayerScreen;
import net.minecraft.client.options.ServerListEntry;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;

public final class ServerContext {
    private static final ConnectionSession SESSION = new ConnectionSession();
    private static volatile boolean initialized;

    private ServerContext() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        MinecraftClientEvents.TICK_START.register(ServerContext::refresh);
        MinecraftClientEvents.STOP.register(mc -> SESSION.reset());
        initialized = true;
        refresh(Minecraft.getInstance());
    }

    public static boolean isAllowed() {
        refresh(Minecraft.getInstance());
        return SESSION.isAllowed();
    }

    public static String currentAddress() {
        refresh(Minecraft.getInstance());
        return SESSION.activeAddress();
    }

    public static void refresh() {
        refresh(Minecraft.getInstance());
    }

    private static void refresh(Minecraft mc) {
        if (mc == null) {
            SESSION.reset();
            return;
        }

        ServerListEntry serverData = mc.getCurrentServerEntry();
        Screen currentScreen = mc.screen;
        boolean hasWorld = mc.world != null;
        boolean singleplayer = mc.isSingleplayer() || mc.isIntegratedServerRunning();
        boolean terminalDisconnectScreen = isTerminalDisconnectScreen(currentScreen);

        SESSION.update(
                serverData != null ? serverData.ip : null,
                hasWorld,
                singleplayer,
                terminalDisconnectScreen
        );
    }

    private static boolean isTerminalDisconnectScreen(Screen screen) {
        return screen instanceof DisconnectedScreen
                || screen instanceof MultiplayerScreen
                || screen instanceof TitleScreen
                || (screen != null && !(screen instanceof ConnectScreen) && screen.getClass().getSimpleName().contains("Multiplayer"));
    }
}
