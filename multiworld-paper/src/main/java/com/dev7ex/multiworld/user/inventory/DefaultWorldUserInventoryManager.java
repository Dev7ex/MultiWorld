package com.dev7ex.multiworld.user.inventory;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.user.inventory.*;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;

/**
 * @author Dev7ex
 * @since 26.12.2026
 */
public class DefaultWorldUserInventoryManager implements WorldUserInventoryManager {

    private final MultiWorldApi multiWorldApi;

    public DefaultWorldUserInventoryManager(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
    }

    @Override
    public boolean isSeparated(@NotNull final WorldContext context) {
        final WorldGroup group = context.getGroup();

        return false; //(context.isSeparateInventory()) || ((group != null) && (group.isSeparateInventory()));
    }

    @Override
    public @NotNull WorldUserInventoryScope resolveScope(@NotNull final WorldContext context) {
        return this.isSeparated(context) ? WorldUserInventoryScope.of(context.getKey()) : WorldUserInventoryScope.GLOBAL;
    }

    @Override
    public void synchronize(@NotNull final Player player) {
        final UUID uniqueId = player.getUniqueId();
        final WorldUserInventoryRegistry registry = this.multiWorldApi.getUserInventoryRegistry();

        if (!this.ensureLoaded(player, registry)) {
            return;
        }
        final WorldUserInventoryScope target = this.multiWorldApi.getWorldRegistry().find(player.getWorld())
                .map(this::resolveScope)
                .orElse(WorldUserInventoryScope.GLOBAL);
        final Optional<WorldUserInventoryScope> active = registry.findActiveScope(uniqueId);

        if (active.isEmpty()) {
            registry.setActiveScope(uniqueId, target);
            registry.save(uniqueId);
            return;
        }

        if (active.get().equals(target)) {
            return;
        }
        this.switchScope(player, registry, active.get(), target);
    }

    @Override
    public void synchronizeAll() {
        for (final Player player : Bukkit.getOnlinePlayers()) {
            this.multiWorldApi.getScheduler().runOnEntity(player, () -> this.synchronize(player));
        }
    }

    private void switchScope(@NotNull final Player player, @NotNull final WorldUserInventoryRegistry registry,
                             @NotNull final WorldUserInventoryScope from, @NotNull final WorldUserInventoryScope to) {
        final UUID uniqueId = player.getUniqueId();
        final WorldUserInventoryFactory factory = this.multiWorldApi.getUserInventoryFactory();
        final WorldUserInventory previous = factory.create(player, from);

        registry.register(previous);

        try {
            registry.find(uniqueId, to)
                    .orElseGet(() -> factory.createEmpty(uniqueId, to))
                    .apply(player);
            registry.setActiveScope(uniqueId, to);

        } catch (final RuntimeException exception) {
            try {
                previous.apply(player);

            } catch (final RuntimeException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't switch the inventory of %s from %s to %s", player.getName(), from, to), exception);
            return;
        }
        registry.save(uniqueId);
    }

    private boolean ensureLoaded(@NotNull final Player player, @NotNull final WorldUserInventoryRegistry registry) {
        if (registry.isLoaded(player.getUniqueId())) {
            return true;
        }

        try {
            registry.load(player.getUniqueId());
            return true;

        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, String.format("Can't load the inventories of %s, the inventory is left untouched", player.getName()), exception);
            return false;
        }
    }

}
