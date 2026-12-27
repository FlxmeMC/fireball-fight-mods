package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.world.WorldView;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneBootstrapGate;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.rdh.argentum.impl.render.terrain.compile.ArgentumChunkBuildContext", remap = false)
public abstract class ArgentumChunkBuildContextMixin {
    @Inject(method = "beginSection", at = @At("HEAD"), remap = false, require = 0)
    private void fireballfightutils$onBeginSection(
            @Coerce Object renderContext,
            int originX,
            int originY,
            int originZ,
            CallbackInfo ci
    ) {
        if (!EndstoneBootstrapGate.active) {
            EndstoneFeature.clearCompileContextIfNeeded();
            return;
        }
        if (renderContext instanceof WorldView) {
            EndstoneFeature.beginArgentumSection((WorldView) renderContext, originX, originY, originZ);
        } else {
            EndstoneFeature.clearCompileContextIfNeeded();
        }
    }

    @Inject(method = "finishSection", at = @At("RETURN"), remap = false, require = 0)
    private void fireballfightutils$onFinishSection(@Coerce Object buffers, CallbackInfo ci) {
        EndstoneFeature.clearCompileContextIfNeeded();
    }
}
