package org.polyfrost.oneconfig.api.hud.v1;

import kotlin.Pair;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.Tree;

public abstract class Hud extends Config implements Cloneable {
    public static final class Category {
        private static final Category COMBAT = new Category("Combat", (byte) 0);
        private static final Category INFO = new Category("Info", (byte) 1);
        private static final Category PLAYER = new Category("Player", (byte) 2);
        private static final Category COMPAT = new Category("Compat", (byte) 3);

        public Category(String rawName, byte id) {
        }

        public static Category getCOMBAT() {
            return COMBAT;
        }

        public static Category getINFO() {
            return INFO;
        }

        public static Category getPLAYER() {
            return PLAYER;
        }

        public static Category getCOMPAT() {
            return COMPAT;
        }
    }

    public Hud(String id, String title, Category category) {
        super(id, title, Config.Category.HUD);
    }

    public float getX() {
        return 0.0F;
    }

    public void setX(float x) {
    }

    public float getY() {
        return 0.0F;
    }

    public void setY(float y) {
    }

    public float getCustomScale() {
        return 1.0F;
    }

    public void setCustomScale(float scale) {
    }

    public final float getFrameScale() {
        return 1.0F;
    }

    public boolean getHidden() {
        return false;
    }

    public void setHidden(boolean hidden) {
    }

    public void setup() {
    }

    public boolean migrateLoaded(Tree tree) {
        return false;
    }

    public abstract boolean update();

    public long updateFrequency() {
        return -1L;
    }

    public Pair<Float, Float> defaultPosition() {
        return new Pair<Float, Float>(Float.valueOf(0.0F), Float.valueOf(0.0F));
    }

    public boolean shouldShow() {
        return true;
    }

    public boolean showByDefault() {
        return true;
    }

    public boolean hasBackground() {
        return true;
    }

    public boolean hasBorder() {
        return false;
    }

    public boolean canMergeBackground() {
        return true;
    }

    public boolean multipleInstancesAllowed() {
        return true;
    }

    public Pair<Float, Float> minimumSize() {
        return new Pair<Float, Float>(Float.valueOf(0.0F), Float.valueOf(0.0F));
    }

    public boolean deletable() {
        return true;
    }

    @Override
    public Hud clone() {
        try {
            return (Hud) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
}
