package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.client.gui.GameGui;
import net.weavemc.mods.fireballfightutils.FireballFightUtilsOrnithe;
import net.weavemc.mods.fireballfightutils.spawnprot.SpawnProtRenderer;
import net.weavemc.mods.fireballfightutils.timer.TimerMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameGui.class)
public abstract class GameGuiMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void fireballfightutils$onRenderHud(float tickDelta, CallbackInfo ci) {
        if (FireballFightUtilsOrnithe.isOneConfigHudActive()) {
            return;
        }
        SpawnProtRenderer.renderStandaloneFallback();
        TimerMod.getRenderer().renderStandaloneFallback();
    }
}
