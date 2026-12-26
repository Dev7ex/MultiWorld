package com.dev7ex.multiworld.user.inventory;

import com.dev7ex.multiworld.api.user.inventory.WorldUserInventory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryFactory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryScope;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * @author Dev7ex
 * @since 17.11.2026
 */
public class DefaultWorldUserInventoryFactory implements WorldUserInventoryFactory {

    @Override
    public @NotNull WorldUserInventory create(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope,
                                              @NotNull final ItemStack[] contents, @NotNull final ItemStack[] enderChestContents) {
        return new DefaultWorldUserInventory(uniqueId, scope, contents, enderChestContents);
    }

    @Override
    public @NotNull WorldUserInventory create(@NotNull final Player player, @NotNull final WorldUserInventoryScope scope) {
        return this.create(player.getUniqueId(), scope, player.getInventory().getContents(), player.getEnderChest().getContents());
    }

    @Override
    public @NotNull WorldUserInventory createEmpty(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope) {
        return this.create(uniqueId, scope, new ItemStack[0], new ItemStack[0]);
    }

}
