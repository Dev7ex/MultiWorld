package com.dev7ex.multiworld.inventory.menu;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.inventory.WorldInventoryHolder;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenuRegistry;
import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * @author Dev7ex
 * @since 12.06.2025
 */
@Getter(AccessLevel.PUBLIC)
public class DefaultWorldInventoryMenuRegistry extends DefaultWorldModule implements WorldInventoryMenuRegistry {

    private final Map<Class<? extends WorldInventoryHolder>, List<WorldInventoryHolder>> inventories = new ConcurrentHashMap<>();

    public DefaultWorldInventoryMenuRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {
        // TODO document why this method is empty
    }

    @Override
    public void onDisable() {
        if (super.getMultiWorldApi().getScheduler().isRegionized()) {
            return;
        }

        Bukkit.getOnlinePlayers()
                .stream()
                .filter(player -> player.getOpenInventory().getTopInventory().getHolder(false) instanceof WorldInventoryHolder)
                .forEach(player -> player.closeInventory(InventoryCloseEvent.Reason.PLUGIN));
    }

    @Override
    public <T extends WorldInventoryHolder> void register(@NonNull final T inventory) {
        this.inventories.compute(inventory.getClass(), (key, holders) -> {
            final List<WorldInventoryHolder> inventoryHolders = holders != null ? holders : new CopyOnWriteArrayList<>();
            inventoryHolders.add(inventory);
            return inventoryHolders;
        });
    }

    @Override
    public <T extends WorldInventoryHolder> void unregister(@NonNull final T inventory) {
        this.inventories.computeIfPresent(inventory.getClass(), (key, inventoryHolders) -> {
            inventoryHolders.remove(inventory);
            return inventoryHolders.isEmpty() ? null : inventoryHolders;
        });
    }

    @Override
    public void updateInventories(@NotNull Class<? extends WorldInventoryHolder> inventoryClazz) {
        final WorldScheduler scheduler = super.getMultiWorldApi().getScheduler();

        for (final Map.Entry<Class<? extends WorldInventoryHolder>, List<WorldInventoryHolder>> entry : this.inventories.entrySet()) {
            if (!inventoryClazz.isAssignableFrom(entry.getKey())) {
                continue;
            }
            for (final WorldInventoryHolder holder : entry.getValue()) {
                final Player player = holder.getPlayer();

                if (player == null) {
                    continue;
                }
                if ((!scheduler.isRegionized()) || (Bukkit.isOwnedByCurrentRegion(player))) {
                    holder.onUpdate();
                    continue;
                }
                scheduler.runOnEntity(player, holder::onUpdate);
            }
        }
    }

    @Override
    public List<WorldInventoryHolder> getInventories(@NotNull Class<? extends WorldInventoryHolder> inventoryClazz) {
        return this.inventories.get(inventoryClazz);
    }

}
