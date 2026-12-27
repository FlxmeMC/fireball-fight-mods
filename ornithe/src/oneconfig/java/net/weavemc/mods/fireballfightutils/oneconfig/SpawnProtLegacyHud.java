package net.weavemc.mods.fireballfightutils.oneconfig;

import kotlin.Pair;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;
import net.weavemc.mods.fireballfightutils.spawnprot.SpawnProtRenderer;
import net.weavemc.mods.fireballfightutils.spawnprot.SpawnProtState;
import org.polyfrost.oneconfig.api.hud.v1.Hud;
import org.polyfrost.oneconfig.api.hud.v1.HudManager;
import org.polyfrost.oneconfig.api.hud.v1.LegacyHud;

public final class SpawnProtLegacyHud extends LegacyHud {
    public SpawnProtLegacyHud() {
        super("fireballfightutils_spawnprot_hud", "SpawnProt Timer", Hud.Category.getCOMBAT());
    }

    @Override
    public float getWidth() {
        return SpawnProtRenderer.getWidth(HudManager.INSTANCE.isEditing());
    }

    @Override
    public float getHeight() {
        return SpawnProtRenderer.getHeight(HudManager.INSTANCE.isEditing());
    }

    @Override
    public void render() {
        boolean editing = HudManager.INSTANCE.isEditing();
        SpawnProtRenderer.renderAtOrigin(editing);
    }

    @Override
    public boolean update() {
        return true;
    }

    @Override
    public boolean shouldShow() {
        return ServerContext.isAllowed()
                && FireballFightConfig.isSpawnProtEnabled()
                && SpawnProtState.isActive();
    }

    @Override
    public boolean showByDefault() {
        return true;
    }

    @Override
    public boolean hasBackground() {
        return false;
    }

    @Override
    public boolean hasBorder() {
        return false;
    }

    @Override
    public boolean canMergeBackground() {
        return false;
    }

    @Override
    public boolean multipleInstancesAllowed() {
        return false;
    }

    @Override
    public boolean deletable() {
        return false;
    }

    @Override
    public Pair<Float, Float> defaultPosition() {
        return new Pair<Float, Float>(
                Float.valueOf(FireballFightConfig.getSpawnProtX()),
                Float.valueOf(FireballFightConfig.getSpawnProtY())
        );
    }
}
