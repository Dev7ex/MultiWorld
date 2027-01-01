package com.dev7ex.multiworld.api.user.inventory;

import com.dev7ex.multiworld.api.module.WorldModule;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Holds the stored inventories of all users whose data is currently loaded.
 *
 * <p>Only inactive scopes contain meaningful data. The inventory of the
 * active scope is the live inventory of the player.</p>
 *
 * @author Dev7ex
 * @since 17.11.2026
 */
public interface WorldUserInventoryRegistry extends WorldModule {

    /**
     * Reads the stored data of the given user into memory.
     *
     * <p>Blocks while reading, so it must not be called from a server tick thread if avoidable.</p>
     *
     * @param uniqueId the unique id of the user
     */
    void load(@NotNull final UUID uniqueId);

    /** Starts reading inventory data before the player joins. */
    default void preload(@NotNull final UUID uniqueId) {
        // Optional optimization for storage implementations.
    }

    void unload(@NotNull final UUID uniqueId);

    boolean isLoaded(@NotNull final UUID uniqueId);

    @NotNull
    CompletableFuture<Void> save(@NotNull final UUID uniqueId);

    /** Durably records both snapshots before changing the live player. */
    void beginSwitch(@NotNull final WorldUserInventory previous, @NotNull final WorldUserInventory next);

    /** Commits the active scope after the live player data has been saved. */
    void completeSwitch(@NotNull final UUID uniqueId);

    boolean isSwitchPending(@NotNull final UUID uniqueId);

    void register(@NotNull final WorldUserInventory inventory);

    void unregister(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope);

    @NotNull
    Optional<WorldUserInventory> find(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope);

    @NotNull
    Optional<WorldUserInventoryScope> findActiveScope(@NotNull final UUID uniqueId);

    void setActiveScope(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope);

}
