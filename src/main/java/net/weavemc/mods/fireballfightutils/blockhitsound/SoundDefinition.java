package net.weavemc.mods.fireballfightutils.blockhitsound;

public final class SoundDefinition {
    private final String key;
    private final String soundId;
    private final String label;

    public SoundDefinition(String key, String soundId, String label) {
        this.key = key;
        this.soundId = soundId;
        this.label = label;
    }

    public String key() {
        return key;
    }

    public String soundId() {
        return soundId;
    }

    public String label() {
        return label;
    }
}
