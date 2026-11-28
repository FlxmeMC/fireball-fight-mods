package net.weavemc.mods.fireballfightutils.servercontext;

import org.junit.Test;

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

        assertFalse(MinemenDestination.isAllowedAddress("hypixel.net"));
        assertFalse(MinemenDestination.isAllowedAddress("fakeminemen.club"));
        assertFalse(MinemenDestination.isAllowedAddress("minemen.club.evil.com"));
        assertFalse(MinemenDestination.isAllowedAddress(null));
        assertFalse(MinemenDestination.isAllowedAddress(""));
    }

    @Test
    public void tracksConnectionSessionLifecycle() {
        ConnectionSession session = new ConnectionSession();
        assertFalse(session.isAllowed());

        session.update("na.minemen.club", true, false, false);
        assertTrue(session.isAllowed());
        assertEquals("na.minemen.club", session.activeAddress());

        // Preserves allowed state across in-game world swaps if serverData temporarily nulls
        session.update(null, true, false, false);
        assertTrue(session.isAllowed());

        // Clears on disconnect screen without world
        session.update("na.minemen.club", false, false, true);
        assertFalse(session.isAllowed());
        assertNull(session.activeAddress());

        // Clears on singleplayer
        session.update("na.minemen.club", true, true, false);
        assertFalse(session.isAllowed());
    }
}
