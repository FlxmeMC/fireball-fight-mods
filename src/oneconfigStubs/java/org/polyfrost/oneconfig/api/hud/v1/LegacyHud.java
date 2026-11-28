package org.polyfrost.oneconfig.api.hud.v1;

import kotlin.Pair;

public abstract class LegacyHud extends Hud {
    public LegacyHud(String id, String title, Hud.Category category) {
        super(id, title, category);
    }

    public abstract float getWidth();

    public abstract float getHeight();

    public abstract void render();

    @Override
    public Pair<Float, Float> minimumSize() {
        return new Pair<Float, Float>(Float.valueOf(getWidth()), Float.valueOf(getHeight()));
    }

    public boolean getSupportsScale() {
        return true;
    }
}
