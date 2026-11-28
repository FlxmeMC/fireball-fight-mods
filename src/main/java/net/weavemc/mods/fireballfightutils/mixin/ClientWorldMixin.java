package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.weavemc.mods.fireballfightutils.endstone.BedHelper;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {
    @Unique
    private boolean fireballfightutils$wasBedBeforeUpdate;

    @Inject(method = "setBlockStateFromPacket", at = @At("HEAD"))
    private void fireballfightutils$capturePreviousBlock(
            BlockPos pos,
            BlockState newState,
            CallbackInfoReturnable<Boolean> cir
    ) {
        ClientWorld self = (ClientWorld) (Object) this;
        BlockState oldState = pos != null ? self.getBlockState(pos) : null;
        Block oldBlock = oldState != null ? oldState.getBlock() : null;
        this.fireballfightutils$wasBedBeforeUpdate = oldBlock == Blocks.BED;
    }

    @Inject(method = "setBlockStateFromPacket", at = @At("RETURN"))
    private void fireballfightutils$refreshNearbyEndstone(
            BlockPos pos,
            BlockState newState,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (pos == null || !EndstoneFeature.isActive()) {
            return;
        }

        Block newBlock = newState != null ? newState.getBlock() : null;
        boolean isBedNow = newBlock == Blocks.BED;

        if (this.fireballfightutils$wasBedBeforeUpdate || isBedNow) {
            ClientWorld self = (ClientWorld) (Object) this;
            self.notifyRegionChanged(
                    BedHelper.getRenderUpdateMin(pos),
                    BedHelper.getRenderUpdateMax(pos)
            );
        }
    }
}
