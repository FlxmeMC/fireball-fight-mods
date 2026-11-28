package net.weavemc.mods.fireballfightutils.timer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.Window;
import net.minecraft.client.render.platform.GlStateManager;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

public final class TimerRenderer {
    public static final String PREVIEW_TEXT = "00:00.000";
    private static final int RUNNING_COLOR = 0x55FF55;
    private static final int STOPPED_COLOR = 0xFFAA00;

    private final TimerState state;

    public TimerRenderer(TimerState state) {
        this.state = state;
    }

    public String getDisplayText(boolean preview) {
        if (state.isVisible()) {
            return TimerText.formatElapsed(state.getElapsedMillis());
        }
        return preview ? PREVIEW_TEXT : null;
    }

    public int getDisplayColor(boolean preview) {
        if (state.isVisible()) {
            return state.isRunning() ? RUNNING_COLOR : STOPPED_COLOR;
        }
        return RUNNING_COLOR;
    }

    public float getWidth(boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        TextRenderer tr = mc != null ? mc.textRenderer : null;
        String text = getDisplayText(preview);
        if (text == null) {
            text = PREVIEW_TEXT;
        }
        return tr != null ? tr.getWidth(text) : 54.0F;
    }

    public float getHeight() {
        Minecraft mc = Minecraft.getInstance();
        TextRenderer tr = mc != null ? mc.textRenderer : null;
        return tr != null ? tr.fontHeight : 9.0F;
    }

    public void renderAtOrigin(boolean preview) {
        if (!preview && (!ServerContext.isAllowed() || !FireballFightConfig.isTimerEnabled())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.textRenderer == null) {
            return;
        }
        String text = getDisplayText(preview);
        if (text == null) {
            return;
        }
        mc.textRenderer.drawWithShadow(text, 0.0F, 0.0F, getDisplayColor(preview));
    }

    public void renderStandaloneFallback() {
        if (!ServerContext.isAllowed() || !FireballFightConfig.isTimerEnabled()) {
            state.reset();
            return;
        }
        state.tick();
        if (!state.isVisible()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.world == null || mc.textRenderer == null) {
            return;
        }
        String text = TimerText.formatElapsed(state.getElapsedMillis());
        int color = state.isRunning() ? RUNNING_COLOR : STOPPED_COLOR;
        float scale = FireballFightConfig.getTimerScale();
        float x = FireballFightConfig.getTimerX();
        float y = FireballFightConfig.getTimerY();

        if (FireballFightConfig.isTimerCentered()) {
            Window window = new Window(mc);
            float textWidth = mc.textRenderer.getWidth(text) * scale;
            x = ((float) window.getScaledWidth() - textWidth) / 2.0F;
        }

        GlStateManager.pushMatrix();
        GlStateManager.translatef(x, y, 0.0F);
        if (scale != 1.0F) {
            GlStateManager.scalef(scale, scale, 1.0F);
        }
        mc.textRenderer.drawWithShadow(text, 0.0F, 0.0F, color);
        GlStateManager.popMatrix();
    }
}
