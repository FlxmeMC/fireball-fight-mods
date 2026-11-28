package net.weavemc.mods.fireballfightutils.endstone;

import org.junit.Test;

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
    public void parsesEndstoneModeCorrectly() {
        assertEquals(EndstoneMode.RADIUS_3, EndstoneMode.fromConfigValue("3"));
        assertEquals(EndstoneMode.RADIUS_5, EndstoneMode.fromConfigValue("5"));
        assertEquals(EndstoneMode.ALWAYS, EndstoneMode.fromConfigValue("always"));
        assertEquals(EndstoneMode.RADIUS_3, EndstoneMode.fromDropdownIndex(0));
        assertEquals(EndstoneMode.RADIUS_5, EndstoneMode.fromDropdownIndex(1));
        assertEquals(EndstoneMode.ALWAYS, EndstoneMode.fromDropdownIndex(2));
    }
}
