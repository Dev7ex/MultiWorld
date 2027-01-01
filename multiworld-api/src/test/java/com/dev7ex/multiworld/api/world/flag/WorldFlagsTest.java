package com.dev7ex.multiworld.api.world.flag;

import com.dev7ex.multiworld.api.world.flag.type.StringFlag;
import org.bukkit.Difficulty;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldFlagsTest {

    @Test
    void roundTripPreservesTypedOverrides() {
        final WorldFlags flags = WorldFlags.EMPTY.with(BuiltinWorldFlags.PVP, false)
                .with(BuiltinWorldFlags.DIFFICULTY, Difficulty.HARD);
        assertEquals(flags, WorldFlags.decode(flags.encode()));
        assertEquals(Difficulty.HARD, flags.find(BuiltinWorldFlags.DIFFICULTY).orElseThrow());
        assertFalse(flags.getOrDefault(BuiltinWorldFlags.PVP));
        assertTrue(WorldFlags.EMPTY.values().isEmpty());
        assertTrue(flags.without(BuiltinWorldFlags.PVP).getOrDefault(BuiltinWorldFlags.PVP));
    }

    @Test
    void readsLegacyFlagsWithoutDiscardingUnknownKeys() {
        final WorldFlags flags = WorldFlags.decode("pvp=false,difficulty=hard,external:custom=SomeValue");
        assertFalse(flags.getOrDefault(BuiltinWorldFlags.PVP));
        assertEquals(Difficulty.HARD, flags.getOrDefault(BuiltinWorldFlags.DIFFICULTY));
        assertEquals("SomeValue", flags.values().get(new NamespacedKey("external", "custom")));
        assertEquals(flags, WorldFlags.decode(flags.encode()));
    }

    @Test
    void strictlyRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> BuiltinWorldFlags.AUTO_SAVE.deserialize("maybe"));
        assertThrows(IllegalArgumentException.class, () -> BuiltinWorldFlags.DIFFICULTY.deserialize("unknown"));
        assertThrows(IllegalArgumentException.class, () -> BuiltinWorldFlags.VIEW_DISTANCE.deserialize("33"));
        assertThrows(IllegalArgumentException.class, () -> WorldFlags.EMPTY.with(BuiltinWorldFlags.VIEW_DISTANCE, 1));
    }

    @Test
    void preservesCustomStringValues() {
        final StringFlag flag = new StringFlag(new NamespacedKey("example", "message"), "", 64,
                Material.PAPER, "Message", "Custom string flag") {};
        final String input = "Hello, Äther = 100% + world";
        final WorldFlags flags = WorldFlags.EMPTY.with(flag, input);
        assertEquals(input, WorldFlags.decode(flags.encode()).find(flag).orElseThrow());
        assertEquals("", WorldFlags.decode(WorldFlags.EMPTY.with(flag, "").encode()).find(flag).orElseThrow());
    }

    @Test
    void booleanAndEnumChoicesAreSelectable() {
        assertEquals(false, BuiltinWorldFlags.PVP.getNextValue(true).orElseThrow());
        assertTrue(BuiltinWorldFlags.DIFFICULTY.getSuggestions().contains("hard"));
    }
}
