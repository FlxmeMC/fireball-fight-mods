package net.weavemc.mods.fireballfightutils.oneconfig;

import net.weavemc.mods.fireballfightutils.FireballFightUtilsOrnithe;
import org.polyfrost.oneconfig.api.hud.v1.HudManager;

public final class FireballFightOneConfigBridge {
    private static FireballFightOneConfig config;
    private static SpawnProtLegacyHud spawnProtHud;
    private static TimerLegacyHud timerHud;

    private FireballFightOneConfigBridge() {
    }

    public static void init() {
        if (config != null) {
            return;
        }
        config = new FireballFightOneConfig();
        config.preload();
        config.initSync();

        try {
            Class.forName("org.polyfrost.oneconfig.api.hud.v1.LegacyHud");
            spawnProtHud = new SpawnProtLegacyHud();
            timerHud = new TimerLegacyHud();
            HudManager.register(spawnProtHud, FireballFightUtilsOrnithe.MOD_ID, "/assets/fireballfightutils/icon.png");
            HudManager.register(timerHud, FireballFightUtilsOrnithe.MOD_ID, "/assets/fireballfightutils/icon.png");
            FireballFightUtilsOrnithe.setOneConfigHudActive(true);
        } catch (Throwable t) {
            System.err.println("[FireballFightUtils] OneConfig LegacyHud registration skipped, using fallback HUD renderer: " + t);
        }
    }
}
