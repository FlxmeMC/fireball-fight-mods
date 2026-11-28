package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.world.RenderChunkRegion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderChunkRegion.class)
public abstract class RenderChunkRegionMixin {
    @Inject(method = "getBlockState", at = @At("HEAD"))
    private void fireballfightutils$onGetBlockState(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        EndstoneFeature.onWorldViewQuery((WorldView) this, pos);
    }
}
