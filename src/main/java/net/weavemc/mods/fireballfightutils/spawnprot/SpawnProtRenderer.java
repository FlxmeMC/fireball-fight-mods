package net.weavemc.mods.fireballfightutils.spawnprot;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.platform.GlStateManager;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

import java.util.Collections;
import java.util.List;

public final class SpawnProtRenderer {
    private static final int LINE_HEIGHT = 10;
    private static final int PANEL_GAP = 4;
    private static final int COLOR_WHITE = 0xFFFFFF;
    private static final float SHADOW = 1.0F;
    private static final String[] PREVIEW = {"\u00A7cOpponent DIED!", "\u00A7eRespawning in \u00A7d3.0"};
    private static final List<String[]> PREVIEW_LIST = Collections.singletonList(PREVIEW);

    private static final SpawnProtState.PanelCache PANEL_CACHE = new SpawnProtState.PanelCache();
    private static List<String[]> lastPanels;
    private static TextRenderer lastWidthFont;
    private static float cachedWidth;
    private static int lastHeightFontHeight = -1;
    private static int lastHeightCount = -1;
    private static float cachedHeight;

    private SpawnProtRenderer() {
    }

    public static float getWidth(boolean editing) {
        TextRenderer font = font();
        List<String[]> activePanels = panels(editing);
        if (font == null) {
            return 120.0F;
        }
        if (lastWidthFont == font && lastPanels == activePanels) {
            return cachedWidth;
        }
        int widest = 0;
        for (int i = 0, size = activePanels.size(); i < size; i++) {
            String[] panel = activePanels.get(i);
            widest = Math.max(widest, font.getWidth(panel[0]));
            widest = Math.max(widest, font.getWidth(panel[1]));
        }
        lastWidthFont = font;
        lastPanels = activePanels;
        cachedWidth = widest == 0 ? 120.0F : widest + SHADOW;
        return cachedWidth;
    }

    public static float getHeight() {
        return getHeight(false);
    }

    public static float getHeight(boolean editing) {
        TextRenderer font = font();
        int count = Math.max(1, panels(editing).size());
        int fontHeight = font != null ? font.fontHeight : 9;
        if (lastHeightCount == count && lastHeightFontHeight == fontHeight) {
            return cachedHeight;
        }
        lastHeightCount = count;
        lastHeightFontHeight = fontHeight;
        cachedHeight = count * (LINE_HEIGHT * 2 + PANEL_GAP) - PANEL_GAP - LINE_HEIGHT + fontHeight + SHADOW;
        return cachedHeight;
    }

    public static void renderAtOrigin(boolean editing) {
        if (!editing && (!ServerContext.isAllowed() || !FireballFightConfig.isSpawnProtEnabled())) {
            return;
        }
        TextRenderer font = font();
        if (font == null) {
            return;
        }
        List<String[]> activePanels = panels(editing);
        float lineY = 0.0F;
        for (int i = 0, size = activePanels.size(); i < size; i++) {
            String[] panel = activePanels.get(i);
            font.drawWithShadow(panel[0], 0.0F, lineY, COLOR_WHITE);
            font.drawWithShadow(panel[1], 0.0F, lineY + LINE_HEIGHT, COLOR_WHITE);
            lineY += LINE_HEIGHT * 2 + PANEL_GAP;
        }
    }

    public static void renderStandaloneFallback() {
        if (!ServerContext.isAllowed() || !FireballFightConfig.isSpawnProtEnabled() || !SpawnProtState.shouldRender()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.world == null || mc.textRenderer == null) {
            return;
        }
        float x = FireballFightConfig.getSpawnProtX();
        float y = FireballFightConfig.getSpawnProtY();
        float scale = FireballFightConfig.getSpawnProtScale();

        GlStateManager.pushMatrix();
        GlStateManager.translatef(x, y, 0.0F);
        if (scale != 1.0F) {
            GlStateManager.scalef(scale, scale, 1.0F);
        }
        renderAtOrigin(false);
        GlStateManager.popMatrix();
    }

    private static List<String[]> panels(boolean editing) {
        if (ServerContext.isAllowed() && FireballFightConfig.isSpawnProtEnabled()) {
            if (SpawnProtState.refreshPanelCache(PANEL_CACHE, System.currentTimeMillis())) {
                // Invalidate width cache because panel contents changed in place.
                lastWidthFont = null;
            }
            if (!PANEL_CACHE.panels.isEmpty()) {
                return PANEL_CACHE.panels;
            }
        }
        return editing ? PREVIEW_LIST : Collections.<String[]>emptyList();
    }

    private static TextRenderer font() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft == null ? null : minecraft.textRenderer;
    }
}
