package net.weavemc.mods.fireballfightutils.oneconfig;

import kotlin.Pair;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Window;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;
import net.weavemc.mods.fireballfightutils.timer.TimerMod;
import org.polyfrost.oneconfig.api.hud.v1.Hud;
import org.polyfrost.oneconfig.api.hud.v1.HudManager;
import org.polyfrost.oneconfig.api.hud.v1.LegacyHud;

public final class TimerLegacyHud extends LegacyHud {
    public TimerLegacyHud() {
        super("fireballfightutils_timer_hud", "Match Timer", Hud.Category.getINFO());
    }

    @Override
    public float getWidth() {
        return TimerMod.getRenderer().getWidth(HudManager.INSTANCE.isEditing());
    }

    @Override
    public float getHeight() {
        return TimerMod.getRenderer().getHeight();
    }

    @Override
    public void render() {
        boolean editing = HudManager.INSTANCE.isEditing();
        TimerMod.getRenderer().renderAtOrigin(editing);
    }

    @Override
    public boolean update() {
        return true;
    }

    @Override
    public boolean shouldShow() {
        return ServerContext.isAllowed()
                && FireballFightConfig.isTimerEnabled()
                && TimerMod.getState().isVisible();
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
        float x = FireballFightConfig.getTimerX();
        float y = FireballFightConfig.getTimerY();
        if (FireballFightConfig.isTimerCentered()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.width > 0 && mc.height > 0) {
                Window window = new Window(mc);
                x = Math.max(0.0F, ((float) window.getScaledWidth() - getWidth()) / 2.0F);
            } else {
                x = 200.0F;
            }
        }
        return new Pair<Float, Float>(Float.valueOf(x), Float.valueOf(y));
    }
}
