package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.client.render.world.ChunkCompileTask;
import net.minecraft.client.render.world.RenderChunk;
import net.minecraft.util.math.BlockPos;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneBootstrapGate;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderChunk.class)
public abstract class RenderChunkMixin {
    @Inject(method = "compile", at = @At("HEAD"))
    private void fireballfightutils$onCompileHead(float x, float y, float z, ChunkCompileTask task, CallbackInfo ci) {
        if (!EndstoneBootstrapGate.active) {
            EndstoneFeature.clearCompileContextIfNeeded();
            return;
        }
        BlockPos origin = ((RenderChunk) (Object) this).getOrigin();
        if (origin != null) {
            EndstoneFeature.beginVanillaSection(origin.getX(), origin.getY(), origin.getZ());
        } else {
            EndstoneFeature.clearCompileContextIfNeeded();
        }
    }

    @Inject(method = "compile", at = @At("RETURN"))
    private void fireballfightutils$onCompileReturn(float x, float y, float z, ChunkCompileTask task, CallbackInfo ci) {
        EndstoneFeature.clearCompileContextIfNeeded();
    }
}
