package net.weavemc.mods.fireballfightutils;

import net.fabricmc.loader.api.FabricLoader;
import net.weavemc.mods.fireballfightutils.blockhitsound.BlockhitSounds;
import net.weavemc.mods.fireballfightutils.blockhitsound.SoundDefinition;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneMode;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;

public final class FireballFightConfig {
    private static final List<Runnable> SYNC_LISTENERS = new CopyOnWriteArrayList<Runnable>();

    private static volatile boolean modEnabled = true;

    // Blockhit Sound
    private static volatile boolean blockhitSoundEnabled = true;
    private static volatile String blockhitSoundId = BlockhitSounds.DEFAULT_SOUND.soundId();
    private static volatile float blockhitVolume = 1.0F;
    private static volatile float blockhitPitch = 2.0F;

    // End Stone Glass
    private static volatile boolean endstoneEnabled = false;
    private static volatile EndstoneMode endstoneMode = EndstoneMode.RADIUS_5;

    // SpawnProt
    private static volatile boolean spawnProtEnabled = true;
    private static volatile float spawnProtX = 10.0F;
    private static volatile float spawnProtY = 10.0F;
    private static volatile float spawnProtScale = 1.0F;
    private static volatile int respawnTicks = 60;
    private static volatile int spawnProtTicks = 50;

    // Timer
    private static volatile boolean timerEnabled = true;
    private static volatile float timerX = 0.0F;
    private static volatile float timerY = 10.0F;
    private static volatile float timerScale = 1.0F;
    private static volatile boolean timerCentered = true;

    private static volatile boolean suppressSyncNotification = false;

    private FireballFightConfig() {
    }

    public static void addSyncListener(Runnable listener) {
        if (listener != null) {
            SYNC_LISTENERS.add(listener);
        }
    }

    private static void notifySyncListeners() {
        if (suppressSyncNotification) {
            return;
        }
        for (Runnable listener : SYNC_LISTENERS) {
            try {
                listener.run();
            } catch (Throwable ignored) {
            }
        }
    }

    public static void runWithoutSyncNotification(Runnable action) {
        boolean previous = suppressSyncNotification;
        suppressSyncNotification = true;
        try {
            action.run();
        } finally {
            suppressSyncNotification = previous;
        }
    }

    public static boolean isModEnabled() {
        return modEnabled;
    }

    public static void setModEnabled(boolean enabled) {
        modEnabled = enabled;
        save();
        EndstoneFeature.onSettingsChanged();
    }

    public static boolean isBlockhitSoundEnabled() {
        return modEnabled && blockhitSoundEnabled;
    }

    public static boolean isBlockhitSoundRawEnabled() {
        return blockhitSoundEnabled;
    }

    public static void setBlockhitSoundEnabled(boolean enabled) {
        blockhitSoundEnabled = enabled;
        save();
        notifySyncListeners();
    }

    public static SoundDefinition getBlockhitSound() {
        SoundDefinition resolved = BlockhitSounds.findById(blockhitSoundId);
        return resolved != null ? resolved : BlockhitSounds.DEFAULT_SOUND;
    }

    public static String getBlockhitSoundId() {
        return getBlockhitSound().soundId();
    }

    public static void setBlockhitSound(SoundDefinition sound) {
        SoundDefinition target = sound != null ? sound : BlockhitSounds.DEFAULT_SOUND;
        blockhitSoundId = target.soundId();
        save();
        notifySyncListeners();
    }

    public static void setBlockhitSoundId(String soundId) {
        SoundDefinition resolved = BlockhitSounds.findById(soundId);
        if (resolved == null) {
            resolved = BlockhitSounds.resolveUserToken(soundId);
        }
        setBlockhitSound(resolved != null ? resolved : BlockhitSounds.DEFAULT_SOUND);
    }

    public static float getBlockhitVolume() {
        return blockhitVolume;
    }

    public static void setBlockhitVolume(float volume) {
        blockhitVolume = clamp(volume, 0.0F, 1.0F);
        save();
        notifySyncListeners();
    }

    public static float getBlockhitPitch() {
        return blockhitPitch;
    }

    public static void setBlockhitPitch(float pitch) {
        blockhitPitch = clamp(pitch, 0.5F, 2.0F);
        save();
        notifySyncListeners();
    }

    public static boolean isEndstoneEnabled() {
        return modEnabled && endstoneEnabled;
    }

    public static boolean isEndstoneRawEnabled() {
        return endstoneEnabled;
    }

    public static void setEndstoneEnabled(boolean enabled) {
        boolean changed = endstoneEnabled != enabled;
        endstoneEnabled = enabled;
        save();
        notifySyncListeners();
        if (changed) {
            EndstoneFeature.onSettingsChanged();
        }
    }

    public static EndstoneMode getEndstoneMode() {
        return endstoneMode;
    }

    public static void setEndstoneMode(EndstoneMode mode) {
        EndstoneMode target = mode != null ? mode : EndstoneMode.RADIUS_5;
        boolean changed = endstoneMode != target;
        endstoneMode = target;
        save();
        notifySyncListeners();
        if (changed) {
            EndstoneFeature.onSettingsChanged();
        }
    }

    public static boolean isSpawnProtEnabled() {
        return modEnabled && spawnProtEnabled;
    }

    public static boolean isSpawnProtRawEnabled() {
        return spawnProtEnabled;
    }

    public static void setSpawnProtEnabled(boolean enabled) {
        spawnProtEnabled = enabled;
        save();
        notifySyncListeners();
    }

    public static float getSpawnProtX() {
        return spawnProtX;
    }

    public static void setSpawnProtX(float x) {
        spawnProtX = x;
        save();
    }

    public static float getSpawnProtY() {
        return spawnProtY;
    }

    public static void setSpawnProtY(float y) {
        spawnProtY = y;
        save();
    }

    public static float getSpawnProtScale() {
        return spawnProtScale;
    }

    public static void setSpawnProtScale(float scale) {
        spawnProtScale = clamp(scale, 0.25F, 4.0F);
        save();
    }

    public static int getRespawnTicks() {
        return respawnTicks;
    }

    public static void setRespawnTicks(int ticks) {
        respawnTicks = clampInt(ticks, 1, 200);
        save();
        notifySyncListeners();
    }

    public static int getSpawnProtTicks() {
        return spawnProtTicks;
    }

    public static void setSpawnProtTicks(int ticks) {
        spawnProtTicks = clampInt(ticks, 1, 200);
        save();
        notifySyncListeners();
    }

    public static boolean isTimerEnabled() {
        return modEnabled && timerEnabled;
    }

    public static boolean isTimerRawEnabled() {
        return timerEnabled;
    }

    public static void setTimerEnabled(boolean enabled) {
        timerEnabled = enabled;
        save();
        notifySyncListeners();
    }

    public static float getTimerX() {
        return timerX;
    }

    public static void setTimerX(float x) {
        timerX = x;
        save();
    }

    public static float getTimerY() {
        return timerY;
    }

    public static void setTimerY(float y) {
        timerY = y;
        save();
    }

    public static float getTimerScale() {
        return timerScale;
    }

    public static void setTimerScale(float scale) {
        timerScale = clamp(scale, 0.25F, 4.0F);
        save();
    }

    public static boolean isTimerCentered() {
        return timerCentered;
    }

    public static void setTimerCentered(boolean centered) {
        timerCentered = centered;
        save();
    }

    public static void load() {
        Path configPath = getConfigPath();
        if (configPath == null) {
            return;
        }
        if (!Files.isRegularFile(configPath)) {
            migrateLegacyWeaveConfigs();
            save();
            return;
        }

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(configPath)) {
            props.load(in);
        } catch (IOException ignored) {
            return;
        }

        modEnabled = parseBoolean(props.getProperty("mod.enabled"), true);
        blockhitSoundEnabled = parseBoolean(props.getProperty("blockhitSound.enabled"), true);

        SoundDefinition sound = BlockhitSounds.findById(props.getProperty("blockhitSound.sound"));
        if (sound != null) {
            blockhitSoundId = sound.soundId();
        }
        blockhitVolume = clamp(parseFloat(props.getProperty("blockhitSound.volume"), 1.0F), 0.0F, 1.0F);
        blockhitPitch = clamp(parseFloat(props.getProperty("blockhitSound.pitch"), 2.0F), 0.5F, 2.0F);

        endstoneEnabled = parseBoolean(props.getProperty("endstone.enabled"), false);
        endstoneMode = EndstoneMode.fromConfigValue(props.getProperty("endstone.mode"));

        spawnProtEnabled = parseBoolean(props.getProperty("spawnProt.enabled"), true);
        spawnProtX = parseFloat(props.getProperty("spawnProt.x"), 10.0F);
        spawnProtY = parseFloat(props.getProperty("spawnProt.y"), 10.0F);
        spawnProtScale = clamp(parseFloat(props.getProperty("spawnProt.scale"), 1.0F), 0.25F, 4.0F);
        respawnTicks = clampInt(parseInt(props.getProperty("spawnProt.respawnTicks"), 60), 1, 200);
        spawnProtTicks = clampInt(parseInt(props.getProperty("spawnProt.spawnProtTicks"), 50), 1, 200);

        timerEnabled = parseBoolean(props.getProperty("timer.enabled"), true);
        timerX = parseFloat(props.getProperty("timer.x"), 0.0F);
        timerY = parseFloat(props.getProperty("timer.y"), 10.0F);
        timerScale = clamp(parseFloat(props.getProperty("timer.scale"), 1.0F), 0.25F, 4.0F);
        timerCentered = parseBoolean(props.getProperty("timer.centered"), true);
    }

    public static void save() {
        Path configPath = getConfigPath();
        if (configPath == null) {
            return;
        }
        Properties props = new Properties();
        props.setProperty("mod.enabled", Boolean.toString(modEnabled));
        props.setProperty("blockhitSound.enabled", Boolean.toString(blockhitSoundEnabled));
        props.setProperty("blockhitSound.sound", blockhitSoundId);
        props.setProperty("blockhitSound.volume", Float.toString(blockhitVolume));
        props.setProperty("blockhitSound.pitch", Float.toString(blockhitPitch));
        props.setProperty("endstone.enabled", Boolean.toString(endstoneEnabled));
        props.setProperty("endstone.mode", endstoneMode.configValue());
        props.setProperty("spawnProt.enabled", Boolean.toString(spawnProtEnabled));
        props.setProperty("spawnProt.x", Float.toString(spawnProtX));
        props.setProperty("spawnProt.y", Float.toString(spawnProtY));
        props.setProperty("spawnProt.scale", Float.toString(spawnProtScale));
        props.setProperty("spawnProt.respawnTicks", Integer.toString(respawnTicks));
        props.setProperty("spawnProt.spawnProtTicks", Integer.toString(spawnProtTicks));
        props.setProperty("timer.enabled", Boolean.toString(timerEnabled));
        props.setProperty("timer.x", Float.toString(timerX));
        props.setProperty("timer.y", Float.toString(timerY));
        props.setProperty("timer.scale", Float.toString(timerScale));
        props.setProperty("timer.centered", Boolean.toString(timerCentered));

        try {
            Path parent = configPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(configPath)) {
                props.store(out, "Fireball Fight Utils configuration");
            }
        } catch (IOException ignored) {
        }
    }

    private static Path getConfigPath() {
        try {
            return FabricLoader.getInstance().getConfigDir().resolve("fireballfightutils.properties");
        } catch (Throwable ignored) {
            String userHome = System.getProperty("user.home");
            if (userHome == null || userHome.trim().isEmpty()) {
                return null;
            }
            return Paths.get(userHome, ".weave", "config", "fireballfightutils.properties");
        }
    }

    private static void migrateLegacyWeaveConfigs() {
        String userHome = System.getProperty("user.home");
        if (userHome == null || userHome.trim().isEmpty()) {
            return;
        }
        Path blockhitPath = Paths.get(userHome, ".weave", "config", "blockhit-sound.properties");
        if (Files.isRegularFile(blockhitPath)) {
            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(blockhitPath)) {
                props.load(in);
                SoundDefinition sound = BlockhitSounds.findById(props.getProperty("sound"));
                if (sound != null) {
                    blockhitSoundId = sound.soundId();
                }
                blockhitVolume = clamp(parseFloat(props.getProperty("volume"), blockhitVolume), 0.0F, 1.0F);
                blockhitPitch = clamp(parseFloat(props.getProperty("pitch"), blockhitPitch), 0.5F, 2.0F);
            } catch (IOException ignored) {
            }
        }

        Path endstonePath = Paths.get(userHome, ".weave", "config", "endstone-mod.properties");
        if (Files.isRegularFile(endstonePath)) {
            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(endstonePath)) {
                props.load(in);
                String enabledValue = props.getProperty("enabled");
                if (enabledValue != null) {
                    endstoneEnabled = Boolean.parseBoolean(enabledValue.trim());
                }
                endstoneMode = EndstoneMode.fromConfigValue(props.getProperty("mode"));
            } catch (IOException ignored) {
            }
        }
    }

    private static boolean parseBoolean(String value, boolean fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return Boolean.parseBoolean(value.trim());
    }

    private static float parseFloat(String value, float fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        try {
            float parsed = Float.parseFloat(value.trim());
            return Float.isNaN(parsed) || Float.isInfinite(parsed) ? fallback : parsed;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int parseInt(String value, int fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static float clamp(float value, float min, float max) {
        if (Float.isNaN(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
