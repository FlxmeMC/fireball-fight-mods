package net.weavemc.mods.fireballfightutils.blockhitsound;

public final class BlockhitDetector {
    static final int MAX_BLOCK_RECENT_TICKS = 6;
    private static final int COOLDOWN_TICKS = 3;

    public static final class Sample {
        public final int tick;
        public final boolean alive;
        public final boolean tookDamage;
        public final float effectiveHealthDrop;
        public final boolean holdingSword;
        public final boolean blockingNow;
        public final int ticksSinceLastSwordBlock;
        public final boolean combatDamageConfirmed;
        public final boolean combatDamagePlausible;
        public final boolean nonCombatDamageLikely;
        public final boolean blockedDamageMathMatch;

        public Sample(
                int tick,
                boolean alive,
                boolean tookDamage,
                float effectiveHealthDrop,
                boolean holdingSword,
                boolean blockingNow,
                int ticksSinceLastSwordBlock,
                boolean combatDamageConfirmed,
                boolean combatDamagePlausible,
                boolean nonCombatDamageLikely,
                boolean blockedDamageMathMatch
        ) {
            this.tick = tick;
            this.alive = alive;
            this.tookDamage = tookDamage;
            this.effectiveHealthDrop = effectiveHealthDrop;
            this.holdingSword = holdingSword;
            this.blockingNow = blockingNow;
            this.ticksSinceLastSwordBlock = ticksSinceLastSwordBlock;
            this.combatDamageConfirmed = combatDamageConfirmed;
            this.combatDamagePlausible = combatDamagePlausible;
            this.nonCombatDamageLikely = nonCombatDamageLikely;
            this.blockedDamageMathMatch = blockedDamageMathMatch;
        }
    }

    private int lastTriggerTick = -1000;

    public void reset() {
        lastTriggerTick = -1000;
    }

    boolean isOnCooldown(int tick) {
        return tick - lastTriggerTick < COOLDOWN_TICKS;
    }

    static boolean hasSwordBlockContext(boolean holdingSword, boolean blockingNow, int ticksSinceLastSwordBlock) {
        return blockingNow
                || (holdingSword
                && ticksSinceLastSwordBlock >= 0
                && ticksSinceLastSwordBlock <= MAX_BLOCK_RECENT_TICKS);
    }

    public boolean shouldPlaySound(Sample sample) {
        if (sample == null || !sample.alive || !sample.tookDamage) {
            return false;
        }

        if (isOnCooldown(sample.tick)) {
            return false;
        }

        if (sample.nonCombatDamageLikely && !sample.combatDamageConfirmed) {
            return false;
        }

        if (!sample.combatDamageConfirmed && !sample.combatDamagePlausible) {
            return false;
        }

        if (!hasSwordBlockContext(sample.holdingSword, sample.blockingNow, sample.ticksSinceLastSwordBlock)) {
            return false;
        }

        boolean confirmedByState = sample.blockingNow
                && (sample.combatDamageConfirmed || sample.effectiveHealthDrop > 0.001F);

        boolean confirmedByRecentBlock = sample.ticksSinceLastSwordBlock <= MAX_BLOCK_RECENT_TICKS
                && (sample.blockedDamageMathMatch || sample.combatDamageConfirmed);

        if (!confirmedByState && !confirmedByRecentBlock) {
            return false;
        }

        lastTriggerTick = sample.tick;
        return true;
    }
}
