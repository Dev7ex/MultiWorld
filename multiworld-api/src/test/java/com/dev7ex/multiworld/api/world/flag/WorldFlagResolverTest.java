package com.dev7ex.multiworld.api.world.flag;

import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WorldFlagResolverTest {

    @Test
    void localValueWinsOverGroupAndParent() {
        final WorldGroup parent = mock(WorldGroup.class);
        when(parent.getFlags()).thenReturn(WorldFlags.EMPTY.with(BuiltinWorldFlags.PVP, false));
        final WorldGroup child = mock(WorldGroup.class);
        when(child.getFlags()).thenReturn(WorldFlags.EMPTY);
        when(child.getParentId()).thenReturn(1);
        final var groups = Map.of(1, parent, 2, child);
        final var resolver = new WorldFlagResolver(id -> Optional.ofNullable(groups.get(id)));
        final WorldContext context = mock(WorldContext.class);
        when(context.getGroupId()).thenReturn(2);
        when(context.getFlags()).thenReturn(WorldFlags.EMPTY);
        assertEquals(WorldFlagValue.Source.PARENT_GROUP, resolver.resolve(context, BuiltinWorldFlags.PVP).orElseThrow().source());
        assertFalse(resolver.resolve(context, BuiltinWorldFlags.PVP).orElseThrow().value());
        when(child.getFlags()).thenReturn(WorldFlags.EMPTY.with(BuiltinWorldFlags.PVP, true));
        assertEquals(WorldFlagValue.Source.GROUP, resolver.resolve(context, BuiltinWorldFlags.PVP).orElseThrow().source());
        when(context.getFlags()).thenReturn(WorldFlags.EMPTY.with(BuiltinWorldFlags.PVP, false));
        assertEquals(WorldFlagValue.Source.OVERRIDE, resolver.resolve(context, BuiltinWorldFlags.PVP).orElseThrow().source());
        assertFalse(resolver.resolve(context, BuiltinWorldFlags.PVP).orElseThrow().value());
    }

    @Test
    void inventoryModeCanOverrideInheritedGroupMode() {
        final var group = mock(WorldGroup.class);
        final var context = mock(WorldContext.class);
        final var flag = BuiltinWorldFlags.INVENTORY;
        final var mode = com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryMode.GROUP;
        when(group.getFlags()).thenReturn(WorldFlags.EMPTY.with(flag, mode));
        when(context.getGroupId()).thenReturn(2);
        when(context.getFlags()).thenReturn(WorldFlags.EMPTY);
        final var resolver = new WorldFlagResolver(id -> Optional.of(group));
        assertEquals(mode, resolver.resolve(context, flag).orElseThrow().value());
        when(context.getFlags()).thenReturn(WorldFlags.EMPTY.with(flag, flag.getDefaultValue()));
        assertEquals(flag.getDefaultValue(), resolver.resolve(context, flag).orElseThrow().value());
        assertEquals(WorldFlagValue.Source.OVERRIDE, resolver.resolve(context, flag).orElseThrow().source());
    }

    @Test
    void cyclicHierarchyTerminates() {
        final WorldGroup group = mock(WorldGroup.class);
        when(group.getFlags()).thenReturn(WorldFlags.EMPTY);
        when(group.getParentId()).thenReturn(1);
        final var resolver = new WorldFlagResolver(id -> Optional.of(group));
        assertTrue(resolver.resolve(1, BuiltinWorldFlags.PVP).isEmpty());
    }

    @Test
    void globalConfigurationIsUsedAfterGroupFallback() {
        final var resolver = new WorldFlagResolver(id -> Optional.empty(),
                () -> WorldFlags.EMPTY.with(BuiltinWorldFlags.PVP, false));
        final var value = resolver.resolve(17, BuiltinWorldFlags.PVP).orElseThrow();
        assertEquals(WorldFlagValue.Source.CONFIGURATION, value.source());
        assertFalse(value.value());
    }

    @Test
    void builderCreatesIndependentDefinitions() {
        final var builder = WorldFlagBuilder.booleanFlag(new NamespacedKey("example", "flag"));
        final WorldFlag<Boolean> first = builder.build();
        builder.defaultValue(false);
        assertTrue(first.getDefaultValue());
        assertFalse(builder.build().getDefaultValue());
        assertThrows(IllegalArgumentException.class, () -> first.deserialize("invalid"));
    }

}
