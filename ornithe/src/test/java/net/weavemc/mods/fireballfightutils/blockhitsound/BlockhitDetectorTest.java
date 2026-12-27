package net.weavemc.mods.fireballfightutils.blockhitsound;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class BlockhitDetectorTest {
    @Test
    public void triggersOnConfirmedSwordBlockAndEnforcesCooldown() {
        BlockhitDetector detector = new BlockhitDetector();

        BlockhitDetector.Sample hit1 = new BlockhitDetector.Sample(
                10, true, true, 1.5F, true, true, 0, true, true, false, true
        );
        assertTrue(detector.shouldPlaySound(hit1));

        // Cooldown within 3 ticks
        BlockhitDetector.Sample hitCooldown = new BlockhitDetector.Sample(
                11, true, true, 1.5F, true, true, 0, true, true, false, true
        );
        assertFalse(detector.shouldPlaySound(hitCooldown));

        // After cooldown
        BlockhitDetector.Sample hit2 = new BlockhitDetector.Sample(
                14, true, true, 1.5F, true, true, 0, true, true, false, true
        );
        assertTrue(detector.shouldPlaySound(hit2));
    }

    @Test
    public void rejectsFallOrEnvironmentalDamageWithoutCombatConfirmation() {
        BlockhitDetector detector = new BlockhitDetector();
        BlockhitDetector.Sample fallSample = new BlockhitDetector.Sample(
                20, true, true, 2.0F, true, true, 0, false, false, true, false
        );
        assertFalse(detector.shouldPlaySound(fallSample));
    }

    @Test
    public void resolvesSoundPresetsAndCatalog() {
        assertNotNull(BlockhitSounds.DEFAULT_SOUND);
        assertEquals("note.pling", BlockhitSounds.DEFAULT_SOUND.soundId());
        assertNotNull(BlockhitSounds.resolveUserToken("pling"));
        assertEquals("note.pling", BlockhitSounds.resolveUserToken("pling").soundId());
        assertNotNull(BlockhitSounds.resolveUserToken("random.orb"));
    }

    @Test
    public void bufferedDamageMathMatchesArrayOverloadAndIgnoresTrailingEntries() {
        float[] exact = new float[]{5.0F, 6.0F, 7.0F};
        float[] padded = new float[]{5.0F, 6.0F, 7.0F, 9.0F, 12.0F};
        float blockedDiamondHit = DamageMath.estimateFinalDamage(6.0F, true, 12, -1, 0);

        assertEquals(
                DamageMath.looksLikeBlockedHit(blockedDiamondHit, 12, -1, 0, 0, exact),
                DamageMath.looksLikeBlockedHit(blockedDiamondHit, 12, -1, 0, 0, padded, 3)
        );
        // A hit matching only trailing garbage beyond count must not match.
        float trailingHit = DamageMath.estimateFinalDamage(12.0F, true, 0, -1, 0);
        assertFalse(DamageMath.looksLikeBlockedHit(trailingHit, 0, -1, 0, 0, padded, 3));
        assertTrue(DamageMath.looksLikeBlockedHit(trailingHit, 0, -1, 0, 0, padded, 5));
    }

    @Test
    public void swordBlockContextAndCooldownMatchDetector() {
        assertFalse(BlockhitDetector.hasSwordBlockContext(false, false, 0));
        assertFalse(BlockhitDetector.hasSwordBlockContext(true, false, 7));
        assertTrue(BlockhitDetector.hasSwordBlockContext(true, false, 6));
        assertTrue(BlockhitDetector.hasSwordBlockContext(false, true, Integer.MAX_VALUE));

        BlockhitDetector detector = new BlockhitDetector();
        assertFalse(detector.isOnCooldown(10));
        assertTrue(detector.shouldPlaySound(new BlockhitDetector.Sample(
                10, true, true, 1.5F, true, true, 0, true, true, false, true
        )));
        assertTrue(detector.isOnCooldown(12));
        assertFalse(detector.isOnCooldown(13));
    }
}
