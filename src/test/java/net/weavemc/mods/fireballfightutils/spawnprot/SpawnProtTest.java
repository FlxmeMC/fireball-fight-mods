package net.weavemc.mods.fireballfightutils.spawnprot;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SpawnProtTest {
    private static final Pattern LEGACY_COLOR_PATTERN = Pattern.compile("(?i)\\u00A7[0-9A-FK-OR]");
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

    @Test
    public void countdownFormatterMatchesStringFormatForAllMillisecondsAndEdgeCases() {
        for (int ms = 0; ms <= 20_000; ms++) {
            double seconds = ms / 1000.0;
            String expected = String.format(Locale.ROOT, "%.1f", Double.valueOf(seconds));
            assertEquals("double mismatch at ms=" + ms, expected, SpawnProtState.formatCountdown(seconds));
            assertEquals("tenths mismatch at ms=" + ms,
                    expected, SpawnProtState.formatCountdownTenths(SpawnProtState.tenthsRemaining(ms, 0L)));
        }

        double[] edges = new double[]{
                -0.0, -0.01, -3.25, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
                25.05, 99.95, 123_456.78, 1_500_000.9
        };
        for (double edge : edges) {
            String expected = String.format(Locale.ROOT, "%.1f", Double.valueOf(edge));
            assertEquals("edge mismatch for " + edge, expected, SpawnProtState.formatCountdown(edge));
        }
        assertEquals("0.0", SpawnProtState.formatCountdownTenths(SpawnProtState.tenthsRemaining(100L, 200L)));
    }

    @Test
    public void stripColorCodesAndDeathParsingMatchLegacyRegexes() {
        String[] texts = new String[]{
                "", "plain text", "\u00A7cRed \u00A7lBold\u00A7r", "\u00A79\u00A7kObf",
                "trailing \u00A7", "keep \u00A7zcode", "\u00A7AUpper\u00A7FWhite"
        };
        for (String text : texts) {
            assertEquals(LEGACY_COLOR_PATTERN.matcher(text).replaceAll(""), SpawnProtState.stripColorCodes(text));
        }
        assertEquals("", SpawnProtState.stripColorCodes(null));

        String[] names = new String[]{
                null, "", "ab", "abc", "Player_123", "A123456789012345", "A1234567890123456",
                "bad-name", "bad name", "non_asc\u00E9", "123"
        };
        for (String name : names) {
            boolean expected = name != null && name.matches("[A-Za-z0-9_]{3,16}");
            assertEquals("name mismatch for " + name, expected, DeathChatHandler.isPlayerName(name));
        }

        assertEquals("c", legacyColorBeforePlayer("\u00A7cEnemy died!", "Enemy"));
        assertEquals("c", DeathChatHandler.colorBeforePlayer("\u00A7cEnemy died!", "Enemy"));
        assertEquals("9", DeathChatHandler.colorBeforePlayer("\u00A7cEnemy was killed by \u00A7r\u00A79\u00A7lHero!", "Hero"));
        assertEquals("a", DeathChatHandler.colorBeforePlayer("\u00A7cFakeEnemy \u00A7aEnemy.", "Enemy"));
        assertEquals("a", DeathChatHandler.colorBeforePlayer("\u00A7aenemy,", "Enemy"));
        assertNull(DeathChatHandler.colorBeforePlayer("\u00A7cMyEnemy died!", "Enemy"));
        assertNull(DeathChatHandler.colorBeforePlayer("\u00A7r\u00A7lEnemy died!", "Enemy"));

        assertTrue(DeathChatHandler.mightBeDeathMessage("\u00A7cEnemyPlayer was killed by \u00A79MyPlayer!"));
        assertFalse(DeathChatHandler.mightBeDeathMessage("PlayerOne: EnemyPlayer died!"));
        assertFalse(DeathChatHandler.mightBeDeathMessage("(From PlayerOne) EnemyPlayer died!"));
        assertFalse(DeathChatHandler.mightBeDeathMessage("Random server announcement"));
    }

    @Test
    public void panelCacheRebuildsOnlyWhenTenthsOrStateChange() {
        long t0 = System.currentTimeMillis();
        SpawnProtState.PanelCache cache = new SpawnProtState.PanelCache();

        SpawnProtState.onPlayerDeath("Enemy", false, t0, false);
        assertTrue(SpawnProtState.shouldRender());
        assertTrue(SpawnProtState.refreshPanelCache(cache, t0));
        assertEquals(1, cache.panels.size());

        // Same tenth of a second: no rebuild.
        assertFalse(SpawnProtState.refreshPanelCache(cache, t0 + 10L));
        assertFalse(SpawnProtState.refreshPanelCache(cache, t0 + 49L));

        // Crossing the 50ms boundary changes the rounded tenth (e.g. 3.0 -> 2.9).
        assertTrue(SpawnProtState.refreshPanelCache(cache, t0 + 51L));

        // State mutation triggers rebuild even at the same timestamp.
        SpawnProtState.clearAll();
        assertFalse(SpawnProtState.shouldRender());
        assertTrue(SpawnProtState.refreshPanelCache(cache, t0 + 51L));
        assertTrue(cache.panels.isEmpty());
    }

    private static String legacyColorBeforePlayer(String formattedText, String playerName) {
        Pattern playerPattern = Pattern.compile(
                "(?i)(?:^|\\s)((?:\\u00A7[0-9A-FK-OR])*)" + Pattern.quote(playerName)
                        + "(?=\\s|$|[!.,])");
        Matcher playerMatcher = playerPattern.matcher(formattedText);
        if (!playerMatcher.find()) {
            return null;
        }
        return DeathChatHandler.lastColorCode(playerMatcher.group(1));
    }
}
