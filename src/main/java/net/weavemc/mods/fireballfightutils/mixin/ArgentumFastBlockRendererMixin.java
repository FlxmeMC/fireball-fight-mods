package net.weavemc.mods.fireballfightutils.mixin;

import net.weavemc.mods.fireballfightutils.endstone.EndstoneBootstrapGate;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.rdh.argentum.impl.render.terrain.compile.pipeline.FastBlockRenderer", remap = false)
public abstract class ArgentumFastBlockRendererMixin {
    @Inject(method = "render", at = @At("RETURN"), remap = false, require = 0)
    private void fireballfightutils$onAfterFastBlockRender(CallbackInfo ci) {
        if (EndstoneBootstrapGate.active) {
            EndstoneFeature.restoreArgentumOriginBlock();
        }
    }
}
