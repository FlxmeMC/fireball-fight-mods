package net.weavemc.mods.fireballfightutils;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FireballFightConfigTest {
    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    private Path configFile;

    @Before
    public void setUp() throws Exception {
        configFile = tempFolder.newFolder("config").toPath().resolve("fireballfightutils.properties");
        FireballFightConfig.resetSaveStateForTest();
        FireballFightConfig.setConfigPathOverrideForTest(configFile);
        FireballFightConfig.setDebounceForTest(80L, 400L);
        FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setModEnabled(true);
            FireballFightConfig.setBlockhitVolume(1.0F);
            FireballFightConfig.setSpawnProtX(10.0F);
            FireballFightConfig.setTimerY(10.0F);
        });
        FireballFightConfig.flush();
        FireballFightConfig.setConfigPathOverrideForTest(configFile);
    }

    @After
    public void tearDown() {
        FireballFightConfig.resetSaveStateForTest();
    }

    @Test
    public void coalescesRapidSetterBurstIntoSingleAtomicWrite() throws Exception {
        for (int i = 1; i <= 20; i++) {
            FireballFightConfig.setSpawnProtX(i * 5.0F);
        }
        // Must not have written synchronously before the debounce elapses.
        assertEquals(0L, FireballFightConfig.getWriteCountForTest());

        long deadline = System.currentTimeMillis() + 2_000L;
        while (FireballFightConfig.getWriteCountForTest() == 0L && System.currentTimeMillis() < deadline) {
            Thread.sleep(15L);
        }
        assertEquals(1L, FireballFightConfig.getWriteCountForTest());
        assertTrue(Files.isRegularFile(configFile));
        assertFalse(Files.exists(configFile.resolveSibling(configFile.getFileName().toString() + ".tmp")));

        Properties props = new Properties();
        try (java.io.InputStream in = Files.newInputStream(configFile)) {
            props.load(in);
        }
        assertEquals("100.0", props.getProperty("spawnProt.x"));
    }

    @Test
    public void flushPersistsPendingChangesSynchronouslyAndLoadSkipsSaves() throws Exception {
        FireballFightConfig.setDebounceForTest(60_000L, 60_000L);
        FireballFightConfig.setTimerY(42.5F);
        FireballFightConfig.setBlockhitVolume(0.35F);
        assertEquals(0L, FireballFightConfig.getWriteCountForTest());

        FireballFightConfig.flush();
        assertEquals(1L, FireballFightConfig.getWriteCountForTest());

        // Reset in-memory values without writing, then load from disk.
        FireballFightConfig.runWithoutSyncNotification(() -> {
            FireballFightConfig.setTimerY(0.0F);
            FireballFightConfig.setBlockhitVolume(1.0F);
        });
        FireballFightConfig.setConfigPathOverrideForTest(configFile);
        FireballFightConfig.load();

        assertEquals(42.5F, FireballFightConfig.getTimerY(), 0.0001F);
        assertEquals(0.35F, FireballFightConfig.getBlockhitVolume(), 0.0001F);
        FireballFightConfig.flush();
        assertEquals(0L, FireballFightConfig.getWriteCountForTest());
    }

    @Test
    public void setModEnabledNotifiesSyncListenersAndUnchangedSettersDoNothing() {
        AtomicInteger notifications = new AtomicInteger();
        FireballFightConfig.addSyncListener(notifications::incrementAndGet);

        // Unchanged value should not notify or schedule a save.
        FireballFightConfig.setModEnabled(true);
        FireballFightConfig.setBlockhitVolume(1.0F);
        assertEquals(0, notifications.get());
        FireballFightConfig.flush();
        assertEquals(0L, FireballFightConfig.getWriteCountForTest());

        FireballFightConfig.setModEnabled(false);
        assertEquals(1, notifications.get());
        FireballFightConfig.flush();
        assertEquals(1L, FireballFightConfig.getWriteCountForTest());
    }
}
