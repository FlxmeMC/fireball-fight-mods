package net.weavemc.mods.fireballfightutils.endstone;

import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldRegion;
import net.minecraft.world.WorldView;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.WorldChunkSection;
import net.weavemc.mods.fireballfightutils.mixin.WorldRegionAccessor;

import java.util.Arrays;

/**
 * Per-thread reusable index of bed positions within one compiled 16x16x16 chunk section
 * plus its query margin and Chebyshev bed radius.
 *
 * Scanned lazily on the first end stone query in a section so sections without end stone
 * pay zero scan cost.
 */
public final class SectionBedIndex {
    /**
     * Margin around the 16x16x16 section covered for queries (e.g., direct face/AO neighbors).
     */
    public static final int QUERY_MARGIN = 1;

    private static final int INITIAL_BED_CAPACITY = 8;

    public interface SectionStorage {
        /**
         * Returns the 4096-entry packed block state array for chunk section (chunkX, sectionY, chunkZ),
         * where index = (ly << 8) | (lz << 4) | lx and blockId = stateChar >>> 4.
         * Returns null if the chunk or section is missing or empty.
         */
        char[] getNonEmptyBlockStates(int chunkX, int sectionY, int chunkZ);
    }

    private int[] coords = new int[INITIAL_BED_CAPACITY * 3];
    private int count;
    private boolean scanned;
    private int scannedRadius;

    private int minQueryX;
    private int maxQueryX;
    private int minQueryY;
    private int maxQueryY;
    private int minQueryZ;
    private int maxQueryZ;

    private int bedMinX;
    private int bedMaxX;
    private int bedMinY;
    private int bedMaxY;
    private int bedMinZ;
    private int bedMaxZ;

    public void reset() {
        this.count = 0;
        this.scanned = false;
        this.scannedRadius = 0;
    }

    public boolean isScanned() {
        return scanned;
    }

    public int getBedCount() {
        return count;
    }

    public boolean coversQuery(int x, int y, int z, int radius) {
        return scanned
                && scannedRadius >= radius
                && x >= minQueryX && x <= maxQueryX
                && y >= minQueryY && y <= maxQueryY
                && z >= minQueryZ && z <= maxQueryZ;
    }

    public boolean isNearBed(int x, int y, int z, int radius) {
        if (radius <= 0 || count == 0) {
            return false;
        }
        if (x < bedMinX - radius || x > bedMaxX + radius
                || y < bedMinY - radius || y > bedMaxY + radius
                || z < bedMinZ - radius || z > bedMaxZ + radius) {
            return false;
        }
        int[] c = this.coords;
        for (int i = 0, limit = count * 3; i < limit; i += 3) {
            int dx = x - c[i];
            if (dx < -radius || dx > radius) {
                continue;
            }
            int dy = y - c[i + 1];
            if (dy < -radius || dy > radius) {
                continue;
            }
            int dz = z - c[i + 2];
            if (dz >= -radius && dz <= radius) {
                return true;
            }
        }
        return false;
    }

    public void scanPredicate(
            int originX,
            int originY,
            int originZ,
            int radius,
            BedHelper.CoordinatePredicate isBedAt
    ) {
        prepareBounds(originX, originY, originZ, radius);
        if (isBedAt == null || radius <= 0) {
            return;
        }
        int scanMinX = minQueryX - radius;
        int scanMaxX = maxQueryX + radius;
        int scanMinY = Math.max(0, minQueryY - radius);
        int scanMaxY = Math.min(255, maxQueryY + radius);
        int scanMinZ = minQueryZ - radius;
        int scanMaxZ = maxQueryZ + radius;
        if (scanMinY > scanMaxY) {
            return;
        }
        for (int y = scanMinY; y <= scanMaxY; y++) {
            for (int z = scanMinZ; z <= scanMaxZ; z++) {
                for (int x = scanMinX; x <= scanMaxX; x++) {
                    if (isBedAt.test(x, y, z)) {
                        addBed(x, y, z);
                    }
                }
            }
        }
    }

    public void scanSectionStorage(
            int originX,
            int originY,
            int originZ,
            int radius,
            int bedBlockId,
            SectionStorage storage
    ) {
        prepareBounds(originX, originY, originZ, radius);
        if (storage == null || radius <= 0 || bedBlockId < 0) {
            return;
        }
        int scanMinX = minQueryX - radius;
        int scanMaxX = maxQueryX + radius;
        int scanMinY = Math.max(0, minQueryY - radius);
        int scanMaxY = Math.min(255, maxQueryY + radius);
        int scanMinZ = minQueryZ - radius;
        int scanMaxZ = maxQueryZ + radius;
        if (scanMinY > scanMaxY) {
            return;
        }

        int minChunkX = scanMinX >> 4;
        int maxChunkX = scanMaxX >> 4;
        int minChunkZ = scanMinZ >> 4;
        int maxChunkZ = scanMaxZ >> 4;
        int minSectionY = scanMinY >> 4;
        int maxSectionY = scanMaxY >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            int chunkWorldX = cx << 4;
            int lx0 = Math.max(0, scanMinX - chunkWorldX);
            int lx1 = Math.min(15, scanMaxX - chunkWorldX);
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                int chunkWorldZ = cz << 4;
                int lz0 = Math.max(0, scanMinZ - chunkWorldZ);
                int lz1 = Math.min(15, scanMaxZ - chunkWorldZ);
                for (int sy = minSectionY; sy <= maxSectionY; sy++) {
                    char[] blockStates = storage.getNonEmptyBlockStates(cx, sy, cz);
                    if (blockStates == null || blockStates.length < 4096) {
                        continue;
                    }
                    int sectionWorldY = sy << 4;
                    int ly0 = Math.max(0, scanMinY - sectionWorldY);
                    int ly1 = Math.min(15, scanMaxY - sectionWorldY);
                    scanBlockStatesArray(
                            blockStates,
                            chunkWorldX,
                            sectionWorldY,
                            chunkWorldZ,
                            lx0, lx1,
                            ly0, ly1,
                            lz0, lz1,
                            bedBlockId
                    );
                }
            }
        }
    }

    public void scanWorldView(
            WorldView world,
            int originX,
            int originY,
            int originZ,
            int radius,
            BlockPos.Mutable scratchPos
    ) {
        prepareBounds(originX, originY, originZ, radius);
        if (world == null || radius <= 0) {
            return;
        }

        int scanMinX = minQueryX - radius;
        int scanMaxX = maxQueryX + radius;
        int scanMinY = Math.max(0, minQueryY - radius);
        int scanMaxY = Math.min(255, maxQueryY + radius);
        int scanMinZ = minQueryZ - radius;
        int scanMaxZ = maxQueryZ + radius;
        if (scanMinY > scanMaxY) {
            return;
        }

        int bedBlockId = BedHelper.getBedBlockId();
        if (bedBlockId >= 0) {
            if (world instanceof WorldRegion) {
                scanWorldRegion(
                        (WorldRegion) world,
                        scanMinX, scanMaxX,
                        scanMinY, scanMaxY,
                        scanMinZ, scanMaxZ,
                        bedBlockId,
                        scratchPos
                );
                return;
            }
            if (world instanceof World) {
                scanWorld(
                        (World) world,
                        scanMinX, scanMaxX,
                        scanMinY, scanMaxY,
                        scanMinZ, scanMaxZ,
                        bedBlockId
                );
                return;
            }
        }

        scanGenericWorldView(
                world,
                scanMinX, scanMaxX,
                scanMinY, scanMaxY,
                scanMinZ, scanMaxZ,
                scratchPos
        );
    }

    private void scanWorldRegion(
            WorldRegion region,
            int scanMinX, int scanMaxX,
            int scanMinY, int scanMaxY,
            int scanMinZ, int scanMaxZ,
            int bedBlockId,
            BlockPos.Mutable scratchPos
    ) {
        WorldRegionAccessor accessor = (WorldRegionAccessor) region;
        int baseChunkX = accessor.getChunkX();
        int baseChunkZ = accessor.getChunkZ();
        WorldChunk[][] chunks = accessor.getChunks();

        int minChunkX = scanMinX >> 4;
        int maxChunkX = scanMaxX >> 4;
        int minChunkZ = scanMinZ >> 4;
        int maxChunkZ = scanMaxZ >> 4;
        int minSectionY = scanMinY >> 4;
        int maxSectionY = scanMaxY >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            int chunkWorldX = cx << 4;
            int lx0 = Math.max(0, scanMinX - chunkWorldX);
            int lx1 = Math.min(15, scanMaxX - chunkWorldX);
            int ix = cx - baseChunkX;
            WorldChunk[] col = (chunks != null && ix >= 0 && ix < chunks.length) ? chunks[ix] : null;
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                int chunkWorldZ = cz << 4;
                int lz0 = Math.max(0, scanMinZ - chunkWorldZ);
                int lz1 = Math.min(15, scanMaxZ - chunkWorldZ);
                int iz = cz - baseChunkZ;
                if (col != null && iz >= 0 && iz < col.length) {
                    WorldChunk chunk = col[iz];
                    if (chunk != null) {
                        scanChunk(
                                chunk,
                                chunkWorldX, chunkWorldZ,
                                lx0, lx1,
                                lz0, lz1,
                                scanMinY, scanMaxY,
                                minSectionY, maxSectionY,
                                bedBlockId
                        );
                    }
                } else {
                    World underlying = accessor.getWorld();
                    if (underlying != null) {
                        scanGenericWorldView(
                                underlying,
                                chunkWorldX + lx0, chunkWorldX + lx1,
                                scanMinY, scanMaxY,
                                chunkWorldZ + lz0, chunkWorldZ + lz1,
                                scratchPos
                        );
                    }
                }
            }
        }
    }

    private void scanWorld(
            World world,
            int scanMinX, int scanMaxX,
            int scanMinY, int scanMaxY,
            int scanMinZ, int scanMaxZ,
            int bedBlockId
    ) {
        int minChunkX = scanMinX >> 4;
        int maxChunkX = scanMaxX >> 4;
        int minChunkZ = scanMinZ >> 4;
        int maxChunkZ = scanMaxZ >> 4;
        int minSectionY = scanMinY >> 4;
        int maxSectionY = scanMaxY >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            int chunkWorldX = cx << 4;
            int lx0 = Math.max(0, scanMinX - chunkWorldX);
            int lx1 = Math.min(15, scanMaxX - chunkWorldX);
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                WorldChunk chunk = world.getChunkAt(cx, cz);
                if (chunk == null) {
                    continue;
                }
                int chunkWorldZ = cz << 4;
                int lz0 = Math.max(0, scanMinZ - chunkWorldZ);
                int lz1 = Math.min(15, scanMaxZ - chunkWorldZ);
                scanChunk(
                        chunk,
                        chunkWorldX, chunkWorldZ,
                        lx0, lx1,
                        lz0, lz1,
                        scanMinY, scanMaxY,
                        minSectionY, maxSectionY,
                        bedBlockId
                );
            }
        }
    }

    private void scanChunk(
            WorldChunk chunk,
            int chunkWorldX, int chunkWorldZ,
            int lx0, int lx1,
            int lz0, int lz1,
            int scanMinY, int scanMaxY,
            int minSectionY, int maxSectionY,
            int bedBlockId
    ) {
        WorldChunkSection[] sections = chunk.getSections();
        if (sections == null) {
            return;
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
            int ly0 = Math.max(0, scanMinY - sectionWorldY);
            int ly1 = Math.min(15, scanMaxY - sectionWorldY);
            scanBlockStatesArray(
                    blockStates,
                    chunkWorldX, sectionWorldY, chunkWorldZ,
                    lx0, lx1,
                    ly0, ly1,
                    lz0, lz1,
                    bedBlockId
            );
        }
    }

    private void scanBlockStatesArray(
            char[] blockStates,
            int chunkWorldX, int sectionWorldY, int chunkWorldZ,
            int lx0, int lx1,
            int ly0, int ly1,
            int lz0, int lz1,
            int bedBlockId
    ) {
        for (int ly = ly0; ly <= ly1; ly++) {
            int yOff = ly << 8;
            int wy = sectionWorldY + ly;
            for (int lz = lz0; lz <= lz1; lz++) {
                int yzOff = yOff | (lz << 4);
                int wz = chunkWorldZ + lz;
                for (int lx = lx0; lx <= lx1; lx++) {
                    if ((blockStates[yzOff | lx] >>> 4) == bedBlockId) {
                        addBed(chunkWorldX + lx, wy, wz);
                    }
                }
            }
        }
    }

    private void scanGenericWorldView(
            WorldView world,
            int scanMinX, int scanMaxX,
            int scanMinY, int scanMaxY,
            int scanMinZ, int scanMaxZ,
            BlockPos.Mutable scratchPos
    ) {
        BlockPos.Mutable mutable = scratchPos != null ? scratchPos : new BlockPos.Mutable();
        for (int y = scanMinY; y <= scanMaxY; y++) {
            for (int z = scanMinZ; z <= scanMaxZ; z++) {
                for (int x = scanMinX; x <= scanMaxX; x++) {
                    mutable.set(x, y, z);
                    BlockState state = world.getBlockState(mutable);
                    if (state != null && state.getBlock() == Blocks.BED) {
                        addBed(x, y, z);
                    }
                }
            }
        }
    }

    private void prepareBounds(int originX, int originY, int originZ, int radius) {
        this.count = 0;
        this.scanned = true;
        this.scannedRadius = radius;
        this.minQueryX = originX - QUERY_MARGIN;
        this.maxQueryX = originX + 15 + QUERY_MARGIN;
        this.minQueryY = originY - QUERY_MARGIN;
        this.maxQueryY = originY + 15 + QUERY_MARGIN;
        this.minQueryZ = originZ - QUERY_MARGIN;
        this.maxQueryZ = originZ + 15 + QUERY_MARGIN;
    }

    private void addBed(int x, int y, int z) {
        int idx = count * 3;
        if (idx + 3 > coords.length) {
            coords = Arrays.copyOf(coords, coords.length * 2);
        }
        coords[idx] = x;
        coords[idx + 1] = y;
        coords[idx + 2] = z;
        if (count == 0) {
            bedMinX = bedMaxX = x;
            bedMinY = bedMaxY = y;
            bedMinZ = bedMaxZ = z;
        } else {
            if (x < bedMinX) bedMinX = x;
            if (x > bedMaxX) bedMaxX = x;
            if (y < bedMinY) bedMinY = y;
            if (y > bedMaxY) bedMaxY = y;
            if (z < bedMinZ) bedMinZ = z;
            if (z > bedMaxZ) bedMaxZ = z;
        }
        count++;
    }
}
