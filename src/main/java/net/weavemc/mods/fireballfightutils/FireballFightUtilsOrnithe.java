package net.weavemc.mods.fireballfightutils;

import net.minecraft.client.Minecraft;
import net.minecraft.text.LiteralText;
import net.ornithemc.osl.entrypoints.api.client.ClientModInitializer;
import net.weavemc.mods.fireballfightutils.blockhitsound.BlockhitSoundMod;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneMod;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;
import net.weavemc.mods.fireballfightutils.spawnprot.SpawnProtMod;
import net.weavemc.mods.fireballfightutils.timer.TimerMod;

public final class FireballFightUtilsOrnithe implements ClientModInitializer {
    public static final String MOD_ID = "fireballfightutils";
    public static final String MOD_NAME = "Fireball Fight Utils";

    private static volatile boolean oneConfigHudActive = false;

    @Override
    public void initClient() {
        FireballFightConfig.load();
        ServerContext.init();
        BlockhitSoundMod.init();
        EndstoneMod.init();
        EndstoneFeature.markClientReady();
        SpawnProtMod.init();
        TimerMod.init();
        tryInitOneConfig();
    }

    public static boolean isOneConfigHudActive() {
        return oneConfigHudActive;
    }

    public static void setOneConfigHudActive(boolean active) {
        oneConfigHudActive = active;
    }

    public static void sendClientMessage(String message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gui == null || mc.gui.getChat() == null || message == null) {
            return;
        }
        mc.gui.getChat().addMessage(new LiteralText(message));
    }

    private static void tryInitOneConfig() {
        try {
            Class.forName("org.polyfrost.oneconfig.api.config.v1.Config");
            Class<?> bridgeClass = Class.forName("net.weavemc.mods.fireballfightutils.oneconfig.FireballFightOneConfigBridge");
            bridgeClass.getMethod("init").invoke(null);
        } catch (ClassNotFoundException ignored) {
            // OneConfig is not present in plain Ornithe environments.
        } catch (Throwable t) {
            System.err.println("[FireballFightUtils] Failed to initialize OneConfig integration: " + t);
        }
    }
}
