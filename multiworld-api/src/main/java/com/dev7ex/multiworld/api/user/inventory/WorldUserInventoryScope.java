package com.dev7ex.multiworld.api.user.inventory;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Identifies the storage slot of a {@link WorldUserInventory}.
 *
 * <p>Worlds with their own inventory use their world key as scope.
 * All other worlds share the {@link #GLOBAL} scope.</p>
 *
 * @author Dev7ex
 * @since 26.12.2026
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@EqualsAndHashCode
public final class WorldUserInventoryScope {

    private static final String GLOBAL_ID = "global";

    public static final WorldUserInventoryScope GLOBAL = new WorldUserInventoryScope(null);

    @Getter(AccessLevel.PUBLIC)
    @Nullable
    private final NamespacedKey worldKey;

    @NotNull
    public static WorldUserInventoryScope of(@NotNull final NamespacedKey worldKey) {
        return new WorldUserInventoryScope(worldKey);
    }

    @Nullable
    public static WorldUserInventoryScope fromString(@NotNull final String id) {
        if (id.equals(WorldUserInventoryScope.GLOBAL_ID)) {
            return WorldUserInventoryScope.GLOBAL;
        }
        final NamespacedKey worldKey = NamespacedKey.fromString(id);

        return (worldKey == null) ? null : WorldUserInventoryScope.of(worldKey);
    }

    public boolean isGlobal() {
        return this.worldKey == null;
    }

    @NotNull
    public String asString() {
        return (this.worldKey == null) ? WorldUserInventoryScope.GLOBAL_ID : this.worldKey.asString();
    }

    @Override
    public String toString() {
        return this.asString();
    }

}
