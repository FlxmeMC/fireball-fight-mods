package net.weavemc.mods.fireballfightutils.blockhitsound;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class BlockhitSounds {
    private static final String CATALOG_RESOURCE = "/minecraft-1.8.9-sounds.txt";
    private static final String DEFAULT_SOUND_ID = "note.pling";

    private static final List<SoundDefinition> SOUNDS;
    private static final Map<String, SoundDefinition> BY_KEY;
    private static final Map<String, SoundDefinition> BY_SOUND_ID;
    public static final SoundDefinition DEFAULT_SOUND;

    public static final String[] PRESET_SOUND_IDS = new String[]{
            "note.pling",
            "note.hat",
            "note.harp",
            "note.bass",
            "note.bd",
            "note.snare",
            "random.orb",
            "random.pop",
            "random.click",
            "random.anvil_land",
            "random.successful_hit",
            "mob.irongolem.hit",
            "mob.blaze.hit"
    };

    public static final String[] PRESET_LABELS = new String[]{
            "Note Pling (Default)",
            "Note Hat",
            "Note Harp",
            "Note Bass",
            "Note Bass Drum",
            "Note Snare",
            "Experience Orb",
            "Item Pop",
            "UI Click",
            "Anvil Land",
            "Successful Hit",
            "Iron Golem Hit",
            "Blaze Hit",
            "Custom Sound ID (Below)"
    };

    static {
        List<SoundDefinition> defs = loadCatalog();
        Map<String, SoundDefinition> byKey = new LinkedHashMap<String, SoundDefinition>();
        Map<String, SoundDefinition> bySoundId = new LinkedHashMap<String, SoundDefinition>();

        for (SoundDefinition def : defs) {
            byKey.put(def.key().toLowerCase(Locale.ROOT), def);
            bySoundId.put(def.soundId().toLowerCase(Locale.ROOT), def);
        }

        SOUNDS = Collections.unmodifiableList(defs);
        BY_KEY = Collections.unmodifiableMap(byKey);
        BY_SOUND_ID = Collections.unmodifiableMap(bySoundId);

        SoundDefinition defaultSound = BY_SOUND_ID.get(DEFAULT_SOUND_ID);
        if (defaultSound == null) {
            defaultSound = SOUNDS.isEmpty()
                    ? new SoundDefinition(DEFAULT_SOUND_ID, DEFAULT_SOUND_ID, "Note Pling")
                    : SOUNDS.get(0);
        }
        DEFAULT_SOUND = defaultSound;

        registerAlias(byKey, "pling", "note.pling");
        registerAlias(byKey, "hat", "note.hat");
        registerAlias(byKey, "bass", "note.bass");
        registerAlias(byKey, "harp", "note.harp");
        registerAlias(byKey, "orb", "random.orb");
        registerAlias(byKey, "click", "random.click");
        registerAlias(byKey, "anvil", "random.anvil_land");
        registerAlias(byKey, "pop", "random.pop");
    }

    private BlockhitSounds() {
    }

    public static List<SoundDefinition> all() {
        return SOUNDS;
    }

    public static SoundDefinition findByKey(String key) {
        if (key == null) {
            return null;
        }
        return BY_KEY.get(key.trim().toLowerCase(Locale.ROOT));
    }

    public static SoundDefinition findById(String soundId) {
        if (soundId == null) {
            return null;
        }

        String normalized = normalizeSoundToken(soundId);
        SoundDefinition found = BY_SOUND_ID.get(normalized);
        return found != null ? found : BY_KEY.get(normalized);
    }

    public static SoundDefinition resolveUserToken(String token) {
        if (token == null) {
            return null;
        }

        SoundDefinition direct = findById(token);
        if (direct != null) {
            return direct;
        }

        String normalized = normalizeSoundToken(token);
        if (normalized.isEmpty()) {
            return null;
        }

        String dotted = normalized.replace('_', '.').replace('-', '.');
        direct = findById(dotted);
        if (direct != null) {
            return direct;
        }

        SoundDefinition suffixMatch = null;
        for (SoundDefinition def : SOUNDS) {
            String id = def.soundId();
            if (id.endsWith("." + normalized)) {
                if (suffixMatch != null) {
                    return null;
                }
                suffixMatch = def;
            }
        }
        return suffixMatch;
    }

    public static int getPresetIndex(String soundId) {
        if (soundId == null) {
            return 0;
        }
        String normalized = normalizeSoundToken(soundId);
        for (int i = 0; i < PRESET_SOUND_IDS.length; i++) {
            if (PRESET_SOUND_IDS[i].equalsIgnoreCase(normalized)) {
                return i;
            }
        }
        return PRESET_SOUND_IDS.length; // "Custom Sound ID (Below)"
    }

    private static List<SoundDefinition> loadCatalog() {
        InputStream stream = BlockhitSounds.class.getResourceAsStream(CATALOG_RESOURCE);
        if (stream == null) {
            return Collections.singletonList(new SoundDefinition(DEFAULT_SOUND_ID, DEFAULT_SOUND_ID, "Note Pling"));
        }

        List<SoundDefinition> defs = new ArrayList<SoundDefinition>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String soundId = normalizeSoundToken(line);
                if (soundId.isEmpty() || soundId.startsWith("#")) {
                    continue;
                }
                defs.add(new SoundDefinition(soundId, soundId, formatLabel(soundId)));
            }
        } catch (IOException ex) {
            return Collections.singletonList(new SoundDefinition(DEFAULT_SOUND_ID, DEFAULT_SOUND_ID, "Note Pling"));
        }

        if (defs.isEmpty()) {
            return Collections.singletonList(new SoundDefinition(DEFAULT_SOUND_ID, DEFAULT_SOUND_ID, "Note Pling"));
        }
        return defs;
    }

    private static void registerAlias(Map<String, SoundDefinition> byKey, String alias, String targetSoundId) {
        SoundDefinition target = byKey.get(targetSoundId.toLowerCase(Locale.ROOT));
        if (target != null) {
            byKey.put(alias.toLowerCase(Locale.ROOT), target);
        }
    }

    private static String normalizeSoundToken(String raw) {
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        if (trimmed.startsWith("minecraft:")) {
            trimmed = trimmed.substring("minecraft:".length());
        }
        return trimmed;
    }

    private static String formatLabel(String soundId) {
        String normalized = soundId.replace('.', ' ').replace('_', ' ');
        String[] parts = normalized.split("\\s+");
        StringBuilder builder = new StringBuilder();

        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                builder.append(part.substring(1));
            }
        }
        return builder.length() == 0 ? soundId : builder.toString();
    }
}
