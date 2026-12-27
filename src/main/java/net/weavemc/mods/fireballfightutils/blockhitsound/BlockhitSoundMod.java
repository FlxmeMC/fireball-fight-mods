package net.weavemc.mods.fireballfightutils.blockhitsound;

import net.minecraft.client.Minecraft;
import net.minecraft.network.packet.Packet;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

public final class BlockhitSoundMod {
    private static final CombatSampler SAMPLER = new CombatSampler(
            new BlockhitDetector(),
            BlockhitSoundMod::playConfiguredSound
    );

    private BlockhitSoundMod() {
    }

    public static void init() {
        MinecraftClientEvents.TICK_END.register(BlockhitSoundMod::onTickEnd);
        MinecraftClientEvents.STOP.register(mc -> FireballFightConfig.flush());
    }

    private static void onTickEnd(Minecraft mc) {
        if (!ServerContext.isAllowed() || !FireballFightConfig.isBlockhitSoundEnabled()) {
            SAMPLER.reset();
            return;
        }
        SAMPLER.onTick();
    }

    public static void onPacketReceive(Packet<?> packet) {
        if (!ServerContext.isAllowed()
                || !FireballFightConfig.isBlockhitSoundEnabled()
                || !CombatSampler.isRelevantPacket(packet)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        if (mc.isOnSameThread()) {
            SAMPLER.onPacketReceive(packet);
        } else {
            mc.executeTask(() -> {
                if (ServerContext.isAllowed() && FireballFightConfig.isBlockhitSoundEnabled()) {
                    SAMPLER.onPacketReceive(packet);
                }
            });
        }
    }

    public static void playConfiguredSound() {
        if (!ServerContext.isAllowed() || !FireballFightConfig.isBlockhitSoundEnabled()) {
            return;
        }
        playTestSoundUnchecked();
    }

    public static void playTestSoundUnchecked() {
        float volume = FireballFightConfig.getBlockhitVolume();
        if (volume <= 0.001F) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) {
            return;
        }
        SoundDefinition sound = FireballFightConfig.getBlockhitSound();
        mc.player.playSound(sound.soundId(), volume, FireballFightConfig.getBlockhitPitch());
    }
}
