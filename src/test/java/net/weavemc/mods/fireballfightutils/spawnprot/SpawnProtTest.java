package net.weavemc.mods.fireballfightutils.spawnprot;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SpawnProtTest {
    private final DeathChatHandler deathChatHandler = new DeathChatHandler();

    @Before
    public void setUp() {
        SpawnProtState.clearAll();
    }

    @Test
    public void startsCountdownOnOpponentKillAndTransitionsToSpawnProt() {
        long t0 = 1_000L;
        deathChatHandler.onChatMessage(
                "\u00A7cEnemyPlayer was killed by \u00A79MyPlayer!",
                "MyPlayer",
                "9",
                t0
        );

        List<SpawnProtState.TrackedPlayer> tracked = SpawnProtState.getActiveTrackedPlayers();
        assertEquals(1, tracked.size());
        assertEquals("EnemyPlayer", tracked.get(0).name);
        assertFalse(tracked.get(0).teammate);
        assertEquals(SpawnProtState.Phase.RESPAWNING, tracked.get(0).phase);

        SpawnProtState.tickAt(t0 + SpawnProtState.getRespawnMs());
        tracked = SpawnProtState.getActiveTrackedPlayers();
        assertEquals(1, tracked.size());
        assertEquals(SpawnProtState.Phase.SPAWN_PROT, tracked.get(0).phase);

        SpawnProtState.endProtectionAfterHit("EnemyPlayer", "MyPlayer", t0 + SpawnProtState.getRespawnMs() + 100L);
        assertTrue(SpawnProtState.getActiveTrackedPlayers().isEmpty());
    }

    @Test
    public void acceptsStandaloneServerDeathMessagesAndRejectsChatOrDisguise() {
        assertEquals("xFlxme", DeathChatHandler.serverDeathPlayer(
                "xFlxme was hit into the void by Skablonk!", "Skablonk"));
        assertEquals("Alex", DeathChatHandler.serverDeathPlayer(
                "\u00A7cAlex was knocked into the void by Steve!", "Steve"));
        assertEquals("Skablonk", DeathChatHandler.serverDeathPlayer(
                "Skablonk was killed by xFlxme! FINAL KILL", "xFlxme"));

        assertNull(DeathChatHandler.serverDeathPlayer("[xFlxme] Alex died!", null));
        assertNull(DeathChatHandler.serverDeathPlayer("Alex: Steve died!", null));
        assertNull(DeathChatHandler.serverDeathPlayer("Steve died!", "steve"));
        assertNull(DeathChatHandler.serverDeathInfo(
                "\u00A7cMaskedName fell into the void!", "xFlxme",
                Arrays.asList("MaskedName")));
    }

    @Test
    public void tracksSelfDeathAndCancelsOnFinalSpectatingSubtitle() {
        long t0 = 2_000L;
        TitlePacketHandler.handleTitleSubtitle("\u00A7eRespawning in 3 seconds...", t0);
        SpawnProtState.tickAt(t0 + SpawnProtState.getRespawnMs());
        assertTrue(SpawnProtState.hasSelfSpawnProt());

        TitlePacketHandler.handleTitleSubtitle("\u00A77Now spectatingEnemyPlayer", t0 + SpawnProtState.getRespawnMs() + 50L);
        assertFalse(SpawnProtState.hasSelfSpawnProt());
    }
}
