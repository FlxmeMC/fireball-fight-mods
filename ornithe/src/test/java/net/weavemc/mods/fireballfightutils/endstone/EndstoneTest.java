package net.weavemc.mods.fireballfightutils.endstone;

import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EndstoneTest {
    @Test
    public void detectsBedWithinChebyshevRadius() {
        BedHelper.CoordinatePredicate bedAtOrigin = new BedHelper.CoordinatePredicate() {
            @Override
            public boolean test(int x, int y, int z) {
                return x == 100 && y == 64 && z == 100;
            }
        };

        assertTrue(BedHelper.isNearBed(103, 64, 103, 3, bedAtOrigin));
        assertFalse(BedHelper.isNearBed(104, 64, 103, 3, bedAtOrigin));
        assertTrue(BedHelper.isNearBed(105, 67, 95, 5, bedAtOrigin));
        assertFalse(BedHelper.isNearBed(106, 64, 100, 5, bedAtOrigin));
    }

    @Test
    public void sectionBedIndexMatchesBruteForcePositiveAndNegativeChunks() {
        final int bedBlockId = 26;
        final Map<Long, char[]> sections = new HashMap<Long, char[]>();
        final Set<String> beds = new HashSet<String>();

        // Beds inside, on boundaries, and in neighboring negative/positive chunks with various metadata values
        int[][] bedCoords = new int[][]{
                {100, 64, 100, 0},
                {101, 64, 100, 8},
                {95, 63, 95, 3},
                {116, 79, 117, 15},
                {-33, 64, -17, 2},
                {-32, 64, -16, 10},
                {-15, 70, 0, 12},
                {-10, 82, 5, 1}
        };

        for (int[] b : bedCoords) {
            putBlock(sections, b[0], b[1], b[2], bedBlockId, b[3]);
            beds.add(key(b[0], b[1], b[2]));
        }
        // Add non-bed blocks with neighboring IDs to ensure strict block ID matching
        putBlock(sections, 102, 64, 100, bedBlockId - 1, 15);
        putBlock(sections, 103, 64, 100, bedBlockId + 1, 0);
        putBlock(sections, -31, 64, -16, 121, 0); // end stone

        BedHelper.CoordinatePredicate predicate = new BedHelper.CoordinatePredicate() {
            @Override
            public boolean test(int x, int y, int z) {
                return beds.contains(key(x, y, z));
            }
        };

        SectionBedIndex.SectionStorage storage = new SectionBedIndex.SectionStorage() {
            @Override
            public char[] getNonEmptyBlockStates(int chunkX, int sectionY, int chunkZ) {
                return sections.get(sectionKey(chunkX, sectionY, chunkZ));
            }
        };

        SectionBedIndex predicateIndex = new SectionBedIndex();
        SectionBedIndex storageIndex = new SectionBedIndex();

        int[][] origins = new int[][]{
                {96, 64, 96},
                {-32, 64, -16}
        };
        int[] radii = new int[]{3, 5};

        for (int[] origin : origins) {
            for (int radius : radii) {
                predicateIndex.scanPredicate(origin[0], origin[1], origin[2], radius, predicate);
                storageIndex.scanSectionStorage(origin[0], origin[1], origin[2], radius, bedBlockId, storage);

                assertEquals(predicateIndex.getBedCount(), storageIndex.getBedCount());

                for (int x = origin[0] - 1; x <= origin[0] + 16; x++) {
                    for (int y = origin[1] - 1; y <= origin[1] + 16; y++) {
                        for (int z = origin[2] - 1; z <= origin[2] + 16; z++) {
                            boolean expected = BedHelper.isNearBed(x, y, z, radius, predicate);
                            assertTrue(predicateIndex.coversQuery(x, y, z, radius));
                            assertTrue(storageIndex.coversQuery(x, y, z, radius));
                            assertEquals(
                                    "Predicate index mismatch at (" + x + "," + y + "," + z + ") r=" + radius,
                                    expected,
                                    predicateIndex.isNearBed(x, y, z, radius)
                            );
                            assertEquals(
                                    "Storage index mismatch at (" + x + "," + y + "," + z + ") r=" + radius,
                                    expected,
                                    storageIndex.isNearBed(x, y, z, radius)
                            );
                        }
                    }
                }
            }
        }
    }

    @Test
    public void sectionBedIndexClampsYAtWorldBounds() {
        final int bedBlockId = 26;
        final Map<Long, char[]> sections = new HashMap<Long, char[]>();
        final Set<String> beds = new HashSet<String>();

        putBlock(sections, 5, 0, 5, bedBlockId, 0);
        beds.add(key(5, 0, 5));
        putBlock(sections, 8, 255, 8, bedBlockId, 11);
        beds.add(key(8, 255, 8));

        BedHelper.CoordinatePredicate predicate = new BedHelper.CoordinatePredicate() {
            @Override
            public boolean test(int x, int y, int z) {
                if (y < 0 || y > 255) {
                    throw new AssertionError("Out-of-bounds y scanned: " + y);
                }
                return beds.contains(key(x, y, z));
            }
        };

        SectionBedIndex.SectionStorage storage = new SectionBedIndex.SectionStorage() {
            @Override
            public char[] getNonEmptyBlockStates(int chunkX, int sectionY, int chunkZ) {
                if (sectionY < 0 || sectionY > 15) {
                    throw new AssertionError("Out-of-bounds sectionY scanned: " + sectionY);
                }
                return sections.get(sectionKey(chunkX, sectionY, chunkZ));
            }
        };

        SectionBedIndex index = new SectionBedIndex();

        // Bottom section (originY = 0), including neighbor queries at y = -1
        index.scanSectionStorage(0, 0, 0, 5, bedBlockId, storage);
        for (int y = -1; y <= 16; y++) {
            for (int x = -1; x <= 16; x++) {
                boolean expected = BedHelper.isNearBed(x, y, 5, 5, predicate);
                assertEquals(expected, index.isNearBed(x, y, 5, 5));
            }
        }

        // Top section (originY = 240), including neighbor queries at y = 256
        index.scanSectionStorage(0, 240, 0, 5, bedBlockId, storage);
        for (int y = 239; y <= 256; y++) {
            for (int x = -1; x <= 16; x++) {
                boolean expected = BedHelper.isNearBed(x, y, 8, 5, predicate);
                assertEquals(expected, index.isNearBed(x, y, 8, 5));
            }
        }
    }

    @Test
    public void sectionBedIndexHandlesZeroBedsManyBedsResetAndCoverage() {
        final int bedBlockId = 26;
        final AtomicInteger sectionLookups = new AtomicInteger();

        // Empty world: all sections null -> 0 beds, fast false
        SectionBedIndex index = new SectionBedIndex();
        index.scanSectionStorage(0, 64, 0, 5, bedBlockId, new SectionBedIndex.SectionStorage() {
            @Override
            public char[] getNonEmptyBlockStates(int chunkX, int sectionY, int chunkZ) {
                sectionLookups.incrementAndGet();
                return null;
            }
        });
        assertTrue(index.isScanned());
        assertEquals(0, index.getBedCount());
        assertFalse(index.isNearBed(8, 70, 8, 5));
        assertTrue(index.coversQuery(-1, 63, -1, 5));
        assertTrue(index.coversQuery(16, 80, 16, 5));
        assertFalse(index.coversQuery(-2, 64, 0, 5));
        assertFalse(index.coversQuery(17, 64, 0, 5));
        // 3 chunks in X * 3 chunks in Z * 3 sections in Y = 27 section lookups max
        assertEquals(27, sectionLookups.get());

        // Many beds (> initial capacity of 8) to exercise dynamic array growth
        final Set<String> manyBeds = new HashSet<String>();
        for (int i = 0; i < 16; i++) {
            manyBeds.add(key(i, 64, i));
        }
        BedHelper.CoordinatePredicate manyPred = new BedHelper.CoordinatePredicate() {
            @Override
            public boolean test(int x, int y, int z) {
                return manyBeds.contains(key(x, y, z));
            }
        };
        index.scanPredicate(0, 64, 0, 3, manyPred);
        assertEquals(16, index.getBedCount());
        assertTrue(index.coversQuery(0, 64, 0, 3));
        assertFalse(index.coversQuery(0, 64, 0, 5)); // scanned for radius 3, not 5
        assertTrue(index.isNearBed(15, 67, 15, 3));
        assertFalse(index.isNearBed(15, 68, 15, 3));

        // Reset clears stale beds and scanned flag
        index.reset();
        assertFalse(index.isScanned());
        assertEquals(0, index.getBedCount());
        assertFalse(index.coversQuery(0, 64, 0, 3));
        assertFalse(index.isNearBed(0, 64, 0, 3));
    }

    @Test
    public void detectsTransparentGlassAndAppliesGhostVertexAlpha() {
        int[] transparentPixels = new int[]{0x00000000, 0x05FFFFFF};
        int[] visiblePixels = new int[]{0x00000000, 0xFFAACCEE};

        assertFalse(GlassAppearance.hasVisiblePixels(transparentPixels));
        assertTrue(GlassAppearance.hasVisiblePixels(visiblePixels));

        int[] quadVertices = new int[28];
        for (int v = 0; v < 4; v++) {
            quadVertices[v * 7 + 3] = 0xFFFFFFFF;
        }
        int[] ghostVertices = GlassAppearance.applyVertexAlpha(quadVertices, GlassAppearance.GHOST_ALPHA);
        for (int v = 0; v < 4; v++) {
            int alpha = (ghostVertices[v * 7 + 3] >>> 24) & 0xFF;
            assertEquals(GlassAppearance.GHOST_ALPHA, alpha);
        }
    }

    @Test
    public void parsesEndstoneModeAndRenderUpdateRangeCorrectly() {
        assertEquals(EndstoneMode.RADIUS_3, EndstoneMode.fromConfigValue("3"));
        assertEquals(EndstoneMode.RADIUS_5, EndstoneMode.fromConfigValue("5"));
        assertEquals(EndstoneMode.ALWAYS, EndstoneMode.fromConfigValue("always"));
        assertEquals(EndstoneMode.RADIUS_3, EndstoneMode.fromDropdownIndex(0));
        assertEquals(EndstoneMode.RADIUS_5, EndstoneMode.fromDropdownIndex(1));
        assertEquals(EndstoneMode.ALWAYS, EndstoneMode.fromDropdownIndex(2));

        assertEquals(4, BedHelper.getRenderUpdateRange(EndstoneMode.RADIUS_3));
        assertEquals(6, BedHelper.getRenderUpdateRange(EndstoneMode.RADIUS_5));
        assertEquals(0, BedHelper.getRenderUpdateRange(EndstoneMode.ALWAYS));
        assertEquals(0, BedHelper.getRenderUpdateRange(null));
    }

    private static void putBlock(Map<Long, char[]> sections, int x, int y, int z, int blockId, int meta) {
        int cx = x >> 4;
        int sy = y >> 4;
        int cz = z >> 4;
        long sk = sectionKey(cx, sy, cz);
        char[] arr = sections.get(sk);
        if (arr == null) {
            arr = new char[4096];
            sections.put(sk, arr);
        }
        int idx = ((y & 15) << 8) | ((z & 15) << 4) | (x & 15);
        arr[idx] = (char) ((blockId << 4) | (meta & 15));
    }

    private static long sectionKey(int cx, int sy, int cz) {
        return (((long) cx & 0x3FFFFFFL) << 38) | (((long) cz & 0x3FFFFFFL) << 12) | ((long) sy & 0xFFFL);
    }

    private static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }
}
