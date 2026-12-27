package net.weavemc.mods.fireballfightutils;

import net.fabricmc.loader.api.FabricLoader;
import net.weavemc.mods.fireballfightutils.blockhitsound.BlockhitSounds;
import net.weavemc.mods.fireballfightutils.blockhitsound.SoundDefinition;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneFeature;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneMode;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public final class FireballFightConfig {
    private static final long DEFAULT_DEBOUNCE_MILLIS = 250L;
    private static final long DEFAULT_MAX_DELAY_MILLIS = 1_000L;

    private static final List<Runnable> SYNC_LISTENERS = new CopyOnWriteArrayList<Runnable>();
    // Lock order: IO_LOCK -> SAVE_LOCK. Setters only ever acquire SAVE_LOCK so they never block on disk I/O.
    private static final Object IO_LOCK = new Object();
    private static final Object SAVE_LOCK = new Object();
    private static final AtomicLong WRITE_COUNT = new AtomicLong();

    private static volatile long debounceMillis = DEFAULT_DEBOUNCE_MILLIS;
    private static volatile long maxDelayMillis = DEFAULT_MAX_DELAY_MILLIS;
    private static volatile Path configPathOverride;
    private static volatile Path cachedFabricConfigPath;

    private static boolean savePending;
    private static long firstPendingNanos;
    private static long nextWriteNanos;
    private static Thread writerThread;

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
        if (modEnabled == enabled) {
            return;
        }
        modEnabled = enabled;
        save();
        notifySyncListeners();
        EndstoneFeature.onSettingsChanged();
    }

    public static boolean isBlockhitSoundEnabled() {
        return modEnabled && blockhitSoundEnabled;
    }

    public static boolean isBlockhitSoundRawEnabled() {
        return blockhitSoundEnabled;
    }

    public static void setBlockhitSoundEnabled(boolean enabled) {
        if (blockhitSoundEnabled == enabled) {
            return;
        }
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
        String targetId = target.soundId();
        if (targetId.equals(blockhitSoundId)) {
            return;
        }
        blockhitSoundId = targetId;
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
        float clamped = clamp(volume, 0.0F, 1.0F);
        if (Float.compare(blockhitVolume, clamped) == 0) {
            return;
        }
        blockhitVolume = clamped;
        save();
        notifySyncListeners();
    }

    public static float getBlockhitPitch() {
        return blockhitPitch;
    }

    public static void setBlockhitPitch(float pitch) {
        float clamped = clamp(pitch, 0.5F, 2.0F);
        if (Float.compare(blockhitPitch, clamped) == 0) {
            return;
        }
        blockhitPitch = clamped;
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
        if (endstoneEnabled == enabled) {
            return;
        }
        endstoneEnabled = enabled;
        save();
        notifySyncListeners();
        EndstoneFeature.onSettingsChanged();
    }

    public static EndstoneMode getEndstoneMode() {
        return endstoneMode;
    }

    public static void setEndstoneMode(EndstoneMode mode) {
        EndstoneMode target = mode != null ? mode : EndstoneMode.RADIUS_5;
        if (endstoneMode == target) {
            return;
        }
        endstoneMode = target;
        save();
        notifySyncListeners();
        EndstoneFeature.onSettingsChanged();
    }

    public static boolean isSpawnProtEnabled() {
        return modEnabled && spawnProtEnabled;
    }

    public static boolean isSpawnProtRawEnabled() {
        return spawnProtEnabled;
    }

    public static void setSpawnProtEnabled(boolean enabled) {
        if (spawnProtEnabled == enabled) {
            return;
        }
        spawnProtEnabled = enabled;
        save();
        notifySyncListeners();
    }

    public static float getSpawnProtX() {
        return spawnProtX;
    }

    public static void setSpawnProtX(float x) {
        if (Float.compare(spawnProtX, x) == 0) {
            return;
        }
        spawnProtX = x;
        save();
    }

    public static float getSpawnProtY() {
        return spawnProtY;
    }

    public static void setSpawnProtY(float y) {
        if (Float.compare(spawnProtY, y) == 0) {
            return;
        }
        spawnProtY = y;
        save();
    }

    public static float getSpawnProtScale() {
        return spawnProtScale;
    }

    public static void setSpawnProtScale(float scale) {
        float clamped = clamp(scale, 0.25F, 4.0F);
        if (Float.compare(spawnProtScale, clamped) == 0) {
            return;
        }
        spawnProtScale = clamped;
        save();
    }

    public static int getRespawnTicks() {
        return respawnTicks;
    }

    public static void setRespawnTicks(int ticks) {
        int clamped = clampInt(ticks, 1, 200);
        if (respawnTicks == clamped) {
            return;
        }
        respawnTicks = clamped;
        save();
        notifySyncListeners();
    }

    public static int getSpawnProtTicks() {
        return spawnProtTicks;
    }

    public static void setSpawnProtTicks(int ticks) {
        int clamped = clampInt(ticks, 1, 200);
        if (spawnProtTicks == clamped) {
            return;
        }
        spawnProtTicks = clamped;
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
        if (timerEnabled == enabled) {
            return;
        }
        timerEnabled = enabled;
        save();
        notifySyncListeners();
    }

    public static float getTimerX() {
        return timerX;
    }

    public static void setTimerX(float x) {
        if (Float.compare(timerX, x) == 0) {
            return;
        }
        timerX = x;
        save();
    }

    public static float getTimerY() {
        return timerY;
    }

    public static void setTimerY(float y) {
        if (Float.compare(timerY, y) == 0) {
            return;
        }
        timerY = y;
        save();
    }

    public static float getTimerScale() {
        return timerScale;
    }

    public static void setTimerScale(float scale) {
        float clamped = clamp(scale, 0.25F, 4.0F);
        if (Float.compare(timerScale, clamped) == 0) {
            return;
        }
        timerScale = clamped;
        save();
    }

    public static boolean isTimerCentered() {
        return timerCentered;
    }

    public static void setTimerCentered(boolean centered) {
        if (timerCentered == centered) {
            return;
        }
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
        if (getConfigPath() == null) {
            return;
        }
        synchronized (SAVE_LOCK) {
            long now = System.nanoTime();
            long debounceNanos = TimeUnit.MILLISECONDS.toNanos(Math.max(0L, debounceMillis));
            long maxDelayNanos = TimeUnit.MILLISECONDS.toNanos(Math.max(0L, maxDelayMillis));
            if (!savePending) {
                savePending = true;
                firstPendingNanos = now;
            }
            long debouncedTarget = now + debounceNanos;
            long maxTarget = firstPendingNanos + maxDelayNanos;
            nextWriteNanos = (debouncedTarget - maxTarget <= 0L) ? debouncedTarget : maxTarget;
            ensureWriterThreadLocked();
            SAVE_LOCK.notifyAll();
        }
    }

    public static void flush() {
        synchronized (IO_LOCK) {
            Path configPath;
            Properties props;
            synchronized (SAVE_LOCK) {
                if (!savePending) {
                    return;
                }
                savePending = false;
                firstPendingNanos = 0L;
                nextWriteNanos = 0L;
                configPath = getConfigPath();
                if (configPath == null) {
                    return;
                }
                props = captureProperties();
            }
            writeSnapshot(configPath, props);
        }
    }

    private static void ensureWriterThreadLocked() {
        if (writerThread != null && writerThread.isAlive()) {
            return;
        }
        Thread thread = new Thread(FireballFightConfig::runWriterLoop, "fireballfightutils-config-saver");
        thread.setDaemon(true);
        writerThread = thread;
        thread.start();
    }

    private static void runWriterLoop() {
        while (true) {
            synchronized (SAVE_LOCK) {
                while (!savePending) {
                    try {
                        SAVE_LOCK.wait();
                    } catch (InterruptedException ignored) {
                    }
                }
                while (savePending) {
                    long remainingNanos = nextWriteNanos - System.nanoTime();
                    if (remainingNanos <= 0L) {
                        break;
                    }
                    long waitMillis = remainingNanos / 1_000_000L;
                    int waitNanos = (int) (remainingNanos % 1_000_000L);
                    try {
                        SAVE_LOCK.wait(waitMillis, waitNanos);
                    } catch (InterruptedException ignored) {
                    }
                }
            }
            flush();
        }
    }

    private static Properties captureProperties() {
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
        return props;
    }

    private static void writeSnapshot(Path configPath, Properties props) {
        Path parent = configPath.getParent();
        if (parent == null) {
            parent = configPath.toAbsolutePath().getParent();
        }
        String fileName = configPath.getFileName() != null
                ? configPath.getFileName().toString()
                : "fireballfightutils.properties";
        Path tmp = parent != null ? parent.resolve(fileName + ".tmp") : null;
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path targetWrite = tmp != null ? tmp : configPath;
            try (OutputStream out = Files.newOutputStream(targetWrite)) {
                props.store(out, "Fireball Fight Utils configuration");
            }
            if (tmp != null) {
                try {
                    Files.move(tmp, configPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(tmp, configPath, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            WRITE_COUNT.incrementAndGet();
        } catch (IOException ignored) {
            if (tmp != null) {
                try {
                    Files.deleteIfExists(tmp);
                } catch (IOException deleteIgnored) {
                }
            }
        }
    }

    private static Path getConfigPath() {
        Path override = configPathOverride;
        if (override != null) {
            return override;
        }
        Path cached = cachedFabricConfigPath;
        if (cached != null) {
            return cached;
        }
        try {
            Path resolved = FabricLoader.getInstance().getConfigDir().resolve("fireballfightutils.properties");
            cachedFabricConfigPath = resolved;
            return resolved;
        } catch (Throwable ignored) {
            String userHome = System.getProperty("user.home");
            if (userHome == null || userHome.trim().isEmpty()) {
                return null;
            }
            return Paths.get(userHome, ".weave", "config", "fireballfightutils.properties");
        }
    }

    static void setConfigPathOverrideForTest(Path path) {
        synchronized (IO_LOCK) {
            synchronized (SAVE_LOCK) {
                savePending = false;
                firstPendingNanos = 0L;
                nextWriteNanos = 0L;
                configPathOverride = path;
                WRITE_COUNT.set(0L);
            }
        }
    }

    static void setDebounceForTest(long debounceMs, long maxDelayMs) {
        debounceMillis = debounceMs;
        maxDelayMillis = maxDelayMs;
    }

    static long getWriteCountForTest() {
        return WRITE_COUNT.get();
    }

    static void resetSaveStateForTest() {
        synchronized (IO_LOCK) {
            synchronized (SAVE_LOCK) {
                savePending = false;
                firstPendingNanos = 0L;
                nextWriteNanos = 0L;
                configPathOverride = null;
                debounceMillis = DEFAULT_DEBOUNCE_MILLIS;
                maxDelayMillis = DEFAULT_MAX_DELAY_MILLIS;
                WRITE_COUNT.set(0L);
                SYNC_LISTENERS.clear();
            }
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
