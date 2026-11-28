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
}
