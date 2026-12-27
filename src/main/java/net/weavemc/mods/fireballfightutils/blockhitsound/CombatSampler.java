package net.weavemc.mods.fireballfightutils.blockhitsound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.data.SyncedData;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.attribute.AttributeModifier;
import net.minecraft.entity.living.effect.StatusEffect;
import net.minecraft.entity.living.effect.StatusEffectInstance;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ThrownEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.BowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.AddEntityS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityDataS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityEventS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerHealthS2CPacket;
import net.minecraft.scoreboard.team.AbstractTeam;
import net.minecraft.scoreboard.team.Team;
import org.lwjgl.input.Mouse;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class CombatSampler {
    private static final double MELEE_SEARCH_RANGE_SQ = 8.5D * 8.5D;
    private static final double PROJECTILE_SEARCH_RANGE_SQ = 12.0D * 12.0D;
    private static final double EXPLOSION_SEARCH_RANGE_SQ = 14.0D * 14.0D;
    private static final int RECENT_SWING_WINDOW_TICKS = 8;
    private static final int RECENT_ATTACK_EVENT_TICKS = 6;
    private static final int PENDING_DAMAGE_WINDOW_TICKS = 3;

    private static final float[] DEFAULT_MELEE_DAMAGES = new float[]{
            1.0F, 4.0F, 5.0F, 5.25F, 6.0F, 6.25F, 7.0F, 7.25F,
            7.5F, 8.0F, 8.25F, 8.5F, 9.0F, 9.5F, 10.5F, 11.75F, 12.0F
    };
    private static final float[] DEFAULT_PROJECTILE_DAMAGES = new float[]{
            2.0F, 4.0F, 5.0F, 6.0F, 7.0F, 8.0F, 9.0F, 10.0F, 11.0F, 12.0F, 14.0F, 16.0F
    };
    private static final float[] DEFAULT_EXPLOSION_DAMAGES = new float[]{
            2.0F, 3.0F, 4.0F, 5.0F, 6.0F, 7.0F, 8.0F, 10.0F, 12.0F, 15.0F, 18.0F, 21.0F
    };

    private final BlockhitDetector detector;
    private final Runnable soundPlayer;
    private int[] swingEntityIds = new int[16];
    private int[] swingTicks = new int[16];
    private int swingCount;
    private float[] candidateDamageBuffer = new float[64];
    private int candidateDamageCount;
    private boolean threatConfirmedAttack;
    private boolean threatPlausibleAttack;

    private ClientWorld trackedWorld;
    private int tickCounter;
    private boolean initializedHealth;
    private float lastEffectiveHealth;
    private int lastHurtTime;
    private int lastHurtResistantTime;
    private int lastSwordBlockTick = -1000;
    private int lastProjectileThreatTick = -1000;
    private int lastExplosionThreatTick = -1000;
    private int lastEntityDamageStatusTick = -1000;
    private float pendingPacketHealthDrop;
    private int pendingPacketDamageTick = -1000;
    private double lastPosY;

    public CombatSampler(BlockhitDetector detector, Runnable soundPlayer) {
        this.detector = detector;
        this.soundPlayer = soundPlayer;
    }

    public void reset() {
        trackedWorld = null;
        tickCounter = 0;
        initializedHealth = false;
        lastEffectiveHealth = 0.0F;
        lastHurtTime = 0;
        lastHurtResistantTime = 0;
        lastSwordBlockTick = -1000;
        lastProjectileThreatTick = -1000;
        lastExplosionThreatTick = -1000;
        lastEntityDamageStatusTick = -1000;
        pendingPacketHealthDrop = 0.0F;
        pendingPacketDamageTick = -1000;
        lastPosY = 0.0D;
        swingCount = 0;
        candidateDamageCount = 0;
        threatConfirmedAttack = false;
        threatPlausibleAttack = false;
        detector.reset();
    }

    public static boolean isRelevantPacket(Packet<?> packet) {
        if (packet == null) {
            return false;
        }
        if (packet instanceof PlayerHealthS2CPacket
                || packet instanceof EntityDataS2CPacket
                || packet instanceof ExplosionS2CPacket) {
            return true;
        }
        if (packet instanceof EntityAnimationS2CPacket) {
            return ((EntityAnimationS2CPacket) packet).getAction() == 0;
        }
        if (packet instanceof AddEntityS2CPacket) {
            int type = ((AddEntityS2CPacket) packet).getType();
            return type == 60 || type == 61 || type == 62 || type == 63 || type == 64 || type == 66;
        }
        if (packet instanceof EntityEventS2CPacket) {
            return ((EntityEventS2CPacket) packet).getEvent() == 2;
        }
        return false;
    }

    public void onPacketReceive(Packet<?> packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.world == null || packet == null) {
            return;
        }

        LocalClientPlayerEntity player = mc.player;

        if (packet instanceof PlayerHealthS2CPacket) {
            PlayerHealthS2CPacket healthPacket = (PlayerHealthS2CPacket) packet;
            float newEffective = Math.max(0.0F, healthPacket.getHealth()) + Math.max(0.0F, player.getAbsorption());
            float currentEffective = Math.max(lastEffectiveHealth, getEffectiveHealth(player));
            if (initializedHealth && newEffective + 0.001F < currentEffective) {
                float drop = currentEffective - newEffective;
                boolean holdingSword = isHoldingSword(player);
                boolean blockingNow = holdingSword && isCurrentlyBlockingWithSword(mc, player);
                if (blockingNow) {
                    lastSwordBlockTick = tickCounter;
                }
                recordPendingHealthDrop(drop);
                evaluateDamageSample(mc.world, player, drop, holdingSword, blockingNow);
            }
            return;
        }

        if (packet instanceof EntityDataS2CPacket) {
            EntityDataS2CPacket metadataPacket = (EntityDataS2CPacket) packet;
            if (metadataPacket.getId() != player.getNetworkId()) {
                return;
            }

            List<SyncedData.Entry> objects = metadataPacket.getDataEntries();
            if (objects == null) {
                return;
            }

            boolean hasHealth = false;
            float packetHealth = 0.0F;
            boolean hasAbsorption = false;
            float packetAbsorption = 0.0F;
            for (int i = 0, size = objects.size(); i < size; i++) {
                SyncedData.Entry obj = objects.get(i);
                if (obj == null) {
                    continue;
                }
                int id = obj.getId();
                Object value = obj.getValue();
                if (id == 6 && value instanceof Float) {
                    hasHealth = true;
                    packetHealth = ((Float) value).floatValue();
                } else if (id == 17 && value instanceof Float) {
                    hasAbsorption = true;
                    packetAbsorption = ((Float) value).floatValue();
                }
            }

            if (hasHealth || hasAbsorption) {
                float newHealth = hasHealth ? packetHealth : player.getHealth();
                float newAbsorption = hasAbsorption ? packetAbsorption : player.getAbsorption();
                float newEffective = Math.max(0.0F, newHealth) + Math.max(0.0F, newAbsorption);
                float currentEffective = Math.max(lastEffectiveHealth, getEffectiveHealth(player));
                if (initializedHealth && newEffective + 0.001F < currentEffective) {
                    float drop = currentEffective - newEffective;
                    boolean holdingSword = isHoldingSword(player);
                    boolean blockingNow = holdingSword && isCurrentlyBlockingWithSword(mc, player);
                    if (blockingNow) {
                        lastSwordBlockTick = tickCounter;
                    }
                    recordPendingHealthDrop(drop);
                    evaluateDamageSample(mc.world, player, drop, holdingSword, blockingNow);
                }
            }
            return;
        }

        if (packet instanceof EntityAnimationS2CPacket) {
            EntityAnimationS2CPacket animationPacket = (EntityAnimationS2CPacket) packet;
            if (animationPacket.getAction() == 0 && animationPacket.getId() != player.getNetworkId()) {
                Entity swinging = mc.world.getEntity(animationPacket.getId());
                if (swinging instanceof LivingEntity && !isTeammate(player, (LivingEntity) swinging)) {
                    if (player.squaredDistanceTo(swinging) <= MELEE_SEARCH_RANGE_SQ) {
                        recordSwing(animationPacket.getId(), tickCounter);
                    }
                }
            }
            return;
        }

        if (packet instanceof AddEntityS2CPacket) {
            AddEntityS2CPacket spawnPacket = (AddEntityS2CPacket) packet;
            int type = spawnPacket.getType();
            if (type == 60 || type == 61 || type == 62 || type == 63 || type == 64 || type == 66) {
                double sx = spawnPacket.getX() / 32.0D;
                double sy = spawnPacket.getY() / 32.0D;
                double sz = spawnPacket.getZ() / 32.0D;
                if (player.squaredDistanceTo(sx, sy, sz) <= PROJECTILE_SEARCH_RANGE_SQ) {
                    lastProjectileThreatTick = tickCounter;
                }
            }
            return;
        }

        if (packet instanceof EntityEventS2CPacket) {
            EntityEventS2CPacket statusPacket = (EntityEventS2CPacket) packet;
            if (statusPacket.getEvent() == 2) {
                Entity target = statusPacket.getEntity(mc.world);
                if (target != null && target.getNetworkId() == player.getNetworkId()) {
                    lastEntityDamageStatusTick = tickCounter;
                    boolean holdingSword = isHoldingSword(player);
                    boolean blockingNow = holdingSword && isCurrentlyBlockingWithSword(mc, player);
                    if (blockingNow) {
                        lastSwordBlockTick = tickCounter;
                    }
                    evaluateDamageSample(mc.world, player, Math.max(0.0F, pendingPacketHealthDrop), holdingSword, blockingNow);
                }
            }
            return;
        }

        if (packet instanceof ExplosionS2CPacket) {
            ExplosionS2CPacket explosionPacket = (ExplosionS2CPacket) packet;
            double distSq = player.squaredDistanceTo(
                    explosionPacket.getX(),
                    explosionPacket.getY(),
                    explosionPacket.getZ()
            );
            boolean hasKnockback = Math.abs(explosionPacket.getPlayerVelocityX()) > 0.001F
                    || Math.abs(explosionPacket.getPlayerVelocityY()) > 0.001F
                    || Math.abs(explosionPacket.getPlayerVelocityZ()) > 0.001F;
            if (hasKnockback || distSq <= EXPLOSION_SEARCH_RANGE_SQ) {
                lastExplosionThreatTick = tickCounter;
            }
        }
    }

    public void onTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.world == null) {
            reset();
            return;
        }

        LocalClientPlayerEntity player = mc.player;
        ClientWorld world = mc.world;

        if (trackedWorld != world) {
            reset();
            trackedWorld = world;
        }

        tickCounter++;
        pruneRecentSwings();
        boolean holdingSword = isHoldingSword(player);
        boolean blockingNow = holdingSword && isCurrentlyBlockingWithSword(mc, player);
        if (blockingNow) {
            lastSwordBlockTick = tickCounter;
        }
        int ticksSinceBlock = lastSwordBlockTick < 0 ? Integer.MAX_VALUE : Math.max(0, tickCounter - lastSwordBlockTick);
        if (BlockhitDetector.hasSwordBlockContext(holdingSword, blockingNow, ticksSinceBlock)) {
            scanWorldProjectiles(world, player);
        }

        float currentEffectiveHealth = getEffectiveHealth(player);
        int hurtTime = player.damagedTimer;
        int hurtResistantTime = player.invulnerableTicks;

        if (!initializedHealth) {
            initializedHealth = true;
            lastEffectiveHealth = currentEffectiveHealth;
            lastHurtTime = hurtTime;
            lastHurtResistantTime = hurtResistantTime;
            lastPosY = player.y;
            return;
        }

        float healthDrop = Math.max(0.0F, lastEffectiveHealth - currentEffectiveHealth);
        if (tickCounter - pendingPacketDamageTick <= PENDING_DAMAGE_WINDOW_TICKS) {
            healthDrop = Math.max(healthDrop, pendingPacketHealthDrop);
        }

        boolean hurtFrameStarted = (hurtTime > lastHurtTime && hurtTime >= 8)
                || (hurtResistantTime > lastHurtResistantTime && hurtResistantTime >= 15)
                || (tickCounter == lastEntityDamageStatusTick);

        boolean tookDamage = hurtFrameStarted || healthDrop > 0.001F;

        if (tookDamage) {
            evaluateDamageSample(world, player, healthDrop, holdingSword, blockingNow);
            pendingPacketHealthDrop = 0.0F;
            pendingPacketDamageTick = -1000;
        }

        lastEffectiveHealth = currentEffectiveHealth;
        lastHurtTime = hurtTime;
        lastHurtResistantTime = hurtResistantTime;
        lastPosY = player.y;
    }

    private void recordPendingHealthDrop(float drop) {
        if (drop <= 0.0F) {
            return;
        }
        pendingPacketHealthDrop = Math.max(pendingPacketHealthDrop, drop);
        pendingPacketDamageTick = tickCounter;
    }

    private void evaluateDamageSample(
            ClientWorld world,
            LocalClientPlayerEntity player,
            float healthDrop,
            boolean holdingSword,
            boolean blockingNow
    ) {
        boolean alive = player.isAlive() && player.getHealth() > 0.0F;
        int ticksSinceBlock = lastSwordBlockTick < 0 ? Integer.MAX_VALUE : Math.max(0, tickCounter - lastSwordBlockTick);
        if (!alive
                || detector.isOnCooldown(tickCounter)
                || !BlockhitDetector.hasSwordBlockContext(holdingSword, blockingNow, ticksSinceBlock)) {
            return;
        }

        analyzeThreats(world, player);
        int armorValue = player.getArmorProtection();
        int resistanceAmp = getResistanceAmplifier(player);
        int totalGenericEpf = getTotalArmorMaxEpf(player, DamageSource.GENERIC);

        boolean mathMatch = DamageMath.looksLikeBlockedHit(
                healthDrop,
                armorValue,
                resistanceAmp,
                DamageMath.epfMin(totalGenericEpf),
                DamageMath.epfMax(totalGenericEpf),
                candidateDamageBuffer,
                candidateDamageCount
        );

        boolean nonCombatLikely = isNonCombatDamageLikely(player, threatConfirmedAttack, threatPlausibleAttack);

        BlockhitDetector.Sample sample = new BlockhitDetector.Sample(
                tickCounter,
                true,
                true,
                healthDrop,
                holdingSword,
                blockingNow,
                ticksSinceBlock,
                threatConfirmedAttack,
                threatPlausibleAttack,
                nonCombatLikely,
                mathMatch
        );

        if (detector.shouldPlaySound(sample)) {
            soundPlayer.run();
        }
    }

    private boolean isCurrentlyBlockingWithSword(Minecraft mc, LocalClientPlayerEntity player) {
        if (player == null) {
            return false;
        }

        if (player.isSwordBlocking() || player.hasItemInUse()) {
            return true;
        }

        if (mc != null && mc.screen == null && mc.options != null && mc.options.useKey != null) {
            if (mc.options.useKey.isPressed()) {
                return true;
            }
        }

        try {
            if (mc != null && mc.screen == null && Mouse.isCreated() && Mouse.isButtonDown(1)) {
                return true;
            }
        } catch (Throwable ignored) {
        }

        return false;
    }

    private static boolean isHoldingSword(PlayerEntity player) {
        ItemStack held = player != null ? player.getItemInHand() : null;
        return held != null && held.getItem() instanceof SwordItem;
    }

    private static float getEffectiveHealth(PlayerEntity player) {
        return Math.max(0.0F, player.getHealth()) + Math.max(0.0F, player.getAbsorption());
    }

    private void recordSwing(int entityId, int tick) {
        for (int i = 0; i < swingCount; i++) {
            if (swingEntityIds[i] == entityId) {
                swingTicks[i] = tick;
                return;
            }
        }
        if (swingCount == swingEntityIds.length) {
            int newCapacity = swingEntityIds.length * 2;
            swingEntityIds = Arrays.copyOf(swingEntityIds, newCapacity);
            swingTicks = Arrays.copyOf(swingTicks, newCapacity);
        }
        swingEntityIds[swingCount] = entityId;
        swingTicks[swingCount] = tick;
        swingCount++;
    }

    private boolean hasRecentSwing(int entityId) {
        for (int i = 0; i < swingCount; i++) {
            if (swingEntityIds[i] == entityId) {
                return tickCounter - swingTicks[i] <= RECENT_SWING_WINDOW_TICKS;
            }
        }
        return false;
    }

    private void pruneRecentSwings() {
        int i = 0;
        while (i < swingCount) {
            if (tickCounter - swingTicks[i] > RECENT_SWING_WINDOW_TICKS) {
                swingCount--;
                swingEntityIds[i] = swingEntityIds[swingCount];
                swingTicks[i] = swingTicks[swingCount];
            } else {
                i++;
            }
        }
    }

    private void scanWorldProjectiles(ClientWorld world, LocalClientPlayerEntity player) {
        if (lastProjectileThreatTick == tickCounter) {
            return;
        }
        List<Entity> entities = world.entities;
        for (int i = 0, size = entities.size(); i < size; i++) {
            Entity entity = entities.get(i);
            if (entity == null || entity == player) {
                continue;
            }

            // FireballEntity extends ProjectileEntity.
            if (entity instanceof ProjectileEntity
                    || entity instanceof ArrowEntity
                    || entity instanceof ThrownEntity) {
                if (player.squaredDistanceTo(entity) <= PROJECTILE_SEARCH_RANGE_SQ) {
                    lastProjectileThreatTick = tickCounter;
                    return;
                }
            }
        }
    }

    private void analyzeThreats(ClientWorld world, LocalClientPlayerEntity player) {
        candidateDamageCount = 0;
        boolean confirmedAttack = false;
        boolean plausibleAttack = false;

        if (tickCounter - lastProjectileThreatTick <= RECENT_ATTACK_EVENT_TICKS) {
            confirmedAttack = true;
            plausibleAttack = true;
            addCandidateDamages(DEFAULT_PROJECTILE_DAMAGES);
        }

        if (tickCounter - lastExplosionThreatTick <= RECENT_ATTACK_EVENT_TICKS) {
            confirmedAttack = true;
            plausibleAttack = true;
            addCandidateDamages(DEFAULT_EXPLOSION_DAMAGES);
        }

        List<Entity> entities = world.entities;
        for (int i = 0, size = entities.size(); i < size; i++) {
            Entity entity = entities.get(i);
            if (!(entity instanceof LivingEntity) || entity == player) {
                continue;
            }

            LivingEntity living = (LivingEntity) entity;
            if (!living.isAlive() || isTeammate(player, living)) {
                continue;
            }

            double distSq = player.squaredDistanceTo(living);
            if (distSq <= MELEE_SEARCH_RANGE_SQ) {
                plausibleAttack = true;
                if (living.armSwinging
                        || living.attackAnimationProgress > 0.0F
                        || hasRecentSwing(living.getNetworkId())) {
                    confirmedAttack = true;
                }

                collectAttackerRawDamages(living);
            } else if (distSq <= PROJECTILE_SEARCH_RANGE_SQ && living instanceof PlayerEntity) {
                ItemStack held = living.getDisplayItemInHand();
                if (held != null && held.getItem() instanceof BowItem) {
                    plausibleAttack = true;
                    addCandidateDamages(DEFAULT_PROJECTILE_DAMAGES);
                }
            }
        }

        if (candidateDamageCount == 0) {
            addCandidateDamages(DEFAULT_MELEE_DAMAGES);
        }

        threatConfirmedAttack = confirmedAttack;
        threatPlausibleAttack = plausibleAttack;
    }

    private void collectAttackerRawDamages(LivingEntity attacker) {
        ItemStack held = attacker.getDisplayItemInHand();
        float baseDamage = estimateHeldItemBaseDamage(held);
        float sharpnessBonus = held != null
                ? EnchantmentHelper.getLevel(Enchantment.SHARPNESS.id, held) * 1.25F
                : 0.0F;

        float normalHit = baseDamage + sharpnessBonus;
        float critHit = (baseDamage * 1.5F) + sharpnessBonus;

        float strength1Base = (baseDamage * 2.3F) + sharpnessBonus;
        float strength1Crit = (baseDamage * 2.3F * 1.5F) + sharpnessBonus;

        ensureCandidateCapacity(4);
        candidateDamageBuffer[candidateDamageCount++] = normalHit;
        candidateDamageBuffer[candidateDamageCount++] = critHit;
        candidateDamageBuffer[candidateDamageCount++] = strength1Base;
        candidateDamageBuffer[candidateDamageCount++] = strength1Crit;
    }

    private void addCandidateDamages(float[] damages) {
        ensureCandidateCapacity(damages.length);
        System.arraycopy(damages, 0, candidateDamageBuffer, candidateDamageCount, damages.length);
        candidateDamageCount += damages.length;
    }

    private void ensureCandidateCapacity(int extra) {
        int needed = candidateDamageCount + extra;
        if (needed > candidateDamageBuffer.length) {
            int newCapacity = Math.max(candidateDamageBuffer.length * 2, needed);
            candidateDamageBuffer = Arrays.copyOf(candidateDamageBuffer, newCapacity);
        }
    }

    private static float estimateHeldItemBaseDamage(ItemStack stack) {
        if (stack == null) {
            return 1.0F;
        }

        double attributeBonus = 0.0D;
        try {
            Collection<AttributeModifier> modifiers = stack.getAttributeModifiers().get("generic.attackDamage");
            if (modifiers != null) {
                for (AttributeModifier modifier : modifiers) {
                    if (modifier != null && modifier.getOperation() == 0) {
                        attributeBonus += modifier.get();
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        if (attributeBonus > 0.0D) {
            return (float) (1.0D + attributeBonus);
        }

        Item item = stack.getItem();
        if (item instanceof SwordItem) {
            return 5.0F + ((SwordItem) item).getAttackDamage();
        }

        return 1.0F;
    }

    private boolean isNonCombatDamageLikely(
            LocalClientPlayerEntity player,
            boolean confirmedAttack,
            boolean plausibleAttack
    ) {
        if (confirmedAttack || plausibleAttack) {
            return false;
        }

        if (player.y < -10.0D) {
            return true;
        }

        boolean fellHardOntoGround = player.onGround
                && (player.fallDistance > 3.25F || (lastPosY - player.y) > 0.65D);
        if (fellHardOntoGround) {
            return true;
        }

        if (player.isInLava() || player.isOnFire()) {
            return true;
        }

        if (player.hasStatusEffect(StatusEffect.POISON) || player.hasStatusEffect(StatusEffect.WITHER)) {
            return true;
        }

        return false;
    }

    private static int getResistanceAmplifier(PlayerEntity player) {
        if (player == null || !player.hasStatusEffect(StatusEffect.RESISTANCE)) {
            return -1;
        }

        StatusEffectInstance effect = player.getEffectInstance(StatusEffect.RESISTANCE);
        return effect != null ? effect.getAmplifier() : -1;
    }

    private static int getTotalArmorMaxEpf(PlayerEntity player, DamageSource source) {
        if (player == null || player.inventory == null || player.inventory.armor == null) {
            return 0;
        }

        int total = 0;
        for (ItemStack armorStack : player.inventory.armor) {
            if (armorStack == null || !(armorStack.getItem() instanceof ArmorItem)) {
                continue;
            }

            Map<Integer, Integer> enchants = EnchantmentHelper.getEnchantments(armorStack);
            if (enchants == null || enchants.isEmpty()) {
                continue;
            }

            for (Map.Entry<Integer, Integer> entry : enchants.entrySet()) {
                Enchantment enchantment = Enchantment.byId(entry.getKey().intValue());
                if (enchantment != null) {
                    int modifier = enchantment.getExtraProtection(entry.getValue().intValue(), source);
                    if (modifier > 0) {
                        total += modifier;
                    }
                }
            }
        }

        return Math.min(25, total);
    }

    private static boolean isTeammate(PlayerEntity self, LivingEntity other) {
        if (self == null || other == null) {
            return false;
        }

        if (self.isInSameTeam(other)) {
            return true;
        }

        AbstractTeam selfTeam = self.getScoreboardTeam();
        AbstractTeam otherTeam = other.getScoreboardTeam();
        if (selfTeam instanceof Team && otherTeam instanceof Team) {
            String selfPrefix = ((Team) selfTeam).getPrefix();
            String otherPrefix = ((Team) otherTeam).getPrefix();
            if (selfPrefix != null && !selfPrefix.isEmpty() && selfPrefix.equals(otherPrefix)) {
                return true;
            }
        }

        return false;
    }
}
