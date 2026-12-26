package com.dev7ex.multiworld.user.inventory;

import com.dev7ex.multiworld.api.user.inventory.WorldUserInventory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryScope;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.UUID;

/**
 * @author Dev7ex
 * @since 17.11.2026
 */
public class DefaultWorldUserInventory implements WorldUserInventory {

    @Getter(AccessLevel.PUBLIC)
    private final UUID uniqueId;

    @Getter(AccessLevel.PUBLIC)
    private final WorldUserInventoryScope scope;

    private final ItemStack[] contents;
    private final ItemStack[] enderChestContents;

    public DefaultWorldUserInventory(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope,
                                     @NotNull final ItemStack[] contents, @NotNull final ItemStack[] enderChestContents) {
        this.uniqueId = uniqueId;
        this.scope = scope;
        this.contents = DefaultWorldUserInventory.copyAll(contents);
        this.enderChestContents = DefaultWorldUserInventory.copyAll(enderChestContents);
    }

    @Override
    public @NotNull ItemStack[] getContents() {
        return DefaultWorldUserInventory.copyAll(this.contents);
    }

    @Override
    public @NotNull ItemStack[] getEnderChestContents() {
        return DefaultWorldUserInventory.copyAll(this.enderChestContents);
    }

    @Override
    public void apply(@NotNull final Player player) {
        DefaultWorldUserInventory.fill(player.getInventory(), this.contents);
        DefaultWorldUserInventory.fill(player.getEnderChest(), this.enderChestContents);
        player.updateInventory();
    }

    private static void fill(@NotNull final Inventory inventory, @NotNull final ItemStack[] contents) {
        inventory.clear();
        inventory.setContents(Arrays.copyOf(DefaultWorldUserInventory.copyAll(contents), Math.min(contents.length, inventory.getSize())));
    }

    @NotNull
    private static ItemStack[] copyAll(@NotNull final ItemStack[] items) {
        return Arrays.stream(items)
                .map(DefaultWorldUserInventory::copy)
                .toArray(ItemStack[]::new);
    }

    @Nullable
    private static ItemStack copy(@Nullable final ItemStack item) {
        return (item == null) ? null : item.clone();
    }

}
