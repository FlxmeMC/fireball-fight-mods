package net.weavemc.mods.fireballfightutils.endstone;

import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.WorldGeneratorType;

public final class GlassLightingBlockAccess implements WorldView {
    private final WorldView delegate;
    private final BlockPos glassPos;

    public GlassLightingBlockAccess(WorldView delegate, BlockPos glassPos) {
        this.delegate = delegate;
        this.glassPos = glassPos != null ? new BlockPos(glassPos) : null;
    }

    public WorldView getDelegate() {
        return delegate;
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return delegate.getBlockEntity(pos);
    }

    @Override
    public int getLightColor(BlockPos pos, int lightValue) {
        return delegate.getLightColor(pos, lightValue);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        BlockState state = delegate.getBlockState(pos);
        if (state != null && state.getBlock() == Blocks.END_STONE) {
            if ((glassPos != null && glassPos.equals(pos)) || EndstoneFeature.shouldTreatAsGlass(delegate, pos)) {
                return Blocks.GLASS.defaultState();
            }
        }
        return state;
    }

    @Override
    public boolean isAir(BlockPos pos) {
        return delegate.isAir(pos);
    }

    @Override
    public Biome getBiome(BlockPos pos) {
        return delegate.getBiome(pos);
    }

    @Override
    public boolean isEmpty() {
        return delegate.isEmpty();
    }

    @Override
    public int getDirectSignal(BlockPos pos, Direction direction) {
        return delegate.getDirectSignal(pos, direction);
    }

    @Override
    public WorldGeneratorType getGeneratorType() {
        return delegate.getGeneratorType();
    }
}
