package net.weavemc.mods.fireballfightutils.endstone;

import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;

public final class BedHelper {
    public static final int MAX_BED_RADIUS = 5;

    public interface CoordinatePredicate {
        boolean test(int x, int y, int z);
    }

    private BedHelper() {
    }

    public static boolean isNearBed(WorldView world, BlockPos origin, int radius) {
        if (world == null || origin == null || radius <= 0) {
            return false;
        }

        final BlockPos.Mutable mutablePos = new BlockPos.Mutable();
        return isNearBed(origin.getX(), origin.getY(), origin.getZ(), radius, new CoordinatePredicate() {
            @Override
            public boolean test(int x, int y, int z) {
                mutablePos.set(x, y, z);
                BlockState state = world.getBlockState(mutablePos);
                return state != null && state.getBlock() == Blocks.BED;
            }
        });
    }

    public static boolean isNearBed(int originX, int originY, int originZ, int radius, CoordinatePredicate isBedAt) {
        if (isBedAt == null || radius <= 0) {
            return false;
        }

        int minY = Math.max(0, originY - radius);
        int maxY = Math.min(255, originY + radius);

        for (int x = originX - radius; x <= originX + radius; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = originZ - radius; z <= originZ + radius; z++) {
                    if (isBedAt.test(x, y, z)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public static BlockPos getRenderUpdateMin(BlockPos pos) {
        return pos.add(-(MAX_BED_RADIUS + 1), -(MAX_BED_RADIUS + 1), -(MAX_BED_RADIUS + 1));
    }

    public static BlockPos getRenderUpdateMax(BlockPos pos) {
        return pos.add(MAX_BED_RADIUS + 1, MAX_BED_RADIUS + 1, MAX_BED_RADIUS + 1);
    }
}
