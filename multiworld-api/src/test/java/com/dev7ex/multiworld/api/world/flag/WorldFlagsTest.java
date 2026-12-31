package com.dev7ex.multiworld.api.world.flag;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldFlagsTest {
    @Test
    void roundTripPreservesOverrides() {
        final WorldFlags flags = WorldFlags.EMPTY.with(WorldFlag.PVP, "false")
                .with(WorldFlag.DIFFICULTY, "HARD");
        assertEquals(flags, WorldFlags.decode(flags.encode()));
        assertEquals("hard", flags.values().get(WorldFlag.DIFFICULTY));
        assertTrue(WorldFlags.EMPTY.values().isEmpty());
    }

    @Test
    void invalidValueIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> WorldFlags.EMPTY.with(WorldFlag.AUTO_SAVE, "maybe"));
        assertThrows(IllegalArgumentException.class, () -> WorldFlags.decode("difficulty=unknown"));
    }
}
