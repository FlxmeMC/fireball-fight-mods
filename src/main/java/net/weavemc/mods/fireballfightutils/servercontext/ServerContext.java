package net.weavemc.mods.fireballfightutils.servercontext;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.menu.TitleScreen;
import net.minecraft.client.gui.screen.menu.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.menu.multiplayer.DisconnectedScreen;
import net.minecraft.client.gui.screen.menu.multiplayer.MultiplayerScreen;
import net.minecraft.client.options.ServerListEntry;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ServerContext {
    private static final ConnectionSession SESSION = new ConnectionSession();
    private static final List<Runnable> ALLOWED_CHANGE_LISTENERS = new CopyOnWriteArrayList<Runnable>();
    private static volatile boolean initialized;
    private static volatile boolean allowed;
    private static volatile String activeAddress;

    private ServerContext() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        MinecraftClientEvents.TICK_START.register(ServerContext::refresh);
        MinecraftClientEvents.STOP.register(mc -> reset());
        initialized = true;
        refresh(Minecraft.getInstance());
    }

    public static void addAllowedChangeListener(Runnable listener) {
        if (listener != null) {
            ALLOWED_CHANGE_LISTENERS.add(listener);
        }
    }

    public static boolean isAllowed() {
        return allowed;
    }

    public static String currentAddress() {
        return activeAddress;
    }

    public static void refresh() {
        refresh(Minecraft.getInstance());
    }

    private static void reset() {
        SESSION.reset();
        publishSessionState();
    }

    private static void refresh(Minecraft mc) {
        if (mc == null) {
            reset();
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
        publishSessionState();
    }

    private static void publishSessionState() {
        boolean prevAllowed = allowed;
        boolean nextAllowed = SESSION.isAllowed();
        activeAddress = SESSION.activeAddress();
        allowed = nextAllowed;
        if (prevAllowed != nextAllowed) {
            for (Runnable listener : ALLOWED_CHANGE_LISTENERS) {
                try {
                    listener.run();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static boolean isTerminalDisconnectScreen(Screen screen) {
        return screen instanceof DisconnectedScreen
                || screen instanceof MultiplayerScreen
                || screen instanceof TitleScreen
                || (screen != null && !(screen instanceof ConnectScreen) && screen.getClass().getSimpleName().contains("Multiplayer"));
    }
}
