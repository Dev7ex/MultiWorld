package com.dev7ex.multiworld.user.inventory;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryRegistry;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryScope;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.logging.Level;

/**
 * @author Dev7ex
 * @since 17.11.2026
 */
public class DefaultWorldUserInventoryRegistry extends DefaultWorldModule implements WorldUserInventoryRegistry {

    private static final String DIRECTORY_NAME = "inventory";

    private final Map<UUID, UserInventories> users = new ConcurrentHashMap<>();
    private volatile JsonWorldUserInventoryStorage storage;

    public DefaultWorldUserInventoryRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {
        this.storage = new JsonWorldUserInventoryStorage(
                new File(super.getMultiWorldApi().getDataFolder(), DefaultWorldUserInventoryRegistry.DIRECTORY_NAME),
                super.getMultiWorldApi().getUserInventoryFactory()
        );

        for (final Player player : Bukkit.getOnlinePlayers()) {
            try {
                this.load(player.getUniqueId());

            } catch (final RuntimeException exception) {
                super.getMultiWorldApi().getLogger().log(Level.WARNING, String.format("Can't load the inventories of %s", player.getName()), exception);
            }
        }
    }

    @Override
    public void onDisable() {
        this.users.clear();
    }

    @Override
    public void load(@NotNull final UUID uniqueId) {
        if (this.users.containsKey(uniqueId)) {
            return;
        }
        final CompletableFuture<JsonWorldUserInventoryStorage.Snapshot> future = new CompletableFuture<>();

        this.execute(() -> {
            try {
                future.complete(this.storage.read(uniqueId));

            } catch (final IOException | RuntimeException exception) {
                future.completeExceptionally(exception);
            }
        });
        final JsonWorldUserInventoryStorage.Snapshot snapshot;

        try {
            snapshot = future.join();

        } catch (final CompletionException exception) {
            throw new IllegalStateException(String.format("Can't read the inventories of %s", uniqueId), exception.getCause());
        }
        final UserInventories user = new UserInventories(snapshot.getActiveScope());

        user.getInventories().putAll(snapshot.getInventories());
        this.users.putIfAbsent(uniqueId, user);
    }

    @Override
    public void unload(@NotNull final UUID uniqueId) {
        this.users.remove(uniqueId);
    }

    @Override
    public boolean isLoaded(@NotNull final UUID uniqueId) {
        return this.users.containsKey(uniqueId);
    }

    @Override
    public @NotNull CompletableFuture<Void> save(@NotNull final UUID uniqueId) {
        final UserInventories user = this.users.get(uniqueId);

        if (user == null) {
            return CompletableFuture.completedFuture(null);
        }
        final WorldUserInventoryScope activeScope = user.getActiveScope();
        final List<WorldUserInventory> inventories = List.copyOf(user.getInventories().values());
        final CompletableFuture<Void> future = new CompletableFuture<>();

        this.execute(() -> {
            try {
                this.storage.write(uniqueId, activeScope, inventories);
                future.complete(null);

            } catch (final IOException | RuntimeException exception) {
                super.getMultiWorldApi().getLogger().log(Level.SEVERE, String.format("Can't save the inventories of %s", uniqueId), exception);
                future.completeExceptionally(exception);
            }
        });
        return future;
    }

    @Override
    public void register(@NotNull final WorldUserInventory inventory) {
        this.getUser(inventory.getUniqueId()).getInventories().put(inventory.getScope(), inventory);
    }

    @Override
    public void unregister(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope) {
        final UserInventories user = this.users.get(uniqueId);

        if (user != null) {
            user.getInventories().remove(scope);
        }
    }

    @Override
    public @NotNull Optional<WorldUserInventory> find(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope) {
        return Optional.ofNullable(this.users.get(uniqueId))
                .map(user -> user.getInventories().get(scope));
    }

    @Override
    public @NotNull Optional<WorldUserInventoryScope> findActiveScope(@NotNull final UUID uniqueId) {
        return Optional.ofNullable(this.users.get(uniqueId))
                .map(UserInventories::getActiveScope);
    }

    @Override
    public void setActiveScope(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope) {
        this.getUser(uniqueId).setActiveScope(scope);
    }

    @NotNull
    private UserInventories getUser(@NotNull final UUID uniqueId) {
        final UserInventories user = this.users.get(uniqueId);

        if (user == null) {
            throw new IllegalStateException(String.format("The inventories of %s are not loaded", uniqueId));
        }
        return user;
    }

    private void execute(@NotNull final Runnable task) {
        final Executor executor = super.getMultiWorldApi().getStorageManager().getExecutor();

        try {
            executor.execute(task);

        } catch (final RejectedExecutionException exception) {
            task.run();
        }
    }

    @Getter(AccessLevel.PRIVATE)
    private static final class UserInventories {

        private final Map<WorldUserInventoryScope, WorldUserInventory> inventories = new ConcurrentHashMap<>();

        @Setter(AccessLevel.PRIVATE)
        @Nullable
        private volatile WorldUserInventoryScope activeScope;

        private UserInventories(@Nullable final WorldUserInventoryScope activeScope) {
            this.activeScope = activeScope;
        }

    }

}
