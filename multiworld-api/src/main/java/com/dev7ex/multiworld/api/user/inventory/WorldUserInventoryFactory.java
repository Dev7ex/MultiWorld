package com.dev7ex.multiworld.api.user.inventory;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * @author Dev7ex
 * @since 17.11.2026
 */
public interface WorldUserInventoryFactory {

    @NotNull
    WorldUserInventory create(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope,
                              @NotNull final ItemStack[] contents, @NotNull final ItemStack[] enderChestContents);

    @NotNull
    WorldUserInventory create(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope,
                              @NotNull final ItemStack[] contents, @NotNull final ItemStack[] enderChestContents,
                              @NotNull final WorldUserInventoryState state);

    /**
     * Creates a snapshot of the current inventory and ender chest of the given player.
     *
     * <p>Must be called on the thread owning the player.</p>
     *
     * @param player the player to take the snapshot of
     * @param scope  the scope the snapshot belongs to
     * @return the snapshot
     */
    @NotNull
    WorldUserInventory create(@NotNull final Player player, @NotNull final WorldUserInventoryScope scope);

    @NotNull
    WorldUserInventory createEmpty(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope);

}
