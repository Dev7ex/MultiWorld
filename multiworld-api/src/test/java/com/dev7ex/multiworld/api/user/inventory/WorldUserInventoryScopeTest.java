package com.dev7ex.multiworld.api.user.inventory;

import com.dev7ex.multiworld.api.world.flag.BuiltinWorldFlags;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WorldUserInventoryScopeTest {

    @Test
    void roundTripsScopesWithoutCollisions() {
        final var global = WorldUserInventoryScope.GLOBAL;
        final var world = WorldUserInventoryScope.of(new NamespacedKey("multiworld", "survival"));
        final var group = WorldUserInventoryScope.ofGroup(3, 1795358552004L);

        for (final var scope : List.of(global, world, group)) {
            assertEquals(scope, WorldUserInventoryScope.fromString(scope.asString()));
        }
        assertNotEquals(global, group);
        assertNotEquals(world, group);
        assertNotEquals(group, WorldUserInventoryScope.ofGroup(3, 1795358552005L));
        assertNull(WorldUserInventoryScope.fromString("group/-1/100"));
        assertNull(WorldUserInventoryScope.fromString("group/3/invalid"));
    }

    @Test
    void inventoryFlagDefaultsToGlobalAndRejectsUnknownValues() {
        final var flag = BuiltinWorldFlags.INVENTORY;

        assertEquals(WorldUserInventoryMode.GLOBAL, flag.getDefaultValue());
        for (final var mode : WorldUserInventoryMode.values()) {
            assertEquals(mode, flag.deserialize(flag.serialize(mode)));
        }
        assertThrows(IllegalArgumentException.class, () -> flag.deserialize("true"));
    }

    @Test
    void newPlayerStateIsEmptyAndHealthy() {
        final var state = WorldUserInventoryState.empty();

        assertEquals(20, state.health(), 0.001);
        assertEquals(20, state.foodLevel());
        assertEquals(0, state.totalExperience());
        assertTrue(state.effects().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new WorldUserInventoryState(
                Double.NaN, 20, 5, 0, 0, 0, 0, 0, state.gameMode(), List.of()));
    }
}
