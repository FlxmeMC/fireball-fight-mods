package net.weavemc.mods.fireballfightutils.endstone;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldRegion;
import net.minecraft.world.WorldView;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.WorldChunkSection;
import net.weavemc.mods.fireballfightutils.mixin.WorldRegionAccessor;

public final class BedHelper {
    private static volatile int cachedBedBlockId = -1;

    public interface CoordinatePredicate {
        boolean test(int x, int y, int z);
    }

    private BedHelper() {
    }

    public static int getBedBlockId() {
        int id = cachedBedBlockId;
        if (id >= 0) {
            return id;
        }
        return initBedBlockId();
    }

    public static int initBedBlockId() {
        if (Blocks.BED == null) {
            return -1;
        }
        int id = Block.getId(Blocks.BED);
        if (id >= 0) {
            cachedBedBlockId = id;
        }
        return id;
    }

    public static boolean isNearBed(
            WorldView world,
            int originX,
            int originY,
            int originZ,
            int radius,
            BlockPos.Mutable scratchPos
    ) {
        if (world == null || radius <= 0) {
            return false;
        }

        int minX = originX - radius;
        int maxX = originX + radius;
        int minY = Math.max(0, originY - radius);
        int maxY = Math.min(255, originY + radius);
        int minZ = originZ - radius;
        int maxZ = originZ + radius;
        if (minY > maxY) {
            return false;
        }

        int bedBlockId = getBedBlockId();
        if (bedBlockId >= 0) {
            if (world instanceof WorldRegion) {
                return hasBedInWorldRegion(
                        (WorldRegion) world,
                        minX, maxX,
                        minY, maxY,
                        minZ, maxZ,
                        bedBlockId,
                        scratchPos
                );
            }
            if (world instanceof World) {
                return hasBedInWorld(
                        (World) world,
                        minX, maxX,
                        minY, maxY,
                        minZ, maxZ,
                        bedBlockId
                );
            }
        }

        return hasBedInGenericWorldView(world, minX, maxX, minY, maxY, minZ, maxZ, scratchPos);
    }

    public static boolean isNearBed(int originX, int originY, int originZ, int radius, CoordinatePredicate isBedAt) {
        if (isBedAt == null || radius <= 0) {
            return false;
        }

        int minY = Math.max(0, originY - radius);
        int maxY = Math.min(255, originY + radius);
        if (minY > maxY) {
            return false;
        }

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

    public static int getRenderUpdateRange(EndstoneMode mode) {
        if (mode == null || !mode.requiresBedCheck()) {
            return 0;
        }
        return mode.radius() + 1;
    }

    private static boolean hasBedInWorldRegion(
            WorldRegion region,
            int minX, int maxX,
            int minY, int maxY,
            int minZ, int maxZ,
            int bedBlockId,
            BlockPos.Mutable scratchPos
    ) {
        WorldRegionAccessor accessor = (WorldRegionAccessor) region;
        int baseChunkX = accessor.getChunkX();
        int baseChunkZ = accessor.getChunkZ();
        WorldChunk[][] chunks = accessor.getChunks();

        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;
        int minSectionY = minY >> 4;
        int maxSectionY = maxY >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            int chunkWorldX = cx << 4;
            int lx0 = Math.max(0, minX - chunkWorldX);
            int lx1 = Math.min(15, maxX - chunkWorldX);
            int ix = cx - baseChunkX;
            WorldChunk[] col = (chunks != null && ix >= 0 && ix < chunks.length) ? chunks[ix] : null;
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                int chunkWorldZ = cz << 4;
                int lz0 = Math.max(0, minZ - chunkWorldZ);
                int lz1 = Math.min(15, maxZ - chunkWorldZ);
                int iz = cz - baseChunkZ;
                if (col != null && iz >= 0 && iz < col.length) {
                    WorldChunk chunk = col[iz];
                    if (chunk != null && hasBedInChunk(chunk, lx0, lx1, lz0, lz1, minY, maxY, minSectionY, maxSectionY, bedBlockId)) {
                        return true;
                    }
                } else {
                    World underlying = accessor.getWorld();
                    if (underlying != null && hasBedInGenericWorldView(
                            underlying,
                            chunkWorldX + lx0, chunkWorldX + lx1,
                            minY, maxY,
                            chunkWorldZ + lz0, chunkWorldZ + lz1,
                            scratchPos
                    )) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasBedInWorld(
            World world,
            int minX, int maxX,
            int minY, int maxY,
            int minZ, int maxZ,
            int bedBlockId
    ) {
        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;
        int minSectionY = minY >> 4;
        int maxSectionY = maxY >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            int chunkWorldX = cx << 4;
            int lx0 = Math.max(0, minX - chunkWorldX);
            int lx1 = Math.min(15, maxX - chunkWorldX);
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                WorldChunk chunk = world.getChunkAt(cx, cz);
                if (chunk == null) {
                    continue;
                }
                int chunkWorldZ = cz << 4;
                int lz0 = Math.max(0, minZ - chunkWorldZ);
                int lz1 = Math.min(15, maxZ - chunkWorldZ);
                if (hasBedInChunk(chunk, lx0, lx1, lz0, lz1, minY, maxY, minSectionY, maxSectionY, bedBlockId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasBedInChunk(
            WorldChunk chunk,
            int lx0, int lx1,
            int lz0, int lz1,
            int minY, int maxY,
            int minSectionY, int maxSectionY,
            int bedBlockId
    ) {
        WorldChunkSection[] sections = chunk.getSections();
        if (sections == null) {
            return false;
        }
        int clampedMaxSy = Math.min(maxSectionY, sections.length - 1);
        for (int sy = minSectionY; sy <= clampedMaxSy; sy++) {
            WorldChunkSection section = sections[sy];
            if (section == null || section.isEmpty()) {
                continue;
            }
            char[] blockStates = section.getBlockStates();
            if (blockStates == null || blockStates.length < 4096) {
                continue;
            }
            int sectionWorldY = sy << 4;
            int ly0 = Math.max(0, minY - sectionWorldY);
            int ly1 = Math.min(15, maxY - sectionWorldY);
            for (int ly = ly0; ly <= ly1; ly++) {
                int yOff = ly << 8;
                for (int lz = lz0; lz <= lz1; lz++) {
                    int yzOff = yOff | (lz << 4);
                    for (int lx = lx0; lx <= lx1; lx++) {
                        if ((blockStates[yzOff | lx] >>> 4) == bedBlockId) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasBedInGenericWorldView(
            WorldView world,
            int minX, int maxX,
            int minY, int maxY,
            int minZ, int maxZ,
            BlockPos.Mutable scratchPos
    ) {
        BlockPos.Mutable mutable = scratchPos != null ? scratchPos : new BlockPos.Mutable();
        for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int x = minX; x <= maxX; x++) {
                    mutable.set(x, y, z);
                    BlockState state = world.getBlockState(mutable);
                    if (state != null && state.getBlock() == Blocks.BED) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
