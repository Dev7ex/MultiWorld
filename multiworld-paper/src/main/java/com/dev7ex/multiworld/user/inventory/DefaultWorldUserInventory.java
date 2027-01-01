package com.dev7ex.multiworld.user.inventory;

import com.dev7ex.multiworld.api.user.inventory.WorldUserInventory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryScope;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryState;
import org.bukkit.potion.PotionEffect;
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

    @Getter(AccessLevel.PUBLIC)
    private final WorldUserInventoryState state;

    public DefaultWorldUserInventory(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope,
                                     @NotNull final ItemStack[] contents, @NotNull final ItemStack[] enderChestContents) {
        this(uniqueId, scope, contents, enderChestContents, WorldUserInventoryState.empty());
    }

    public DefaultWorldUserInventory(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope,
                                     @NotNull final ItemStack[] contents, @NotNull final ItemStack[] enderChestContents,
                                     @NotNull final WorldUserInventoryState state) {
        this.state = java.util.Objects.requireNonNull(state);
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
        if (!player.getUniqueId().equals(this.uniqueId)) {
            throw new IllegalArgumentException("Inventory belongs to another user");
        }
        // Validate both sizes before changing either inventory.
        if (this.contents.length > player.getInventory().getSize()
                || this.enderChestContents.length > player.getEnderChest().getSize()) {
            throw new IllegalStateException("Stored inventory does not fit the player");
        }
        player.setGameMode(this.state.gameMode());
        if (player.getGameMode() != this.state.gameMode()) {
            throw new IllegalStateException("Stored game mode could not be applied");
        }
        DefaultWorldUserInventory.fill(player.getInventory(), this.contents);
        DefaultWorldUserInventory.fill(player.getEnderChest(), this.enderChestContents);
        player.getInventory().setHeldItemSlot(this.state.heldItemSlot());
        for (final PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        for (final PotionEffect effect : this.state.effects()) {
            player.addPotionEffect(effect);
        }
        player.setHealth(Math.max(Math.min(1.0, player.getMaxHealth()),
                Math.min(this.state.health(), player.getMaxHealth())));
        player.setFoodLevel(this.state.foodLevel());
        player.setSaturation(Math.min(this.state.saturation(), this.state.foodLevel()));
        player.setExhaustion(this.state.exhaustion());
        player.setTotalExperience(this.state.totalExperience());
        player.setLevel(this.state.level());
        player.setExp(this.state.experience());
        player.updateInventory();
    }

    private static void fill(@NotNull final Inventory inventory, @NotNull final ItemStack[] contents) {
        inventory.clear();
        inventory.setContents(Arrays.copyOf(DefaultWorldUserInventory.copyAll(contents), inventory.getSize()));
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
