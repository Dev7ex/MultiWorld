package com.dev7ex.multiworld.api.world;

import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldLinksTest {

    @Test
    void linksAreImmutableAndRoundTrip() {
        final NamespacedKey nether = new NamespacedKey("multiworld", "nether_test");
        final NamespacedKey end = new NamespacedKey("multiworld", "end_test");
        final WorldLinks links = WorldLinks.EMPTY.with(WorldEnvironment.NETHER, nether)
                .with(WorldEnvironment.THE_END, end);
        assertTrue(WorldLinks.EMPTY.destinations().isEmpty());
        assertEquals(links, WorldLinks.decode(links.encode()));
        assertEquals(nether, links.find(WorldEnvironment.NETHER).orElseThrow());
        assertEquals(end, links.find(WorldEnvironment.THE_END).orElseThrow());
        assertTrue(links.with(WorldEnvironment.NETHER, null).find(WorldEnvironment.NETHER).isEmpty());
        assertTrue(links.find(WorldEnvironment.NETHER).isPresent());
        assertEquals(WorldLinks.EMPTY, WorldLinks.decode(""));
    }

    @Test
    void onlySupportedPortalPairsAreAllowed() {
        assertTrue(WorldLinks.supports(WorldEnvironment.NORMAL, WorldEnvironment.NETHER));
        assertTrue(WorldLinks.supports(WorldEnvironment.NETHER, WorldEnvironment.NORMAL));
        assertTrue(WorldLinks.supports(WorldEnvironment.NORMAL, WorldEnvironment.THE_END));
        assertTrue(WorldLinks.supports(WorldEnvironment.THE_END, WorldEnvironment.NORMAL));
        assertFalse(WorldLinks.supports(WorldEnvironment.NORMAL, WorldEnvironment.NORMAL));
        assertFalse(WorldLinks.supports(WorldEnvironment.NETHER, WorldEnvironment.THE_END));
    }

    @Test
    void rejectsMalformedAndDuplicateEntries() {
        assertThrows(IllegalArgumentException.class, () -> WorldLinks.decode("invalid"));
        assertThrows(IllegalArgumentException.class, () -> WorldLinks.decode("NETHER=multiworld:a;NETHER=multiworld:b"));
    }
}
