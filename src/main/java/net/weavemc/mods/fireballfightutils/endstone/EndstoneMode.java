package net.weavemc.mods.fireballfightutils.endstone;

import java.util.Locale;

public enum EndstoneMode {
    RADIUS_3("3", "3 blocks", 3),
    RADIUS_5("5", "5 blocks", 5),
    ALWAYS("always", "Always", -1);

    private final String configValue;
    private final String label;
    private final int radius;

    EndstoneMode(String configValue, String label, int radius) {
        this.configValue = configValue;
        this.label = label;
        this.radius = radius;
    }

    public String configValue() {
        return configValue;
    }

    public String label() {
        return label;
    }

    public int radius() {
        return radius;
    }

    public boolean requiresBedCheck() {
        return radius > 0;
    }

    public static EndstoneMode fromConfigValue(String raw) {
        if (raw == null) {
            return RADIUS_5;
        }

        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (EndstoneMode mode : values()) {
            if (mode.configValue.equals(normalized) || mode.name().toLowerCase(Locale.ROOT).equals(normalized)) {
                return mode;
            }
        }
        return RADIUS_5;
    }

    public static EndstoneMode fromDropdownIndex(int index) {
        if (index == 0) {
            return RADIUS_3;
        }
        if (index == 2) {
            return ALWAYS;
        }
        return RADIUS_5;
    }

    public int toDropdownIndex() {
        if (this == RADIUS_3) {
            return 0;
        }
        if (this == ALWAYS) {
            return 2;
        }
        return 1;
    }
}
