package com.dev7ex.multiworld.user.inventory;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.user.inventory.*;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.flag.BuiltinWorldFlags;
import com.dev7ex.multiworld.api.world.flag.WorldFlagValue;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.world.flag.WorldGameModePolicy;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Coordinates inventory transfers on the player's owning thread.
 *
 * @author Dev7ex
 * @since 26.12.2026
 */
public class DefaultWorldUserInventoryManager implements WorldUserInventoryManager {

    private final MultiWorldApi multiWorldApi;
    private final WorldUserInventoryFactory inventoryFactory;
    private final Set<UUID> switching = ConcurrentHashMap.newKeySet();

    public DefaultWorldUserInventoryManager(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
        this.inventoryFactory = Objects.requireNonNull(multiWorldApi.getUserInventoryFactory(),
                "World user inventory factory has not been registered");
    }

    @Override
    public boolean isSeparated(@NotNull final WorldContext context) {
        return !this.resolveScope(context).isGlobal();
    }

    @Override
    @NotNull
    public WorldUserInventoryScope resolveScope(@NotNull final WorldContext context) {
        final WorldUserInventoryMode mode = this.multiWorldApi.getFlagManager()
                .resolveConfigured(context, BuiltinWorldFlags.INVENTORY)
                .map(WorldFlagValue::value).orElse(BuiltinWorldFlags.INVENTORY.getDefaultValue());

        return switch (mode) {
            case GLOBAL -> WorldUserInventoryScope.GLOBAL;
            case WORLD -> WorldUserInventoryScope.of(context.getKey());
            case GROUP -> this.resolveGroupScope(context);
        };
    }

    @NotNull
    private WorldUserInventoryScope resolveGroupScope(@NotNull final WorldContext context) {
        final WorldGroup direct = this.multiWorldApi.getGroupRegistry().require(context.getGroupId());
        // A world-level GROUP override explicitly selects its own group.
        if (context.getFlags().contains(BuiltinWorldFlags.INVENTORY)) {
            return this.groupScope(direct);
        }
        // Inheriting GROUP from an ancestor shares that ancestor's slot.
        final Set<Integer> visited = new HashSet<>();
        WorldGroup group = direct;
        while (group != null && visited.add(group.getId())) {
            if (group.getFlags().contains(BuiltinWorldFlags.INVENTORY)) {
                return this.groupScope(group);
            }
            final Integer parentId = group.getParentId();
            group = parentId == null ? null : this.multiWorldApi.getGroupRegistry().find(parentId).orElse(null);
        }
        return this.groupScope(direct);
    }

    @NotNull
    private WorldUserInventoryScope groupScope(@NotNull final WorldGroup group) {
        return WorldUserInventoryScope.ofGroup(group.getId(), group.getRegistrationTimestamp());
    }

    @Override
    public void synchronize(@NotNull final Player player, final boolean restoreDefaultGameMode) {
        if (!this.multiWorldApi.getScheduler().isEntityThread(player)) {
            throw new IllegalStateException("Inventory synchronization requires the player's owning thread");
        }
        if (!player.isOnline() || player.isDead() || !this.switching.add(player.getUniqueId())) {
            return;
        }

        try {
            final WorldUserInventoryRegistry registry = this.multiWorldApi.getUserInventoryRegistry();
            final UUID uniqueId = player.getUniqueId();
            registry.load(uniqueId);
            if (registry.isSwitchPending(uniqueId)) {
                throw new IllegalStateException("Uncommitted inventory transfer");
            }

            final WorldUserInventoryScope target = this.multiWorldApi.getWorldRegistry().find(player.getWorld())
                    .map(this::resolveScope).orElse(WorldUserInventoryScope.GLOBAL);
            // Existing vanilla player data always starts in GLOBAL when no active marker exists.
            final WorldUserInventoryScope active = registry.findActiveScope(uniqueId)
                    .orElse(WorldUserInventoryScope.GLOBAL);

            if (active.equals(target)) {
                WorldGameModePolicy.apply(this.multiWorldApi, player, restoreDefaultGameMode);
                return;
            }

            this.switchScope(player, registry, active, target, restoreDefaultGameMode);

        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.SEVERE,
                    "Cannot safely synchronize player inventory " + player.getUniqueId(), exception);
            player.kick(this.multiWorldApi.getLocalizationManager().resolveComponent(player,
                    WorldLocalizationEntry.MESSAGE_USER_INVENTORY_SYNC_FAILED));

        } finally {
            this.switching.remove(player.getUniqueId());
        }
    }

    @Override
    public void synchronizeAll() {
        for (final var user : this.multiWorldApi.getUserRegistry().getOnlineUsers()) {
            final Player player = user.getEntity();
            if (player == null) {
                continue;
            }
            try {
                this.multiWorldApi.getScheduler().runOnEntity(player, () -> this.synchronize(player));
            } catch (final RuntimeException exception) {
                this.multiWorldApi.getLogger().log(Level.WARNING,
                        "Cannot schedule inventory synchronization for " + user.getName(), exception);
            }
        }
    }

    private void switchScope(@NotNull final Player player, @NotNull final WorldUserInventoryRegistry registry,
                             @NotNull final WorldUserInventoryScope from, @NotNull final WorldUserInventoryScope to,
                             final boolean restoreDefaultGameMode) {
        // Closing the old container prevents cursor items from bypassing the scope.
        player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
        final var cursor = player.getItemOnCursor();
        if (cursor != null && !cursor.getType().isAir()) {
            throw new IllegalStateException("Inventory cursor is not empty after closing the container");
        }

        final UUID uniqueId = player.getUniqueId();
        final WorldUserInventory live = this.inventoryFactory.create(player, from);
        final GameMode previousMarker = WorldGameModePolicy.remembered(this.multiWorldApi, player);
        final GameMode personal = WorldGameModePolicy.personal(this.multiWorldApi, player, restoreDefaultGameMode);
        final WorldUserInventory previous = this.withGameMode(live, personal);
        final WorldUserInventory next = registry.find(uniqueId, to)
                .orElseGet(() -> this.inventoryFactory.createEmpty(uniqueId, to));
        final var configured = WorldGameModePolicy.configured(this.multiWorldApi, player);
        final WorldUserInventory target = this.withGameMode(next, configured.orElse(next.getState().gameMode()));

        registry.beginSwitch(previous, next);

        try {
            // Persist only the personal mode. Apply the destination's effective mode once.
            target.apply(player);
            WorldGameModePolicy.remember(this.multiWorldApi, player,
                    configured.isPresent() ? next.getState().gameMode() : null);
            player.saveData();
        } catch (final RuntimeException exception) {
            // Keep the durable pending marker. No automatic replay can safely determine
            // whether the vanilla player data had already been saved before the failure.
            try {
                live.apply(player);
                WorldGameModePolicy.remember(this.multiWorldApi, player, previousMarker);
                player.saveData();
            } catch (final RuntimeException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw exception;
        }
        registry.completeSwitch(uniqueId);
    }

    @NotNull
    private WorldUserInventory withGameMode(@NotNull final WorldUserInventory inventory, @NotNull final GameMode gameMode) {
        return this.inventoryFactory.create(inventory.getUniqueId(), inventory.getScope(), inventory.getContents(),
                inventory.getEnderChestContents(), inventory.getState().withGameMode(gameMode));
    }

}
