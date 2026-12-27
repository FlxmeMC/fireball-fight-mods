package net.weavemc.mods.fireballfightutils.spawnprot;

import net.weavemc.mods.fireballfightutils.FireballFightConfig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class SpawnProtState {
    public static final long SELF_DEATH_MATCH_MS = 1500L;

    public enum Phase {
        RESPAWNING,
        SPAWN_PROT
    }

    public static final class TrackedPlayer {
        public final String name;
        public final boolean teammate;
        public Phase phase;
        public long phaseStartMs;
        public long phaseEndMs;
        public final long deathTimeMs;
        public final boolean unseen;

        public TrackedPlayer(
                String name,
                boolean teammate,
                Phase phase,
                long phaseStartMs,
                long phaseEndMs,
                long deathTimeMs,
                boolean unseen
        ) {
            this.name = name;
            this.teammate = teammate;
            this.phase = phase;
            this.phaseStartMs = phaseStartMs;
            this.phaseEndMs = phaseEndMs;
            this.deathTimeMs = deathTimeMs;
            this.unseen = unseen;
        }
    }

    private static final String[] COUNTDOWN_CACHE = buildCountdownCache(200);
    private static final Comparator<TrackedPlayer> DEATH_TIME_DESC = new Comparator<TrackedPlayer>() {
        @Override
        public int compare(TrackedPlayer first, TrackedPlayer second) {
            return Long.compare(second.deathTimeMs, first.deathTimeMs);
        }
    };

    private static final Map<String, TrackedPlayer> TRACKED_PLAYERS =
            new LinkedHashMap<String, TrackedPlayer>();
    private static List<TrackedPlayer> cachedSortedPlayers = Collections.emptyList();
    private static long cachedSortedVersion = -1L;
    private static long stateVersion;
    private static boolean selfRespawning;
    private static long selfRespawnEndMs;
    private static boolean selfSpawnProtActive;
    private static long selfSpawnProtStartMs;
    private static long selfSpawnProtEndMs;
    private static long lastSelfDeathMs;
    private static int worldGeneration;

    static final class PanelCache {
        long stateVersion = -1L;
        boolean hasSelf;
        long selfTenths = -1L;
        long[] playerTenths = new long[8];
        int playerCount;
        final List<String[]> panels = new ArrayList<String[]>();
    }

    private SpawnProtState() {
    }

    public static long getRespawnMs() {
        return FireballFightConfig.getRespawnTicks() * 50L;
    }

    public static long getSpawnProtMs() {
        return FireballFightConfig.getSpawnProtTicks() * 50L;
    }

    public static synchronized void onPlayerDeath(String playerName) {
        onPlayerDeath(playerName, false, System.currentTimeMillis());
    }

    public static synchronized void onPlayerDeath(String playerName, boolean teammate, long deathTimeMs) {
        onPlayerDeath(playerName, teammate, deathTimeMs, false);
    }

    public static synchronized void onPlayerDeath(
            String playerName,
            boolean teammate,
            long deathTimeMs,
            boolean unseen
    ) {
        if (playerName == null || playerName.isEmpty()) {
            return;
        }
        long now = Math.min(deathTimeMs, System.currentTimeMillis());
        if (unseen && isNearSelfDeath(now)) {
            return;
        }
        long respawnMs = getRespawnMs();
        TRACKED_PLAYERS.put(playerName.toLowerCase(Locale.ROOT), new TrackedPlayer(
                playerName, teammate, Phase.RESPAWNING, now, now + respawnMs, now, unseen));
        stateVersion++;
    }

    private static boolean isNearSelfDeath(long timeMs) {
        return lastSelfDeathMs != 0L && Math.abs(timeMs - lastSelfDeathMs) <= SELF_DEATH_MATCH_MS;
    }

    private static void recordSelfDeath(long deathTimeMs) {
        lastSelfDeathMs = deathTimeMs;
        boolean removed = false;
        Iterator<TrackedPlayer> iterator = TRACKED_PLAYERS.values().iterator();
        while (iterator.hasNext()) {
            TrackedPlayer player = iterator.next();
            if (player.unseen && player.phase == Phase.RESPAWNING
                    && isNearSelfDeath(player.deathTimeMs)) {
                iterator.remove();
                removed = true;
            }
        }
        if (removed) {
            stateVersion++;
        }
    }

    public static synchronized void onSelfDeathCanRespawn() {
        onSelfDeathCanRespawn(System.currentTimeMillis());
    }

    public static synchronized void onSelfDeathCanRespawn(long deathTimeMs) {
        if (selfRespawning) {
            return;
        }
        long now = Math.min(deathTimeMs, System.currentTimeMillis());
        recordSelfDeath(now);
        selfRespawning = true;
        selfRespawnEndMs = now + getRespawnMs();
        if (selfSpawnProtActive) {
            selfSpawnProtActive = false;
            stateVersion++;
        }
        selfSpawnProtStartMs = 0L;
        selfSpawnProtEndMs = 0L;
    }

    public static synchronized void onSelfDeathFinal() {
        onSelfDeathFinal(System.currentTimeMillis());
    }

    public static synchronized void onSelfDeathFinal(long deathTimeMs) {
        if (!selfRespawning) {
            recordSelfDeath(Math.min(deathTimeMs, System.currentTimeMillis()));
        }
        selfRespawning = false;
        selfRespawnEndMs = 0L;
        if (selfSpawnProtActive) {
            selfSpawnProtActive = false;
            stateVersion++;
        }
        selfSpawnProtStartMs = 0L;
        selfSpawnProtEndMs = 0L;
    }

    public static synchronized void onSelfRespawnComplete() {
        onSelfRespawnComplete(System.currentTimeMillis());
    }

    private static void onSelfRespawnComplete(long protectionStartMs) {
        selfRespawning = false;
        selfRespawnEndMs = 0L;
        selfSpawnProtActive = true;
        selfSpawnProtStartMs = protectionStartMs;
        selfSpawnProtEndMs = protectionStartMs + getSpawnProtMs();
        stateVersion++;
    }

    public static synchronized void endProtectionAfterHit(String playerName, String localPlayerName) {
        endProtectionAfterHit(playerName, localPlayerName, System.currentTimeMillis());
    }

    public static synchronized void endProtectionAfterHit(
            String playerName,
            String localPlayerName,
            long hitReceivedAtMs
    ) {
        if (playerName == null || playerName.isEmpty()) {
            return;
        }
        boolean changed = false;
        if (localPlayerName != null && localPlayerName.equalsIgnoreCase(playerName)
                && selfSpawnProtActive && hitReceivedAtMs >= selfSpawnProtStartMs) {
            selfSpawnProtActive = false;
            selfSpawnProtStartMs = 0L;
            selfSpawnProtEndMs = 0L;
            changed = true;
        }
        String key = playerName.toLowerCase(Locale.ROOT);
        TrackedPlayer tracked = TRACKED_PLAYERS.get(key);
        if (tracked != null && tracked.phase == Phase.SPAWN_PROT
                && hitReceivedAtMs >= tracked.phaseStartMs) {
            TRACKED_PLAYERS.remove(key);
            changed = true;
        }
        if (changed) {
            stateVersion++;
        }
    }

    public static synchronized void endProtectionAfterHitIfGeneration(
            int expectedGeneration,
            String playerName,
            String localPlayerName,
            long hitReceivedAtMs
    ) {
        if (worldGeneration == expectedGeneration) {
            endProtectionAfterHit(playerName, localPlayerName, hitReceivedAtMs);
        }
    }

    public static synchronized int getWorldGeneration() {
        return worldGeneration;
    }

    public static synchronized void tick() {
        tickAt(System.currentTimeMillis());
    }

    public static synchronized void tickAt(long now) {
        if (TRACKED_PLAYERS.isEmpty() && !selfRespawning && !selfSpawnProtActive) {
            return;
        }
        boolean changed = false;
        if (!TRACKED_PLAYERS.isEmpty()) {
            long spawnProtMs = getSpawnProtMs();
            Iterator<Map.Entry<String, TrackedPlayer>> iterator = TRACKED_PLAYERS.entrySet().iterator();
            while (iterator.hasNext()) {
                TrackedPlayer player = iterator.next().getValue();
                if (player.phase == Phase.RESPAWNING && now >= player.phaseEndMs) {
                    player.phase = Phase.SPAWN_PROT;
                    player.phaseStartMs = player.phaseEndMs;
                    player.phaseEndMs = player.phaseStartMs + spawnProtMs;
                    changed = true;
                }
                if (player.phase == Phase.SPAWN_PROT && now >= player.phaseEndMs) {
                    iterator.remove();
                    changed = true;
                }
            }
        }

        if (selfRespawning && now >= selfRespawnEndMs) {
            onSelfRespawnComplete(selfRespawnEndMs);
            changed = true;
        }
        if (selfSpawnProtActive && now >= selfSpawnProtEndMs) {
            selfSpawnProtActive = false;
            selfSpawnProtStartMs = 0L;
            selfSpawnProtEndMs = 0L;
            changed = true;
        }
        if (changed) {
            stateVersion++;
        }
    }

    public static synchronized boolean hasSelfSpawnProt() {
        return selfSpawnProtActive;
    }

    public static synchronized double getSelfSpawnProtSecondsRemaining() {
        return selfSpawnProtActive
                ? Math.max(0.0, (selfSpawnProtEndMs - System.currentTimeMillis()) / 1000.0)
                : 0.0;
    }

    private static List<TrackedPlayer> ensureSortedPlayersLocked() {
        if (TRACKED_PLAYERS.isEmpty()) {
            cachedSortedPlayers = Collections.emptyList();
            cachedSortedVersion = stateVersion;
            return cachedSortedPlayers;
        }
        if (cachedSortedVersion != stateVersion) {
            List<TrackedPlayer> active = new ArrayList<TrackedPlayer>(TRACKED_PLAYERS.values());
            Collections.sort(active, DEATH_TIME_DESC);
            cachedSortedPlayers = Collections.unmodifiableList(active);
            cachedSortedVersion = stateVersion;
        }
        return cachedSortedPlayers;
    }

    public static synchronized List<TrackedPlayer> getActiveTrackedPlayers() {
        return ensureSortedPlayersLocked();
    }

    static synchronized boolean refreshPanelCache(PanelCache cache, long now) {
        tickAt(now);
        boolean hasSelf = selfSpawnProtActive;
        long selfTenths = hasSelf ? tenthsRemaining(selfSpawnProtEndMs, now) : -1L;
        List<TrackedPlayer> sorted = ensureSortedPlayersLocked();
        int count = sorted.size();

        boolean unchanged = cache.stateVersion == stateVersion
                && cache.hasSelf == hasSelf
                && cache.selfTenths == selfTenths
                && cache.playerCount == count;
        if (unchanged) {
            for (int i = 0; i < count; i++) {
                if (cache.playerTenths[i] != tenthsRemaining(sorted.get(i).phaseEndMs, now)) {
                    unchanged = false;
                    break;
                }
            }
        }
        if (unchanged) {
            return false;
        }

        if (cache.playerTenths.length < count) {
            cache.playerTenths = Arrays.copyOf(cache.playerTenths, Math.max(cache.playerTenths.length * 2, count));
        }
        cache.panels.clear();
        if (hasSelf) {
            String countdown = formatCountdownTenths(selfTenths);
            cache.panels.add(new String[]{
                    "\u00A7aYour Spawn Protection", "\u00A7eExpires in: \u00A7d" + countdown
            });
        }
        for (int i = 0; i < count; i++) {
            TrackedPlayer player = sorted.get(i);
            long tenths = tenthsRemaining(player.phaseEndMs, now);
            cache.playerTenths[i] = tenths;
            String countdown = formatCountdownTenths(tenths);
            if (player.phase == Phase.RESPAWNING) {
                String deathColor = player.teammate ? "\u00A7a" : "\u00A7c";
                cache.panels.add(new String[]{
                        deathColor + player.name + " DIED!", "\u00A7eRespawning in \u00A7d" + countdown
                });
            } else if (player.phase == Phase.SPAWN_PROT) {
                cache.panels.add(new String[]{
                        "\u00A7a" + player.name + " Spawn Protection", "\u00A7eExpires in: \u00A7d" + countdown
                });
            }
        }

        cache.stateVersion = stateVersion;
        cache.hasSelf = hasSelf;
        cache.selfTenths = selfTenths;
        cache.playerCount = count;
        return true;
    }

    public static double getSecondsRemaining(TrackedPlayer player) {
        return getSecondsRemaining(player, System.currentTimeMillis());
    }

    public static double getSecondsRemaining(TrackedPlayer player, long now) {
        return Math.max(0.0, (player.phaseEndMs - now) / 1000.0);
    }

    public static long tenthsRemaining(long endMs, long now) {
        long ms = endMs - now;
        return ms <= 0L ? 0L : (ms + 50L) / 100L;
    }

    public static synchronized boolean shouldRender() {
        tickAt(System.currentTimeMillis());
        return selfSpawnProtActive || !TRACKED_PLAYERS.isEmpty();
    }

    public static boolean isActive() {
        return shouldRender();
    }

    public static synchronized void clearAll() {
        boolean hadState = !TRACKED_PLAYERS.isEmpty()
                || selfRespawning
                || selfSpawnProtActive
                || lastSelfDeathMs != 0L;
        TRACKED_PLAYERS.clear();
        lastSelfDeathMs = 0L;
        selfRespawning = false;
        selfRespawnEndMs = 0L;
        selfSpawnProtActive = false;
        selfSpawnProtStartMs = 0L;
        selfSpawnProtEndMs = 0L;
        if (hadState) {
            stateVersion++;
        }
    }

    public static synchronized void onWorldChange() {
        clearAll();
        worldGeneration++;
    }

    public static boolean isMatchEndMessage(String formattedText) {
        if (formattedText == null) {
            return false;
        }
        return formattedText.contains("\u00A7r\u00A7e\u00A7lMatch Results\u00A7r\u00A77 (Click to view)")
                || formattedText.contains("\u00A7e forfeited.")
                || formattedText.contains("\u00A7e disconnected.");
    }

    public static boolean shouldIgnoreChat(String stripped) {
        return stripped == null || stripped.isEmpty()
                || stripped.startsWith("(From")
                || stripped.startsWith("(To")
                || stripped.contains(":");
    }

    public static String stripColorCodes(String text) {
        if (text == null) {
            return "";
        }
        int first = text.indexOf('\u00A7');
        if (first < 0) {
            return text;
        }
        int len = text.length();
        StringBuilder out = new StringBuilder(len);
        out.append(text, 0, first);
        for (int i = first; i < len; i++) {
            char c = text.charAt(i);
            if (c == '\u00A7' && i + 1 < len && isFormatCode(text.charAt(i + 1))) {
                i++;
                continue;
            }
            out.append(c);
        }
        return out.toString();
    }

    static boolean isFormatCode(char c) {
        return (c >= '0' && c <= '9')
                || (c >= 'a' && c <= 'f')
                || (c >= 'A' && c <= 'F')
                || (c >= 'k' && c <= 'o')
                || (c >= 'K' && c <= 'O')
                || c == 'r'
                || c == 'R';
    }

    public static String formatCountdown(double seconds) {
        if (Double.isNaN(seconds)
                || Double.isInfinite(seconds)
                || Double.doubleToRawLongBits(seconds) < 0L
                || seconds > 1_000_000.0) {
            return String.format(Locale.ROOT, "%.1f", Double.valueOf(seconds));
        }
        long tenths = Math.round(seconds * 10.0);
        return formatCountdownTenths(tenths);
    }

    public static String formatCountdownTenths(long tenths) {
        if (tenths >= 0L && tenths < COUNTDOWN_CACHE.length) {
            return COUNTDOWN_CACHE[(int) tenths];
        }
        long whole = tenths / 10L;
        long frac = tenths % 10L;
        return new StringBuilder(8)
                .append(whole)
                .append('.')
                .append((char) ('0' + frac))
                .toString();
    }

    private static String[] buildCountdownCache(int maxTenths) {
        String[] cache = new String[maxTenths + 1];
        for (int i = 0; i <= maxTenths; i++) {
            cache[i] = (i / 10) + "." + (i % 10);
        }
        return cache;
    }
}
