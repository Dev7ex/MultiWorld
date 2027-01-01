package com.dev7ex.multiworld.user.inventory;

import com.dev7ex.multiworld.api.user.inventory.WorldUserInventory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryFactory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryScope;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryState;
import java.util.List;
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
    public @NotNull WorldUserInventory create(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope,
                                              @NotNull final ItemStack[] contents, @NotNull final ItemStack[] enderChestContents,
                                              @NotNull final WorldUserInventoryState state) {
        return new DefaultWorldUserInventory(uniqueId, scope, contents, enderChestContents, state);
    }

    @Override
    public @NotNull WorldUserInventory create(@NotNull final Player player, @NotNull final WorldUserInventoryScope scope) {
        final WorldUserInventoryState state = new WorldUserInventoryState(
                player.getHealth(), player.getFoodLevel(), player.getSaturation(), player.getExhaustion(),
                player.getLevel(), player.getExp(), player.getTotalExperience(), player.getInventory().getHeldItemSlot(),
                player.getGameMode(), List.copyOf(player.getActivePotionEffects()));
        return this.create(player.getUniqueId(), scope, player.getInventory().getContents(),
                player.getEnderChest().getContents(), state);
    }

    @Override
    public @NotNull WorldUserInventory createEmpty(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope) {
        return this.create(uniqueId, scope, new ItemStack[0], new ItemStack[0]);
    }

}
