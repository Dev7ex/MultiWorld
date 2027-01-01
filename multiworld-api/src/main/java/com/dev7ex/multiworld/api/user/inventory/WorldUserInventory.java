package com.dev7ex.multiworld.api.user.inventory;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Represents the stored inventory, ender chest and player state of a user within a {@link WorldUserInventoryScope}.
 *
 * @author Dev7ex
 * @since 17.11.2026
 */
public interface WorldUserInventory {

    @NotNull
    UUID getUniqueId();

    @NotNull
    WorldUserInventoryScope getScope();

    @NotNull
    ItemStack[] getContents();

    @NotNull
    ItemStack[] getEnderChestContents();

    @NotNull
    default WorldUserInventoryState getState() {
        return WorldUserInventoryState.empty();
    }

    /**
     * Replaces the inventory and ender chest of the given player with the stored contents.
     *
     * <p>Must be called on the thread owning the player.</p>
     *
     * @param player the player to apply the contents to
     */
    void apply(@NotNull final Player player);

}
