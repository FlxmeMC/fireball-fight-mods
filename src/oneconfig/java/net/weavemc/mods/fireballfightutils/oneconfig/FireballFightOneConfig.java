package net.weavemc.mods.fireballfightutils.oneconfig;

import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.blockhitsound.BlockhitSoundMod;
import net.weavemc.mods.fireballfightutils.blockhitsound.BlockhitSounds;
import net.weavemc.mods.fireballfightutils.blockhitsound.SoundDefinition;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneMode;
import net.weavemc.mods.fireballfightutils.timer.TimerMod;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.annotations.Button;
import org.polyfrost.oneconfig.api.config.v1.annotations.Dropdown;
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;
import org.polyfrost.oneconfig.api.config.v1.annotations.Text;

public final class FireballFightOneConfig extends Config {
    @Switch(
            title = "Enable Fireball Fight Utils",
            description = "Master toggle for all Fireball Fight Utils modules (active on Minemen Club)"
    )
    public boolean enabled = FireballFightConfig.isModEnabled();

    // --- Blockhit Sound ---
    @Switch(
            title = "Blockhit Sound",
            description = "Play a sound cue when you block an incoming attack with your sword",
            subcategory = "Blockhit Sound"
    )
    public boolean blockhitSound = FireballFightConfig.isBlockhitSoundRawEnabled();

    @Dropdown(
            title = "Blockhit Sound Preset",
            description = "Select a built-in 1.8.9 sound preset or choose 'Custom Sound ID (Below)'",
            subcategory = "Blockhit Sound",
            options = {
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
            }
    )
    public int blockhitSoundPreset = BlockhitSounds.getPresetIndex(FireballFightConfig.getBlockhitSoundId());

    @Text(
            title = "Custom Sound ID",
            description = "Any 1.8.9 sound ID (used when preset is set to Custom Sound ID, or type any sound ID here)",
            subcategory = "Blockhit Sound",
            placeholder = "note.pling"
    )
    public String blockhitCustomSoundId = FireballFightConfig.getBlockhitSoundId();

    @Slider(
            title = "Blockhit Volume",
            description = "Volume of the blockhit sound cue",
            subcategory = "Blockhit Sound",
            min = 0.0F,
            max = 1.0F,
            step = 0.05F
    )
    public float blockhitVolume = FireballFightConfig.getBlockhitVolume();

    @Slider(
            title = "Blockhit Pitch",
            description = "Pitch of the blockhit sound cue",
            subcategory = "Blockhit Sound",
            min = 0.5F,
            max = 2.0F,
            step = 0.05F
    )
    public float blockhitPitch = FireballFightConfig.getBlockhitPitch();

    @Button(
            title = "Preview Blockhit Sound",
            description = "Play the configured blockhit sound cue right now (while in a world)",
            text = "Play Sound",
            subcategory = "Blockhit Sound"
    )
    public void previewBlockhitSound() {
        BlockhitSoundMod.playTestSoundUnchecked();
    }

    // --- End Stone Glass ---
    @Switch(
            title = "End Stone Glass",
            description = "Render End Stone defense blocks as see-through glass (or faded ghost blocks with invisible glass packs). Also toggleable via /endstone",
            subcategory = "End Stone Glass"
    )
    public boolean endstoneGlass = FireballFightConfig.isEndstoneRawEnabled();

    @Dropdown(
            title = "End Stone Glass Radius",
            description = "Only convert End Stone within radius of a bed, or always convert all End Stone",
            subcategory = "End Stone Glass",
            options = {"3 blocks", "5 blocks", "Always"}
    )
    public int endstoneRadius = FireballFightConfig.getEndstoneMode().toDropdownIndex();

    // --- SpawnProt ---
    @Switch(
            title = "SpawnProt Timer",
            description = "Show opponent respawn and spawn protection countdowns after kills (reposition/scale in OneClient HUD Editor)",
            subcategory = "SpawnProt"
    )
    public boolean spawnProt = FireballFightConfig.isSpawnProtRawEnabled();

    @Slider(
            title = "Respawn Countdown (Seconds)",
            description = "Duration of the opponent respawn timer in seconds",
            subcategory = "SpawnProt",
            min = 0.5F,
            max = 10.0F,
            step = 0.5F
    )
    public float respawnSeconds = FireballFightConfig.getRespawnTicks() / 20.0F;

    @Slider(
            title = "Spawn Protection (Seconds)",
            description = "Duration of opponent spawn protection after respawning in seconds",
            subcategory = "SpawnProt",
            min = 0.5F,
            max = 10.0F,
            step = 0.5F
    )
    public float spawnProtSeconds = FireballFightConfig.getSpawnProtTicks() / 20.0F;

    // --- Timer ---
    @Switch(
            title = "Match Timer",
            description = "Automatically time Fireball Fight matches and support /timer [start|stop|reset] (reposition/scale in OneClient HUD Editor)",
            subcategory = "Timer"
    )
    public boolean timer = FireballFightConfig.isTimerRawEnabled();

    @Button(
            title = "Start / Stop Match Timer",
            description = "Manually start or stop the match timer",
            text = "Start / Stop",
            subcategory = "Timer"
    )
    public void toggleTimer() {
        TimerMod.getCommand().execute(new String[]{"toggle"});
    }

    @Button(
            title = "Reset Match Timer",
            description = "Clear and hide the match timer",
            text = "Reset",
            subcategory = "Timer"
    )
    public void resetTimer() {
        TimerMod.getCommand().execute(new String[]{"reset"});
    }

    public FireballFightOneConfig() {
        super("fireballfightutils.json", "/assets/fireballfightutils/icon.svg", "Fireball Fight Utils", Category.COMBAT);
    }

    public void initSync() {
        pushToCoreConfig();

        addCallback("enabled", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setModEnabled(enabled);
        }));
        addCallback("blockhitSound", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setBlockhitSoundEnabled(blockhitSound);
        }));
        addCallback("blockhitSoundPreset", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            if (blockhitSoundPreset >= 0 && blockhitSoundPreset < BlockhitSounds.PRESET_SOUND_IDS.length) {
                String presetId = BlockhitSounds.PRESET_SOUND_IDS[blockhitSoundPreset];
                blockhitCustomSoundId = presetId;
                FireballFightConfig.setBlockhitSoundId(presetId);
                save();
            }
        }));
        addCallback("blockhitCustomSoundId", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            SoundDefinition resolved = BlockhitSounds.resolveUserToken(blockhitCustomSoundId);
            if (resolved != null) {
                FireballFightConfig.setBlockhitSound(resolved);
                int presetIdx = BlockhitSounds.getPresetIndex(resolved.soundId());
                if (blockhitSoundPreset != presetIdx) {
                    blockhitSoundPreset = presetIdx;
                    save();
                }
            }
        }));
        addCallback("blockhitVolume", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setBlockhitVolume(blockhitVolume);
        }));
        addCallback("blockhitPitch", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setBlockhitPitch(blockhitPitch);
        }));
        addCallback("endstoneGlass", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setEndstoneEnabled(endstoneGlass);
        }));
        addCallback("endstoneRadius", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setEndstoneMode(EndstoneMode.fromDropdownIndex(endstoneRadius));
        }));
        addCallback("spawnProt", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setSpawnProtEnabled(spawnProt);
        }));
        addCallback("respawnSeconds", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setRespawnTicks(Math.max(1, Math.round(respawnSeconds * 20.0F)));
        }));
        addCallback("spawnProtSeconds", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setSpawnProtTicks(Math.max(1, Math.round(spawnProtSeconds * 20.0F)));
        }));
        addCallback("timer", () -> FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setTimerEnabled(timer);
        }));

        FireballFightConfig.addSyncListener(this::pullFromCoreConfig);
    }

    private void pushToCoreConfig() {
        FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setModEnabled(enabled);
            FireballFightConfig.setBlockhitSoundEnabled(blockhitSound);
            if (blockhitSoundPreset >= 0 && blockhitSoundPreset < BlockhitSounds.PRESET_SOUND_IDS.length) {
                String presetId = BlockhitSounds.PRESET_SOUND_IDS[blockhitSoundPreset];
                if (blockhitCustomSoundId == null || blockhitCustomSoundId.trim().isEmpty()) {
                    blockhitCustomSoundId = presetId;
                }
                FireballFightConfig.setBlockhitSoundId(presetId);
            } else if (blockhitCustomSoundId != null && !blockhitCustomSoundId.trim().isEmpty()) {
                FireballFightConfig.setBlockhitSoundId(blockhitCustomSoundId);
            }
            FireballFightConfig.setBlockhitVolume(blockhitVolume);
            FireballFightConfig.setBlockhitPitch(blockhitPitch);
            FireballFightConfig.setEndstoneEnabled(endstoneGlass);
            FireballFightConfig.setEndstoneMode(EndstoneMode.fromDropdownIndex(endstoneRadius));
            FireballFightConfig.setSpawnProtEnabled(spawnProt);
            FireballFightConfig.setRespawnTicks(Math.max(1, Math.round(respawnSeconds * 20.0F)));
            FireballFightConfig.setSpawnProtTicks(Math.max(1, Math.round(spawnProtSeconds * 20.0F)));
            FireballFightConfig.setTimerEnabled(timer);
        });
    }

    private void pullFromCoreConfig() {
        enabled = FireballFightConfig.isModEnabled();
        blockhitSound = FireballFightConfig.isBlockhitSoundRawEnabled();
        blockhitCustomSoundId = FireballFightConfig.getBlockhitSoundId();
        blockhitSoundPreset = BlockhitSounds.getPresetIndex(blockhitCustomSoundId);
        blockhitVolume = FireballFightConfig.getBlockhitVolume();
        blockhitPitch = FireballFightConfig.getBlockhitPitch();
        endstoneGlass = FireballFightConfig.isEndstoneRawEnabled();
        endstoneRadius = FireballFightConfig.getEndstoneMode().toDropdownIndex();
        spawnProt = FireballFightConfig.isSpawnProtRawEnabled();
        respawnSeconds = FireballFightConfig.getRespawnTicks() / 20.0F;
        spawnProtSeconds = FireballFightConfig.getSpawnProtTicks() / 20.0F;
        timer = FireballFightConfig.isTimerRawEnabled();
        save();
    }
}
