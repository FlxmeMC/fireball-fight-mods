package net.weavemc.mods.fireballfightutils.endstone;

import java.awt.image.BufferedImage;

public final class GlassAppearance {
    public static final int GHOST_ALPHA = 110;
    private static final int MIN_VISIBLE_ALPHA = 16;

    private GlassAppearance() {
    }

    public static boolean hasVisiblePixels(int[] argbPixels) {
        if (argbPixels == null || argbPixels.length == 0) {
            return false;
        }

        for (int pixel : argbPixels) {
            int alpha = (pixel >>> 24) & 0xFF;
            if (alpha >= MIN_VISIBLE_ALPHA) {
                return true;
            }
        }

        return false;
    }

    public static boolean hasVisiblePixels(BufferedImage image) {
        if (image == null) {
            return false;
        }

        int width = image.getWidth();
        int height = image.getHeight();
        if (width <= 0 || height <= 0) {
            return false;
        }

        int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
        return hasVisiblePixels(pixels);
    }

    public static int[] applyVertexAlpha(int[] vertexData, int alpha) {
        if (vertexData == null) {
            return null;
        }

        int clampedAlpha = Math.max(0, Math.min(255, alpha));
        int[] copy = vertexData.clone();
        int vertexCount = copy.length / 7;
        for (int vertex = 0; vertex < vertexCount; vertex++) {
            int colorIndex = vertex * 7 + 3;
            int color = copy[colorIndex];
            copy[colorIndex] = (color & 0x00FFFFFF) | (clampedAlpha << 24);
        }
        return copy;
    }
}
