package net.weavemc.mods.fireballfightutils.servercontext;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ServerContextTest {
    @Test
    public void parsesHostAndPortCorrectly() {
        ServerAddress addr = ServerAddress.parse("na.minemen.club:25565");
        assertNotNull(addr);
        assertEquals("na.minemen.club", addr.host());
        assertEquals(25565, addr.port());

        ServerAddress trailingDot = ServerAddress.parse("EU.MINEMEN.CLUB.");
        assertNotNull(trailingDot);
        assertEquals("eu.minemen.club", trailingDot.host());
        assertEquals(25565, trailingDot.port());
    }

    @Test
    public void validatesMinemenDomains() {
        assertTrue(MinemenDestination.isAllowedAddress("minemen.club"));
        assertTrue(MinemenDestination.isAllowedAddress("na.minemen.club"));
        assertTrue(MinemenDestination.isAllowedAddress("eu.minemen.club:25565"));
        assertTrue(MinemenDestination.isAllowedAddress("as.minemen.club"));
        assertTrue(MinemenDestination.isAllowedAddress("mmc.party"));
        assertTrue(MinemenDestination.isAllowedAddress("na.mmc.party"));
        assertTrue(MinemenDestination.isAllowedHost("NA.MINEMEN.CLUB."));

        assertFalse(MinemenDestination.isAllowedAddress("hypixel.net"));
        assertFalse(MinemenDestination.isAllowedAddress("fakeminemen.club"));
        assertFalse(MinemenDestination.isAllowedAddress("minemen.club.evil.com"));
        assertFalse(MinemenDestination.isAllowedAddress(null));
        assertFalse(MinemenDestination.isAllowedAddress(""));
        assertFalse(MinemenDestination.isAllowedHost("hypixel.net"));
    }

    @Test
    public void tracksConnectionSessionLifecycle() {
        ConnectionSession session = new ConnectionSession();
        assertFalse(session.isAllowed());

        assertTrue(session.update("na.minemen.club", true, false, false));
        assertTrue(session.isAllowed());
        assertEquals("na.minemen.club", session.activeAddress());

        // Preserves allowed state across in-game world swaps if serverData temporarily nulls
        assertFalse(session.update(null, true, false, false));
        assertTrue(session.isAllowed());

        // Clears on disconnect screen without world
        assertTrue(session.update("na.minemen.club", false, false, true));
        assertFalse(session.isAllowed());
        assertNull(session.activeAddress());

        // Clears on singleplayer
        assertFalse(session.update("na.minemen.club", true, true, false));
        assertFalse(session.isAllowed());
    }

    @Test
    public void cachesAddressEvaluationAcrossRepeatedTicks() {
        final AtomicInteger evaluations = new AtomicInteger();
        ConnectionSession session = new ConnectionSession(new Predicate<String>() {
            @Override
            public boolean test(String addr) {
                evaluations.incrementAndGet();
                return MinemenDestination.isAllowedAddress(addr);
            }
        });

        // First connection evaluates once
        assertTrue(session.update("na.minemen.club", false, false, false));
        assertEquals(1, evaluations.get());
        assertTrue(session.isAllowed());

        // Transition to world with same address does not re-parse
        assertTrue(session.update("na.minemen.club", true, false, false));
        assertEquals(1, evaluations.get());
        assertTrue(session.isAllowed());

        // Repeated ticks with same address (exact or whitespace-padded) skip parsing
        for (int i = 0; i < 100; i++) {
            assertFalse(session.update("na.minemen.club", true, false, false));
        }
        assertFalse(session.update("  na.minemen.club  ", true, false, false));
        assertEquals(1, evaluations.get());

        // World swap with temporary null server IP preserves state without parsing
        assertFalse(session.update(null, true, false, false));
        assertEquals(1, evaluations.get());
        assertTrue(session.isAllowed());

        // Switching to a different server re-evaluates once
        assertTrue(session.update("hypixel.net", true, false, false));
        assertEquals(2, evaluations.get());
        assertFalse(session.isAllowed());
        assertEquals("hypixel.net", session.activeAddress());

        // Repeated ticks on disallowed server also skip parsing
        assertFalse(session.update("hypixel.net", true, false, false));
        assertEquals(2, evaluations.get());

        // Disconnect clears state; reconnecting re-evaluates
        assertTrue(session.update("hypixel.net", false, false, true));
        assertFalse(session.isAllowed());
        assertNull(session.activeAddress());
        assertTrue(session.update("na.minemen.club", true, false, false));
        assertEquals(3, evaluations.get());
        assertTrue(session.isAllowed());
    }

    @Test
    public void serverContextReadsCachedDefaultsSafely() {
        assertFalse(ServerContext.isAllowed());
        assertNull(ServerContext.currentAddress());
    }
}
