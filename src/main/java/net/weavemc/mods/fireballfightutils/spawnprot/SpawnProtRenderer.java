package net.weavemc.mods.fireballfightutils.spawnprot;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.platform.GlStateManager;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

import java.util.ArrayList;
import java.util.List;

public final class SpawnProtRenderer {
    private static final int LINE_HEIGHT = 10;
    private static final int PANEL_GAP = 4;
    private static final int COLOR_WHITE = 0xFFFFFF;
    private static final float SHADOW = 1.0F;
    private static final String[] PREVIEW = {"\u00A7cOpponent DIED!", "\u00A7eRespawning in \u00A7d3.0"};

    private SpawnProtRenderer() {
    }

    public static float getWidth(boolean editing) {
        TextRenderer font = font();
        List<String[]> activePanels = panels(editing);
        if (font == null) {
            return 120.0F;
        }
        int widest = 0;
        for (String[] panel : activePanels) {
            for (String line : panel) {
                widest = Math.max(widest, font.getWidth(line));
            }
        }
        return widest == 0 ? 120.0F : widest + SHADOW;
    }

    public static float getHeight() {
        return getHeight(false);
    }

    public static float getHeight(boolean editing) {
        TextRenderer font = font();
        int count = Math.max(1, panels(editing).size());
        int fontHeight = font != null ? font.fontHeight : 9;
        return count * (LINE_HEIGHT * 2 + PANEL_GAP) - PANEL_GAP - LINE_HEIGHT + fontHeight + SHADOW;
    }

    public static void renderAtOrigin(boolean editing) {
        if (!editing && (!ServerContext.isAllowed() || !FireballFightConfig.isSpawnProtEnabled())) {
            return;
        }
        TextRenderer font = font();
        if (font == null) {
            return;
        }
        float lineY = 0.0F;
        for (String[] panel : panels(editing)) {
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
        List<String[]> panels = new ArrayList<String[]>();
        if (ServerContext.isAllowed() && FireballFightConfig.isSpawnProtEnabled() && SpawnProtState.shouldRender()) {
            if (SpawnProtState.hasSelfSpawnProt()) {
                String countdown = SpawnProtState.formatCountdown(
                        SpawnProtState.getSelfSpawnProtSecondsRemaining());
                panels.add(new String[]{
                        "\u00A7aYour Spawn Protection", "\u00A7eExpires in: \u00A7d" + countdown});
            }
            for (SpawnProtState.TrackedPlayer player : SpawnProtState.getActiveTrackedPlayers()) {
                String countdown = SpawnProtState.formatCountdown(
                        SpawnProtState.getSecondsRemaining(player));
                if (player.phase == SpawnProtState.Phase.RESPAWNING) {
                    String deathColor = player.teammate ? "\u00A7a" : "\u00A7c";
                    panels.add(new String[]{
                            deathColor + player.name + " DIED!", "\u00A7eRespawning in \u00A7d" + countdown});
                } else if (player.phase == SpawnProtState.Phase.SPAWN_PROT) {
                    panels.add(new String[]{
                            "\u00A7a" + player.name + " Spawn Protection", "\u00A7eExpires in: \u00A7d" + countdown});
                }
            }
        }
        if (panels.isEmpty() && editing) {
            panels.add(PREVIEW);
        }
        return panels;
    }

    private static TextRenderer font() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft == null ? null : minecraft.textRenderer;
    }
}
