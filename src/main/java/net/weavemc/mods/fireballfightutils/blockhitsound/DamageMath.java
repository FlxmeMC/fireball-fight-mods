package net.weavemc.mods.fireballfightutils.blockhitsound;

public final class DamageMath {
    private static final float MAX_HEALTH_ERROR = 0.05F;
    private static final float MIN_INCOMING_DAMAGE = 0.25F;

    private DamageMath() {
    }

    public static float applySwordBlock(float incomingDamage) {
        if (incomingDamage <= 0.0F) {
            return 0.0F;
        }
        return (1.0F + incomingDamage) * 0.5F;
    }

    public static float applyArmor(float damage, int armorValue) {
        if (damage <= 0.0F) {
            return 0.0F;
        }

        int clampedArmor = clamp(armorValue, 0, 20);
        int factor = Math.max(0, 25 - clampedArmor);
        return (damage * factor) / 25.0F;
    }

    public static float applyResistance(float damage, int resistanceAmplifier) {
        if (damage <= 0.0F || resistanceAmplifier < 0) {
            return Math.max(0.0F, damage);
        }

        int factor = Math.max(0, 25 - ((resistanceAmplifier + 1) * 5));
        return (damage * factor) / 25.0F;
    }

    public static float applyEpf(float damage, int epf) {
        if (damage <= 0.0F) {
            return 0.0F;
        }

        int clampedEpf = clamp(epf, 0, 20);
        int factor = Math.max(0, 25 - clampedEpf);
        return (damage * factor) / 25.0F;
    }

    public static float estimateFinalDamage(
            float rawDamage,
            boolean blocking,
            int armorValue,
            int resistanceAmplifier,
            int epf
    ) {
        if (rawDamage <= 0.0F) {
            return 0.0F;
        }

        float damage = blocking ? applySwordBlock(rawDamage) : rawDamage;
        damage = applyArmor(damage, armorValue);
        damage = applyResistance(damage, resistanceAmplifier);
        damage = applyEpf(damage, epf);
        return Math.max(0.0F, damage);
    }

    public static float invertMitigation(
            float finalDamage,
            int armorValue,
            int resistanceAmplifier,
            int epf
    ) {
        if (finalDamage <= 0.0F) {
            return 0.0F;
        }

        int clampedArmor = clamp(armorValue, 0, 20);
        int armorFactor = Math.max(1, 25 - clampedArmor);

        int resistanceFactor = 25;
        if (resistanceAmplifier >= 0) {
            resistanceFactor = Math.max(1, 25 - ((resistanceAmplifier + 1) * 5));
        }

        int clampedEpf = clamp(epf, 0, 20);
        int epfFactor = Math.max(1, 25 - clampedEpf);

        float scale = (armorFactor / 25.0F) * (resistanceFactor / 25.0F) * (epfFactor / 25.0F);
        if (scale <= 0.0001F) {
            return Float.POSITIVE_INFINITY;
        }

        return finalDamage / scale;
    }

    public static boolean looksLikeBlockedHit(
            float observedHealthDrop,
            int armorValue,
            int resistanceAmplifier,
            int minEpf,
            int maxEpf,
            float[] plausibleIncomingRawDamages
    ) {
        return looksLikeBlockedHit(
                observedHealthDrop,
                armorValue,
                resistanceAmplifier,
                minEpf,
                maxEpf,
                plausibleIncomingRawDamages,
                plausibleIncomingRawDamages == null ? 0 : plausibleIncomingRawDamages.length
        );
    }

    public static boolean looksLikeBlockedHit(
            float observedHealthDrop,
            int armorValue,
            int resistanceAmplifier,
            int minEpf,
            int maxEpf,
            float[] plausibleIncomingRawDamages,
            int count
    ) {
        if (observedHealthDrop <= 0.05F
                || plausibleIncomingRawDamages == null
                || count <= 0) {
            return false;
        }

        int limit = Math.min(count, plausibleIncomingRawDamages.length);
        int lowEpf = clamp(Math.min(minEpf, maxEpf), 0, 20);
        int highEpf = clamp(Math.max(minEpf, maxEpf), 0, 20);

        float bestBlockedError = Float.POSITIVE_INFINITY;
        float bestUnblockedError = Float.POSITIVE_INFINITY;

        for (int i = 0; i < limit; i++) {
            float incomingRaw = plausibleIncomingRawDamages[i];
            if (incomingRaw < MIN_INCOMING_DAMAGE) {
                continue;
            }

            for (int epf = lowEpf; epf <= highEpf; epf++) {
                float blockedFinal = estimateFinalDamage(incomingRaw, true, armorValue, resistanceAmplifier, epf);
                float unblockedFinal = estimateFinalDamage(incomingRaw, false, armorValue, resistanceAmplifier, epf);

                float blockedError = Math.abs(blockedFinal - observedHealthDrop);
                float unblockedError = Math.abs(unblockedFinal - observedHealthDrop);

                if (blockedError < bestBlockedError) {
                    bestBlockedError = blockedError;
                }
                if (unblockedError < bestUnblockedError) {
                    bestUnblockedError = unblockedError;
                }
            }
        }

        if (bestBlockedError > MAX_HEALTH_ERROR) {
            return false;
        }

        return bestBlockedError + 0.025F < bestUnblockedError;
    }

    public static int epfMin(int totalMaxEpf) {
        if (totalMaxEpf <= 0) {
            return 0;
        }
        int capped = Math.min(25, totalMaxEpf);
        int min = (int) Math.ceil(capped * 0.5F);
        return clamp(min, 0, 20);
    }

    public static int epfMax(int totalMaxEpf) {
        if (totalMaxEpf <= 0) {
            return 0;
        }
        int capped = Math.min(25, totalMaxEpf);
        return clamp(capped, 0, 20);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
