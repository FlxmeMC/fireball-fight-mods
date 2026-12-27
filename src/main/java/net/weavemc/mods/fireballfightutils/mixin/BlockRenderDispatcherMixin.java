package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.block.BlockRenderDispatcher;
import net.minecraft.client.render.model.block.BakedModel;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneBootstrapGate;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockRenderDispatcher.class)
public abstract class BlockRenderDispatcherMixin {
    @Inject(
            method = "getModel(Lnet/minecraft/block/state/BlockState;Lnet/minecraft/world/WorldView;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/client/render/model/block/BakedModel;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void fireballfightutils$onGetModel(
            BlockState state,
            WorldView world,
            BlockPos pos,
            CallbackInfoReturnable<BakedModel> cir
    ) {
        if (!EndstoneBootstrapGate.active || state == null) {
            return;
        }
        if (state.getBlock() == EndstoneBootstrapGate.endStoneBlock && EndstoneFeature.shouldTreatAsGlass(world, pos)) {
            cir.setReturnValue(EndstoneFeature.getReplacementModel(cir.getReturnValue()));
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/block/state/BlockState;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/world/WorldView;Lnet/minecraft/client/render/vertex/BufferBuilder;)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/util/crash/CrashReport;of(Ljava/lang/Throwable;Ljava/lang/String;)Lnet/minecraft/util/crash/CrashReport;"
            )
    )
    private void fireballfightutils$onRenderCrash(
            BlockState state,
            BlockPos pos,
            WorldView world,
            BufferBuilder buffer,
            CallbackInfoReturnable<Boolean> cir
    ) {
        EndstoneFeature.clearCompileContextIfNeeded();
    }
}
