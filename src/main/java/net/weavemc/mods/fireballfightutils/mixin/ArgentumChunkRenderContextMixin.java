package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.block.state.BlockState;
import net.minecraft.world.WorldView;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneBootstrapGate;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.rdh.argentum.impl.world.cloned.ChunkRenderContext", remap = false)
public abstract class ArgentumChunkRenderContextMixin {
    @Inject(method = "getOriginBlockState", at = @At("RETURN"), remap = false, require = 0)
    private void fireballfightutils$onGetOriginBlockState(
            int localX,
            int localY,
            int localZ,
            CallbackInfoReturnable<?> cir
    ) {
        if (!EndstoneBootstrapGate.active) {
            return;
        }
        Object rv = cir.getReturnValue();
        if (rv == null) {
            EndstoneFeature.onArgentumOriginBlock((WorldView) this, localX, localY, localZ, false);
        } else if (rv instanceof BlockState) {
            boolean isEndStone = ((BlockState) rv).getBlock() == EndstoneBootstrapGate.endStoneBlock;
            EndstoneFeature.onArgentumOriginBlock((WorldView) this, localX, localY, localZ, isEndStone);
        } else {
            EndstoneFeature.onArgentumOriginBlock((WorldView) this, localX, localY, localZ);
        }
    }

    @Inject(method = "getBlockState", at = @At("RETURN"), remap = false, require = 0)
    private void fireballfightutils$onGetBlockState(
            int worldX,
            int worldY,
            int worldZ,
            CallbackInfoReturnable<?> cir
    ) {
        if (!EndstoneBootstrapGate.active) {
            return;
        }
        Object rv = cir.getReturnValue();
        if (rv == null) {
            EndstoneFeature.onArgentumWorldBlockQuery((WorldView) this, worldX, worldY, worldZ, false);
        } else if (rv instanceof BlockState) {
            boolean isEndStone = ((BlockState) rv).getBlock() == EndstoneBootstrapGate.endStoneBlock;
            EndstoneFeature.onArgentumWorldBlockQuery((WorldView) this, worldX, worldY, worldZ, isEndStone);
        } else {
            EndstoneFeature.onArgentumWorldBlockQuery((WorldView) this, worldX, worldY, worldZ);
        }
    }
}
