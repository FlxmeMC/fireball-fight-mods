package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.world.RenderChunkRegion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneBootstrapGate;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderChunkRegion.class)
public abstract class RenderChunkRegionMixin {
    @Inject(method = "getBlockState", at = @At("RETURN"))
    private void fireballfightutils$onGetBlockState(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        if (!EndstoneBootstrapGate.active) {
            return;
        }
        BlockState state = cir.getReturnValue();
        if (state != null && state.getBlock() == EndstoneBootstrapGate.endStoneBlock) {
            EndstoneFeature.onWorldViewEndStoneQuery((WorldView) this, pos);
        } else {
            EndstoneFeature.onWorldViewNonEndStoneQuery((WorldView) this);
        }
    }
}
