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
import net.minecraft.entity.projectile.FireballEntity;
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

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class CombatSampler {
    private static final double MELEE_SEARCH_RANGE_SQ = 8.5D * 8.5D;
    private static final double PROJECTILE_SEARCH_RANGE_SQ = 12.0D * 12.0D;
    private static final double EXPLOSION_SEARCH_RANGE_SQ = 14.0D * 14.0D;
    private static final int RECENT_SWING_WINDOW_TICKS = 8;
    private static final int RECENT_ATTACK_EVENT_TICKS = 6;
    private static final int PENDING_DAMAGE_WINDOW_TICKS = 3;

    private final BlockhitDetector detector;
    private final Runnable soundPlayer;
    private final Map<Integer, Integer> recentEnemySwings = new HashMap<Integer, Integer>();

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
        recentEnemySwings.clear();
        detector.reset();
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
                recordPendingHealthDrop(currentEffective - newEffective, player);
                tryImmediateTriggerFromPacket(player, currentEffective - newEffective);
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

            Float packetHealth = null;
            Float packetAbsorption = null;
            for (SyncedData.Entry obj : objects) {
                if (obj == null) {
                    continue;
                }
                int id = obj.getId();
                Object value = obj.getValue();
                if (id == 6 && value instanceof Float) {
                    packetHealth = (Float) value;
                } else if (id == 17 && value instanceof Float) {
                    packetAbsorption = (Float) value;
                }
            }

            if (packetHealth != null || packetAbsorption != null) {
                float newHealth = packetHealth != null ? packetHealth.floatValue() : player.getHealth();
                float newAbsorption = packetAbsorption != null ? packetAbsorption.floatValue() : player.getAbsorption();
                float newEffective = Math.max(0.0F, newHealth) + Math.max(0.0F, newAbsorption);
                float currentEffective = Math.max(lastEffectiveHealth, getEffectiveHealth(player));
                if (initializedHealth && newEffective + 0.001F < currentEffective) {
                    recordPendingHealthDrop(currentEffective - newEffective, player);
                    tryImmediateTriggerFromPacket(player, currentEffective - newEffective);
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
                        recentEnemySwings.put(Integer.valueOf(animationPacket.getId()), Integer.valueOf(tickCounter));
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
                    updateBlockingState(mc, player);
                    tryImmediateTriggerFromPacket(player, pendingPacketHealthDrop);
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
        scanWorldProjectiles(world, player);
        updateBlockingState(mc, player);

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
            evaluateDamageSample(world, player, healthDrop);
            pendingPacketHealthDrop = 0.0F;
            pendingPacketDamageTick = -1000;
        }

        lastEffectiveHealth = currentEffectiveHealth;
        lastHurtTime = hurtTime;
        lastHurtResistantTime = hurtResistantTime;
        lastPosY = player.y;
    }

    private void recordPendingHealthDrop(float drop, LocalClientPlayerEntity player) {
        if (drop <= 0.0F) {
            return;
        }
        pendingPacketHealthDrop = Math.max(pendingPacketHealthDrop, drop);
        pendingPacketDamageTick = tickCounter;
        updateBlockingState(Minecraft.getInstance(), player);
    }

    private void tryImmediateTriggerFromPacket(LocalClientPlayerEntity player, float observedDrop) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.world == null || player == null) {
            return;
        }

        updateBlockingState(mc, player);
        evaluateDamageSample(mc.world, player, Math.max(0.0F, observedDrop));
    }

    private void evaluateDamageSample(ClientWorld world, LocalClientPlayerEntity player, float healthDrop) {
        boolean holdingSword = isHoldingSword(player);
        boolean blockingNow = isCurrentlyBlockingWithSword(Minecraft.getInstance(), player);
        int ticksSinceBlock = lastSwordBlockTick < 0 ? Integer.MAX_VALUE : Math.max(0, tickCounter - lastSwordBlockTick);

        ThreatContext threats = analyzeThreats(world, player);
        int armorValue = player.getArmorProtection();
        int resistanceAmp = getResistanceAmplifier(player);
        int totalGenericEpf = getTotalArmorMaxEpf(player, DamageSource.GENERIC);

        boolean mathMatch = DamageMath.looksLikeBlockedHit(
                healthDrop,
                armorValue,
                resistanceAmp,
                DamageMath.epfMin(totalGenericEpf),
                DamageMath.epfMax(totalGenericEpf),
                threats.plausibleIncomingDamages
        );

        boolean nonCombatLikely = isNonCombatDamageLikely(player, threats);

        BlockhitDetector.Sample sample = new BlockhitDetector.Sample(
                tickCounter,
                player.isAlive() && player.getHealth() > 0.0F,
                true,
                healthDrop,
                holdingSword,
                blockingNow,
                ticksSinceBlock,
                threats.confirmedAttack,
                threats.plausibleAttack,
                nonCombatLikely,
                mathMatch
        );

        if (detector.shouldPlaySound(sample)) {
            soundPlayer.run();
        }
    }

    private void updateBlockingState(Minecraft mc, LocalClientPlayerEntity player) {
        if (isCurrentlyBlockingWithSword(mc, player)) {
            lastSwordBlockTick = tickCounter;
        }
    }

    private boolean isCurrentlyBlockingWithSword(Minecraft mc, LocalClientPlayerEntity player) {
        if (player == null || !isHoldingSword(player)) {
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

    private void pruneRecentSwings() {
        Iterator<Map.Entry<Integer, Integer>> iterator = recentEnemySwings.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, Integer> entry = iterator.next();
            if (tickCounter - entry.getValue().intValue() > RECENT_SWING_WINDOW_TICKS) {
                iterator.remove();
            }
        }
    }

    private void scanWorldProjectiles(ClientWorld world, LocalClientPlayerEntity player) {
        for (Entity entity : world.entities) {
            if (entity == null || entity == player) {
                continue;
            }

            if (entity instanceof ArrowEntity
                    || entity instanceof FireballEntity
                    || entity instanceof ProjectileEntity
                    || entity instanceof ThrownEntity) {
                if (player.squaredDistanceTo(entity) <= PROJECTILE_SEARCH_RANGE_SQ) {
                    lastProjectileThreatTick = tickCounter;
                    return;
                }
            }
        }
    }

    private ThreatContext analyzeThreats(ClientWorld world, LocalClientPlayerEntity player) {
        List<Float> candidateRawDamages = new ArrayList<Float>();
        boolean confirmedAttack = false;
        boolean plausibleAttack = false;

        if (tickCounter - lastProjectileThreatTick <= RECENT_ATTACK_EVENT_TICKS) {
            confirmedAttack = true;
            plausibleAttack = true;
            addDefaultProjectileDamages(candidateRawDamages);
        }

        if (tickCounter - lastExplosionThreatTick <= RECENT_ATTACK_EVENT_TICKS) {
            confirmedAttack = true;
            plausibleAttack = true;
            addDefaultExplosionDamages(candidateRawDamages);
        }

        for (Entity entity : world.entities) {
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
                Integer swingTick = recentEnemySwings.get(Integer.valueOf(living.getNetworkId()));
                if (living.armSwinging
                        || living.attackAnimationProgress > 0.0F
                        || (swingTick != null && tickCounter - swingTick.intValue() <= RECENT_SWING_WINDOW_TICKS)) {
                    confirmedAttack = true;
                }

                collectAttackerRawDamages(living, candidateRawDamages);
            } else if (distSq <= PROJECTILE_SEARCH_RANGE_SQ && living instanceof PlayerEntity) {
                ItemStack held = living.getDisplayItemInHand();
                if (held != null && held.getItem() instanceof BowItem) {
                    plausibleAttack = true;
                    addDefaultProjectileDamages(candidateRawDamages);
                }
            }
        }

        if (candidateRawDamages.isEmpty()) {
            addDefaultMeleeDamages(candidateRawDamages);
        }

        float[] damageArray = new float[candidateRawDamages.size()];
        for (int i = 0; i < candidateRawDamages.size(); i++) {
            damageArray[i] = candidateRawDamages.get(i).floatValue();
        }

        return new ThreatContext(confirmedAttack, plausibleAttack, damageArray);
    }

    private static void collectAttackerRawDamages(LivingEntity attacker, List<Float> out) {
        ItemStack held = attacker.getDisplayItemInHand();
        float baseDamage = estimateHeldItemBaseDamage(held);
        float sharpnessBonus = held != null
                ? EnchantmentHelper.getLevel(Enchantment.SHARPNESS.id, held) * 1.25F
                : 0.0F;

        float normalHit = baseDamage + sharpnessBonus;
        float critHit = (baseDamage * 1.5F) + sharpnessBonus;

        out.add(Float.valueOf(normalHit));
        out.add(Float.valueOf(critHit));

        float strength1Base = (baseDamage * 2.3F) + sharpnessBonus;
        float strength1Crit = (baseDamage * 2.3F * 1.5F) + sharpnessBonus;
        out.add(Float.valueOf(strength1Base));
        out.add(Float.valueOf(strength1Crit));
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

    private static void addDefaultMeleeDamages(List<Float> out) {
        float[] common = new float[]{
                1.0F, 4.0F, 5.0F, 5.25F, 6.0F, 6.25F, 7.0F, 7.25F,
                7.5F, 8.0F, 8.25F, 8.5F, 9.0F, 9.5F, 10.5F, 11.75F, 12.0F
        };
        for (float dmg : common) {
            out.add(Float.valueOf(dmg));
        }
    }

    private static void addDefaultProjectileDamages(List<Float> out) {
        float[] common = new float[]{
                2.0F, 4.0F, 5.0F, 6.0F, 7.0F, 8.0F, 9.0F, 10.0F, 11.0F, 12.0F, 14.0F, 16.0F
        };
        for (float dmg : common) {
            out.add(Float.valueOf(dmg));
        }
    }

    private static void addDefaultExplosionDamages(List<Float> out) {
        float[] common = new float[]{
                2.0F, 3.0F, 4.0F, 5.0F, 6.0F, 7.0F, 8.0F, 10.0F, 12.0F, 15.0F, 18.0F, 21.0F
        };
        for (float dmg : common) {
            out.add(Float.valueOf(dmg));
        }
    }

    private boolean isNonCombatDamageLikely(LocalClientPlayerEntity player, ThreatContext threats) {
        if (threats.confirmedAttack || threats.plausibleAttack) {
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

    private static final class ThreatContext {
        final boolean confirmedAttack;
        final boolean plausibleAttack;
        final float[] plausibleIncomingDamages;

        ThreatContext(boolean confirmedAttack, boolean plausibleAttack, float[] plausibleIncomingDamages) {
            this.confirmedAttack = confirmedAttack;
            this.plausibleAttack = plausibleAttack;
            this.plausibleIncomingDamages = plausibleIncomingDamages;
        }
    }
}
