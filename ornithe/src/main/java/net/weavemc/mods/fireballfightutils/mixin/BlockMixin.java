package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.block.Block;
import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldView;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneBootstrapGate;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public abstract class BlockMixin {
    @Inject(method = "getRenderLayer", at = @At("HEAD"), cancellable = true)
    private void fireballfightutils$getRenderLayer(CallbackInfoReturnable<BlockLayer> cir) {
        if (EndstoneBootstrapGate.active
                && (Object) this == EndstoneBootstrapGate.endStoneBlock
                && EndstoneFeature.isCurrentCompilePosGlassEndstone()) {
            cir.setReturnValue(EndstoneFeature.getEffectiveRenderLayer());
        }
    }

    @Inject(method = "isSolidRender", at = @At("HEAD"), cancellable = true)
    private void fireballfightutils$isSolidRender(CallbackInfoReturnable<Boolean> cir) {
        if (EndstoneBootstrapGate.active
                && (Object) this == EndstoneBootstrapGate.endStoneBlock
                && EndstoneFeature.isCurrentCompilePosGlassEndstone()) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }

    @Inject(method = "isCube", at = @At("HEAD"), cancellable = true)
    private void fireballfightutils$isCube(CallbackInfoReturnable<Boolean> cir) {
        if (EndstoneBootstrapGate.active
                && (Object) this == EndstoneBootstrapGate.endStoneBlock
                && EndstoneFeature.isCurrentCompilePosGlassEndstone()) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }

    @Inject(method = "isOpaque", at = @At("HEAD"), cancellable = true)
    private void fireballfightutils$isOpaque(CallbackInfoReturnable<Boolean> cir) {
        if (EndstoneBootstrapGate.active
                && (Object) this == EndstoneBootstrapGate.endStoneBlock
                && EndstoneFeature.isCurrentCompilePosGlassEndstone()) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }

    @Inject(method = "isTranslucent", at = @At("HEAD"), cancellable = true)
    private void fireballfightutils$isTranslucent(CallbackInfoReturnable<Boolean> cir) {
        if (EndstoneBootstrapGate.active
                && (Object) this == EndstoneBootstrapGate.endStoneBlock
                && EndstoneFeature.isCurrentCompilePosGlassEndstone()) {
            cir.setReturnValue(Boolean.TRUE);
        }
    }

    @Inject(method = "getOpacity", at = @At("HEAD"), cancellable = true)
    private void fireballfightutils$getOpacity(CallbackInfoReturnable<Integer> cir) {
        if (EndstoneBootstrapGate.active
                && (Object) this == EndstoneBootstrapGate.endStoneBlock
                && EndstoneFeature.isCurrentCompilePosGlassEndstone()) {
            cir.setReturnValue(Integer.valueOf(0));
        }
    }

    @Inject(method = "getAmbientOcclusionLight", at = @At("HEAD"), cancellable = true)
    private void fireballfightutils$getAmbientOcclusionLight(CallbackInfoReturnable<Float> cir) {
        if (EndstoneBootstrapGate.active
                && (Object) this == EndstoneBootstrapGate.endStoneBlock
                && EndstoneFeature.isCurrentCompilePosGlassEndstone()) {
            cir.setReturnValue(Float.valueOf(1.0F));
        }
    }

    @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
    private void fireballfightutils$shouldRenderFace(
            WorldView world,
            BlockPos pos,
            Direction side,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!EndstoneBootstrapGate.active) {
            return;
        }
        int decision = EndstoneFeature.shouldSideBeRenderedCode((Block) (Object) this, world, pos, side);
        if (decision != 0) {
            cir.setReturnValue(decision > 0 ? Boolean.TRUE : Boolean.FALSE);
        }
    }
}
