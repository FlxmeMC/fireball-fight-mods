package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.client.render.world.ChunkCompileTask;
import net.minecraft.client.render.world.RenderChunk;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderChunk.class)
public abstract class RenderChunkMixin {
    @Inject(method = "compile", at = @At("RETURN"))
    private void fireballfightutils$onCompileReturn(float x, float y, float z, ChunkCompileTask task, CallbackInfo ci) {
        EndstoneFeature.clearCompileContext();
    }
}
