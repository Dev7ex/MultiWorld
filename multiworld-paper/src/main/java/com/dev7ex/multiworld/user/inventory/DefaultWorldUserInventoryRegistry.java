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
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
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
    private static final long PRELOAD_EXPIRY = TimeUnit.SECONDS.toNanos(60);
    private static final int MAX_PRELOADS = 256;
    private final Map<UUID, PreparedInventory> prepared = new ConcurrentHashMap<>();
    private volatile JsonWorldUserInventoryStorage storage;

    public DefaultWorldUserInventoryRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {
        this.storage = new JsonWorldUserInventoryStorage(
                new File(super.getMultiWorldApi().getDataFolder(), DefaultWorldUserInventoryRegistry.DIRECTORY_NAME),
                Objects.requireNonNull(super.getMultiWorldApi().getUserInventoryFactory(),
                        "World user inventory factory has not been registered")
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
        this.prepared.clear();
        this.users.clear();
    }

    @Override
    public void load(@NotNull final UUID uniqueId) {
        if (this.users.containsKey(uniqueId)) {
            return;
        }
        final PreparedInventory preload = this.prepared.remove(uniqueId);
        final CompletableFuture<JsonWorldUserInventoryStorage.Snapshot> future =
                preload != null && System.nanoTime() - preload.createdAt() < PRELOAD_EXPIRY
                        ? preload.future() : this.readAsync(uniqueId);
        final JsonWorldUserInventoryStorage.Snapshot snapshot;
        try {
            snapshot = future.get(5L, TimeUnit.SECONDS);
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Inventory read interrupted: " + uniqueId, exception);
        } catch (final ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Can't read the inventories of " + uniqueId, exception);
        }
        final UserInventories user = new UserInventories(snapshot.getActiveScope());

        user.getInventories().putAll(snapshot.getInventories());
        this.users.putIfAbsent(uniqueId, user);
    }

    @Override
    public synchronized void preload(@NotNull final UUID uniqueId) {
        final long now = System.nanoTime();
        this.prepared.entrySet().removeIf(entry -> now - entry.getValue().createdAt() >= PRELOAD_EXPIRY);
        if (!this.isLoaded(uniqueId) && this.prepared.size() < MAX_PRELOADS) {
            this.prepared.computeIfAbsent(uniqueId, id -> new PreparedInventory(now, this.readAsync(id)));
        }
    }

    private CompletableFuture<JsonWorldUserInventoryStorage.Snapshot> readAsync(@NotNull final UUID uniqueId) {
        final CompletableFuture<JsonWorldUserInventoryStorage.Snapshot> future = new CompletableFuture<>();
        this.execute(() -> {
            try {
                future.complete(this.storage.read(uniqueId));
            } catch (final IOException | RuntimeException exception) {
                future.completeExceptionally(exception);
            }
        });
        return future;
    }

    private record PreparedInventory(long createdAt,
                                     CompletableFuture<JsonWorldUserInventoryStorage.Snapshot> future) {
    }

    @Override
    public void unload(@NotNull final UUID uniqueId) {
        this.prepared.remove(uniqueId);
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
        synchronized (user) {
            final WorldUserInventoryScope activeScope = user.getActiveScope();
            final WorldUserInventoryScope pendingScope = user.getPendingScope();
            final List<WorldUserInventory> inventories = List.copyOf(user.getInventories().values());
            final CompletableFuture<Void> future = new CompletableFuture<>();

            // Enqueue while holding the same lock as mutations to preserve write order.
            this.execute(() -> {
                try {
                    this.storage.write(uniqueId, activeScope, pendingScope, inventories);
                    future.complete(null);

                } catch (final IOException | RuntimeException exception) {
                    super.getMultiWorldApi().getLogger().log(Level.SEVERE,
                            String.format("Can't save the inventories of %s", uniqueId), exception);
                    future.completeExceptionally(exception);
                }
            });
            return future;
        }
    }

    @Override
    public void beginSwitch(@NotNull final WorldUserInventory previous, @NotNull final WorldUserInventory next) {
        final UUID uniqueId = previous.getUniqueId();
        final UserInventories user = this.getUser(uniqueId);

        synchronized (user) {
            if (user.getPendingScope() != null || !uniqueId.equals(next.getUniqueId())
                    || !previous.getScope().equals(java.util.Objects.requireNonNullElse(
                            user.getActiveScope(), WorldUserInventoryScope.GLOBAL))
                    || previous.getScope().equals(next.getScope())) {
                throw new IllegalStateException("Invalid inventory transfer");
            }
            user.setActiveScope(previous.getScope());
            user.getInventories().put(previous.getScope(), previous);
            user.getInventories().put(next.getScope(), next);
            user.setPendingScope(next.getScope());
            this.save(uniqueId).join();
        }
    }

    @Override
    public void completeSwitch(@NotNull final UUID uniqueId) {
        final UserInventories user = this.getUser(uniqueId);
        synchronized (user) {
            final WorldUserInventoryScope pending = user.getPendingScope();
            if (pending == null) {
                throw new IllegalStateException("No pending inventory transfer");
            }
            final WorldUserInventoryScope previous = user.getActiveScope();
            user.setActiveScope(pending);
            user.setPendingScope(null);
            try {
                this.save(uniqueId).join();
            } catch (final RuntimeException exception) {
                user.setActiveScope(previous);
                user.setPendingScope(pending);
                throw exception;
            }
        }
    }

    @Override
    public boolean isSwitchPending(@NotNull final UUID uniqueId) {
        final UserInventories user = this.users.get(uniqueId);
        return user != null && user.getPendingScope() != null;
    }

    @Override
    public void register(@NotNull final WorldUserInventory inventory) {
        final UserInventories user = this.getUser(inventory.getUniqueId());
        synchronized (user) {
            this.ensureIdle(user);
            user.getInventories().put(inventory.getScope(), inventory);
        }
    }

    @Override
    public void unregister(@NotNull final UUID uniqueId, @NotNull final WorldUserInventoryScope scope) {
        final UserInventories user = this.users.get(uniqueId);

        if (user != null) {
            synchronized (user) {
                this.ensureIdle(user);
                user.getInventories().remove(scope);
            }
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
        final UserInventories user = this.getUser(uniqueId);
        synchronized (user) {
            this.ensureIdle(user);
            user.setActiveScope(scope);
        }
    }

    private void ensureIdle(@NotNull final UserInventories user) {
        if (user.getPendingScope() != null) {
            throw new IllegalStateException("Inventory transfer is pending");
        }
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
            throw new IllegalStateException("Inventory storage executor unavailable", exception);
        }
    }

    @Getter(AccessLevel.PRIVATE)
    private static final class UserInventories {

        private final Map<WorldUserInventoryScope, WorldUserInventory> inventories = new ConcurrentHashMap<>();

        @Setter(AccessLevel.PRIVATE)
        @Nullable
        private volatile WorldUserInventoryScope activeScope;

        @Setter(AccessLevel.PRIVATE)
        @Nullable
        private volatile WorldUserInventoryScope pendingScope;

        private UserInventories(@Nullable final WorldUserInventoryScope activeScope) {
            this.activeScope = activeScope;
        }

    }

}
