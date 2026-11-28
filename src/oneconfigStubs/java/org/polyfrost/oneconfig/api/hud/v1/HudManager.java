package org.polyfrost.oneconfig.api.hud.v1;

public final class HudManager {
    public static final HudManager INSTANCE = new HudManager();

    private HudManager() {
    }

    public final boolean isEditing() {
        return false;
    }

    public final boolean isEditorOpen() {
        return false;
    }

    public static final void register(Hud hud) {
    }

    public static final void register(Hud hud, String configId) {
    }

    public static final void register(Hud hud, String configId, String icon) {
    }
}
