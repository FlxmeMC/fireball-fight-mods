package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.endstone.BedHelper;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneBootstrapGate;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneMode;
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
        this.fireballfightutils$wasBedBeforeUpdate = false;
        if (!EndstoneBootstrapGate.active || pos == null || !FireballFightConfig.getEndstoneMode().requiresBedCheck()) {
            return;
        }
        ClientWorld self = (ClientWorld) (Object) this;
        BlockState oldState = self.getBlockState(pos);
        Block oldBlock = oldState != null ? oldState.getBlock() : null;
        this.fireballfightutils$wasBedBeforeUpdate = oldBlock == Blocks.BED;
    }

    @Inject(method = "setBlockStateFromPacket", at = @At("RETURN"))
    private void fireballfightutils$refreshNearbyEndstone(
            BlockPos pos,
            BlockState newState,
            CallbackInfoReturnable<Boolean> cir
    ) {
        boolean wasBed = this.fireballfightutils$wasBedBeforeUpdate;
        this.fireballfightutils$wasBedBeforeUpdate = false;
        if (!EndstoneBootstrapGate.active || pos == null || !cir.getReturnValueZ()) {
            return;
        }

        EndstoneMode mode = FireballFightConfig.getEndstoneMode();
        if (!mode.requiresBedCheck()) {
            return;
        }

        Block newBlock = newState != null ? newState.getBlock() : null;
        boolean isBedNow = newBlock == Blocks.BED;

        if (wasBed != isBedNow) {
            int range = BedHelper.getRenderUpdateRange(mode);
            int x = pos.getX();
            int y = pos.getY();
            int z = pos.getZ();
            ClientWorld self = (ClientWorld) (Object) this;
            self.notifyRegionChanged(
                    x - range,
                    Math.max(0, y - range),
                    z - range,
                    x + range,
                    Math.min(255, y + range),
                    z + range
            );
        }
    }
}
