package com.dev7ex.multiworld.world.flag;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.util.OperationResult;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldProperty;
import com.dev7ex.multiworld.api.world.flag.BuiltinWorldFlags;
import com.dev7ex.multiworld.api.world.flag.RuntimeWorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlagManager;
import com.dev7ex.multiworld.api.world.flag.WorldFlagResolver;
import com.dev7ex.multiworld.api.world.flag.WorldFlagValue;
import com.dev7ex.multiworld.api.world.flag.WorldFlags;
import com.dev7ex.multiworld.api.world.flag.profile.WorldFlagProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import com.dev7ex.multiworld.api.world.flag.operation.WorldFlagOperation;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.event.world.flag.WorldFlagChangeEvent;
import com.dev7ex.multiworld.world.group.repository.JsonWorldGroupRepository;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.jetbrains.annotations.Nullable;
import java.util.HashSet;
import java.util.Set;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.logging.Level;

/**
 * Central validation, persistence and activation of world flags.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public final class DefaultWorldFlagManager implements WorldFlagManager {

    private final MultiWorldApi multiWorldApi;
    private final WorldFlagResolver resolver;
    private final WorldFlagProfileStore profiles;
    private final Set<NamespacedKey> configuredModes = new HashSet<>();
    private boolean modifying;

    public DefaultWorldFlagManager(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
        this.resolver = new WorldFlagResolver(id -> this.multiWorldApi.getGroupRegistry().find(id),
                () -> this.multiWorldApi.getConfiguration().getFlagDefaults());
        this.profiles = new WorldFlagProfileStore(multiWorldApi);
        this.profiles.reload();
    }

    @Override
    @NotNull
    public <T> Optional<WorldFlagValue<T>> resolveConfigured(@NotNull final WorldContext context,
                                                              @NotNull final WorldFlag<T> flag) {
        return this.resolver.resolve(context, flag);
    }

    @Override
    @NotNull
    public <T> WorldFlagValue<T> getValue(@NotNull final WorldContext context, @NotNull final WorldFlag<T> flag) {
        this.checkThread();
        final boolean supported = this.supported(flag);
        final Optional<WorldFlagValue<T>> override = this.resolveConfigured(context, flag);
        if (override.isPresent()) {
            final WorldFlagValue<T> resolved = override.get();
            return new WorldFlagValue<>(resolved.value(), resolved.source(), supported);
        }
        final World world = context.getWorld();
        final Optional<RuntimeWorldFlag<T>> runtime = flag.getRuntime();
        if (world != null && supported && runtime.isPresent()) {
            return new WorldFlagValue<>(runtime.get().read(world), WorldFlagValue.Source.WORLD, true);
        }
        return new WorldFlagValue<>(flag.getDefaultValue(), WorldFlagValue.Source.DEFAULT, supported);
    }

    @Override
    @NotNull
    public <T> OperationResult<WorldFlagValue<T>, WorldFlagOperation> set(@NotNull final WorldContext context,
                                                                           @NotNull final WorldFlag<T> flag,
                                                                           @NotNull final T value) {
        this.checkThread();
        final WorldFlags overrides;
        try {
            overrides = WorldFlags.EMPTY.with(flag, value);
        } catch (final IllegalArgumentException | ClassCastException exception) {
            return OperationResult.failure(WorldFlagOperation.INVALID_VALUE);
        }
        // The batch path is the single source of truth for setting values.
        if (this.multiWorldApi.getFlagRegistry().find(flag.getKey()).orElse(null) != flag) {
            return OperationResult.failure(WorldFlagOperation.FLAG_NOT_REGISTERED);
        }
        final OperationResult<WorldFlags, WorldFlagOperation> result = this.modify(context, overrides);
        if (result.isFailure()) {
            return OperationResult.failure(result.getFailure());
        }
        return OperationResult.success(new WorldFlagValue<>(value, WorldFlagValue.Source.OVERRIDE, true));
    }

    @Override
    @NotNull
    public <T> OperationResult<WorldFlagValue<T>, WorldFlagOperation> reset(@NotNull final WorldContext context,
                                                                             @NotNull final WorldFlag<T> flag) {
        this.checkThread();
        final WorldFlagOperation availability = this.validate(context, flag);
        if (availability != null) return OperationResult.failure(availability);
        if (!context.getFlags().contains(flag)) return OperationResult.success(this.getValue(context, flag));

        if (!this.fireChange(context, null, flag, null)) {
            return OperationResult.failure(WorldFlagOperation.CANCELLED);
        }
        final WorldFlagOperation revalidation = this.validate(context, flag);
        if (revalidation != null) {
            return OperationResult.failure(revalidation);
        }
        final WorldFlags updated = context.getFlags().without(flag);
        final World world = context.getWorld();
        final RuntimeWorldFlag<T> runtime = flag.getRuntime().orElse(null);
        T previous = null;
        if (world != null && runtime != null && this.supported(flag)) {
            try {
                final Optional<WorldFlagValue<T>> inherited = this.resolver.resolve(context.getGroupId(), flag);
                if (inherited.isPresent()) {
                    previous = runtime.read(world);
                    runtime.apply(world, inherited.get().value());
                }
            } catch (final RuntimeException exception) {
                this.rollback(world, runtime, previous, exception);
                return OperationResult.failure(WorldFlagOperation.APPLY_FAILURE);
            }
        }
        try {
            this.persist(context, updated);
        } catch (final RuntimeException exception) {
            if (world != null && runtime != null) {
                this.rollback(world, runtime, previous, exception);
            }
            this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot reset flag " + flag.getKey(), exception);
            return OperationResult.failure(WorldFlagOperation.STORAGE_FAILURE);
        }
        if (flag.getKey().equals(BuiltinWorldFlags.INVENTORY.getKey())) {
            this.multiWorldApi.getUserInventoryManager().synchronizeAll();
        }
        this.refreshPlayers(context, flag, true);
        return OperationResult.success(this.getValue(context, flag));
    }

    @Override
    public void applyStored(@NotNull final WorldContext context, @NotNull final World world) {
        this.checkThread();
        for (final WorldFlag<?> flag : this.multiWorldApi.getFlagRegistry().getFlags()) {
            this.applyStored(context, world, flag);
        }
        this.updateGameMode(context);
    }

    private <T> void applyStored(final WorldContext context, final World world, final WorldFlag<T> flag) {
        try {
            final Optional<WorldFlagValue<T>> resolved = this.resolveConfigured(context, flag);
            if (resolved.isEmpty()) {
                return;
            }
            final T value = resolved.get().value();
            if (!this.supported(flag)) {
                this.multiWorldApi.getLogger().warning(() -> "Stored flag " + flag.getKey() + " is unsupported on this platform: " + context.getKey());
                return;
            }
            flag.getRuntime().ifPresent(runtime -> runtime.apply(world, value));
        } catch (final RuntimeException exception) {
            // One invalid override must not suppress all other flags.
            this.multiWorldApi.getLogger().log(Level.WARNING, "Invalid or failed flag " + flag.getKey() + " for " + context.getKey(), exception);
        }
    }


    @Override
    @NotNull
    public <T> WorldFlagValue<T> getGroupValue(final int groupId, @NotNull final WorldFlag<T> flag) {
        return this.resolver.resolve(groupId, flag)
                .map(value -> new WorldFlagValue<>(value.value(), value.source(), this.supported(flag)))
                .orElseGet(() -> new WorldFlagValue<>(flag.getDefaultValue(), WorldFlagValue.Source.DEFAULT, this.supported(flag)));
    }

    @Override
    @NotNull
    public <T> OperationResult<WorldFlagValue<T>, WorldFlagOperation> setGroupFlag(final int groupId,
            @NotNull final WorldFlag<T> flag, @NotNull final T value) {
        return this.changeGroup(groupId, flag, value);
    }

    @Override
    @NotNull
    public <T> OperationResult<WorldFlagValue<T>, WorldFlagOperation> resetGroupFlag(final int groupId,
            @NotNull final WorldFlag<T> flag) {
        return this.changeGroup(groupId, flag, null);
    }

    @NotNull
    private <T> OperationResult<WorldFlagValue<T>, WorldFlagOperation> changeGroup(final int groupId,
            @NotNull final WorldFlag<T> flag, @Nullable final T value) {
        this.checkThread();
        final WorldGroup group = this.multiWorldApi.getGroupRegistry().find(groupId).orElse(null);
        if (group == null) {
            return OperationResult.failure(WorldFlagOperation.GROUP_NOT_FOUND);
        }
        if (this.multiWorldApi.getFlagRegistry().find(flag.getKey()).orElse(null) != flag) {
            return OperationResult.failure(WorldFlagOperation.FLAG_NOT_REGISTERED);
        }
        if (this.modifying || this.multiWorldApi.getWorldRegistry().getWorlds().stream()
                .anyMatch(context -> this.multiWorldApi.getBackupRegistry().isLocked(context))) {
            return OperationResult.failure(WorldFlagOperation.WORLD_BUSY);
        }
        if (!(this.multiWorldApi.getGroupRepository() instanceof JsonWorldGroupRepository) || (value != null && !this.supported(flag))) {
            return OperationResult.failure(WorldFlagOperation.UNSUPPORTED);
        }
        final WorldFlags updated;
        try {
            updated = value == null ? group.getFlags().without(flag) : group.getFlags().with(flag, value);
        } catch (final IllegalArgumentException | ClassCastException exception) {
            return OperationResult.failure(WorldFlagOperation.INVALID_VALUE);
        }
        if (!this.fireChange(null, group, flag, value)) {
            return OperationResult.failure(WorldFlagOperation.CANCELLED);
        }
        if (this.multiWorldApi.getGroupRegistry().find(groupId).orElse(null) != group) {
            return OperationResult.failure(WorldFlagOperation.GROUP_NOT_FOUND);
        }
        if (this.multiWorldApi.getFlagRegistry().find(flag.getKey()).orElse(null) != flag) {
            return OperationResult.failure(WorldFlagOperation.FLAG_NOT_REGISTERED);
        }
        final WorldGroup copy = this.multiWorldApi.getGroupFactory().builder(group).flags(updated).build();
        try {
            this.multiWorldApi.getGroupRepository().update(copy).join();
            group.setFlags(updated);
        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot persist group flags for " + groupId, exception);
            return OperationResult.failure(WorldFlagOperation.STORAGE_FAILURE);
        }
        this.refreshGroups();
        return OperationResult.success(this.getGroupValue(groupId, flag));
    }

    private <T> boolean fireChange(@Nullable final WorldContext context, @Nullable final WorldGroup group,
                                  @NotNull final WorldFlag<T> flag, @Nullable final T value) {
        final WorldFlagChangeEvent<T> event = new WorldFlagChangeEvent<>(context, group, flag, value);
        this.modifying = true;
        try {
            Bukkit.getPluginManager().callEvent(event);
            return !event.isCancelled();
        } finally {
            this.modifying = false;
        }
    }

    @Override
    public void refreshGroups() {
        this.multiWorldApi.getScheduler().runGlobal(() -> {
            this.multiWorldApi.getUserInventoryManager().synchronizeAll();
            final List<WorldContext> contexts = this.multiWorldApi.getWorldRegistry().getWorlds();
            this.configuredModes.retainAll(contexts.stream().map(WorldContext::getKey).collect(java.util.stream.Collectors.toSet()));
            for (final WorldContext context : contexts) {
                final World world = context.getWorld();
                if (world != null && !this.multiWorldApi.getBackupRegistry().isLocked(context)) {
                    this.applyStored(context, world);
                }
            }
        });
    }

    private void updateGameMode(@NotNull final WorldContext context) {
        try {
            final boolean configured = this.resolveConfigured(context, BuiltinWorldFlags.GAME_MODE).isPresent();
            final boolean previouslyConfigured = this.configuredModes.contains(context.getKey());
            if (configured || previouslyConfigured) {
                this.refreshPlayers(context, BuiltinWorldFlags.GAME_MODE, previouslyConfigured && !configured);
            }
        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot refresh game mode for " + context.getKey(), exception);
        }
    }

    @Override
    public void reloadProfiles() {
        this.profiles.reload();
    }

    @Override
    @NotNull
    public List<String> getProfileNames() {
        return this.profiles.getNames();
    }

    @Override
    @NotNull
    public Optional<WorldFlagProfile> findProfile(@NotNull final String name) {
        return this.profiles.find(name);
    }

    @Override
    @NotNull
    public OperationResult<WorldFlags, WorldFlagOperation> modify(@NotNull final WorldContext context,
                                                                   @NotNull final WorldFlags overrides) {
        this.checkThread();
        if (this.multiWorldApi.getWorldRegistry().find(context.getKey()).orElse(null) != context) {
            return OperationResult.failure(WorldFlagOperation.WORLD_NOT_FOUND);
        }
        final WorldFlags original = context.getFlags();
        if (this.modifying || this.multiWorldApi.getBackupRegistry().isLocked(context)) {
            return OperationResult.failure(WorldFlagOperation.WORLD_BUSY);
        }
        if (overrides.values().isEmpty()) {
            return OperationResult.success(original);
        }
        final List<Change<?>> changes = new ArrayList<>();
        final Map<NamespacedKey, String> merged = new HashMap<>(original.values());
        for (final var entry : overrides.values().entrySet().stream()
                .sorted(java.util.Comparator.comparing(entry -> entry.getKey().toString())).toList()) {
            final WorldFlag<?> flag = this.multiWorldApi.getFlagRegistry().find(entry.getKey()).orElse(null);
            if (flag == null) {
                return OperationResult.failure(WorldFlagOperation.FLAG_NOT_REGISTERED);
            }
            final WorldFlagOperation failure = this.validate(context, flag);
            if (failure != null) {
                return OperationResult.failure(failure);
            }
            if (!this.supported(flag)) {
                return OperationResult.failure(WorldFlagOperation.UNSUPPORTED);
            }
            try {
                final Change<?> change = this.prepare(flag, entry.getValue());
                changes.add(change);
                merged.put(entry.getKey(), change.encoded());
            } catch (final IllegalArgumentException | ClassCastException exception) {
                return OperationResult.failure(WorldFlagOperation.INVALID_VALUE);
            }
        }
        for (final Change<?> change : changes) {
            if (!this.fireBatchChange(context, change)) {
                return OperationResult.failure(WorldFlagOperation.CANCELLED);
            }
        }
        if (!context.getFlags().equals(original)) {
            return OperationResult.failure(WorldFlagOperation.WORLD_BUSY);
        }
        for (final Change<?> change : changes) {
            final WorldFlagOperation failure = this.validate(context, change.flag());
            if (failure != null) {
                return OperationResult.failure(failure);
            }
        }
        final World world = context.getWorld();
        final List<Runnable> rollbacks = new ArrayList<>();
        if (world != null) {
            try {
                for (final Change<?> change : changes) {
                    this.applyChange(world, change, rollbacks);
                }
            } catch (final RuntimeException exception) {
                this.rollbackChanges(rollbacks, exception);
                this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot apply flag batch", exception);
                return OperationResult.failure(WorldFlagOperation.APPLY_FAILURE);
            }
        }
        final WorldFlags updated = new WorldFlags(merged);
        try {
            this.persist(context, updated);
        } catch (final RuntimeException exception) {
            this.rollbackChanges(rollbacks, exception);
            this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot persist flag batch", exception);
            return OperationResult.failure(WorldFlagOperation.STORAGE_FAILURE);
        }
        if (overrides.contains(BuiltinWorldFlags.INVENTORY)) {
            this.multiWorldApi.getUserInventoryManager().synchronizeAll();
        }
        if (overrides.contains(BuiltinWorldFlags.GAME_MODE)) {
            this.updateGameMode(context);
        }
        return OperationResult.success(updated);
    }

    private <T> Change<T> prepare(@NotNull final WorldFlag<T> flag, @NotNull final String input) {
        final T value = flag.deserialize(input);
        return new Change<>(flag, value, flag.serialize(value));
    }

    private <T> boolean fireBatchChange(@NotNull final WorldContext context, @NotNull final Change<T> change) {
        return this.fireChange(context, null, change.flag(), change.value());
    }

    private <T> void applyChange(@NotNull final World world, @NotNull final Change<T> change,
                                 @NotNull final List<Runnable> rollbacks) {
        change.flag().getRuntime().ifPresent(runtime -> {
            final T previous = runtime.read(world);
            rollbacks.add(() -> runtime.apply(world, previous));
            runtime.apply(world, change.value());
        });
    }

    private void rollbackChanges(@NotNull final List<Runnable> rollbacks, @NotNull final RuntimeException cause) {
        for (int index = rollbacks.size() - 1; index >= 0; index--) {
            try {
                rollbacks.get(index).run();
            } catch (final RuntimeException exception) {
                cause.addSuppressed(exception);
            }
        }
    }

    private record Change<T>(WorldFlag<T> flag, T value, String encoded) {
    }

    private void checkThread() {
        if (!this.multiWorldApi.getScheduler().isGlobalThread()) {
            throw new IllegalStateException("World flag manager requires the global server thread");
        }
    }

    private boolean supported(final WorldFlag<?> flag) {
        return !this.multiWorldApi.getScheduler().isRegionized()
                || flag.getRuntime().map(RuntimeWorldFlag::supportsRegionized).orElse(true);
    }

    private WorldFlagOperation validate(final WorldContext context, final WorldFlag<?> flag) {
        if (this.multiWorldApi.getWorldRegistry().find(context.getKey()).filter(current -> current == context).isEmpty()) {
            return WorldFlagOperation.WORLD_NOT_FOUND;
        }
        if (this.multiWorldApi.getFlagRegistry().find(flag.getKey()).filter(current -> current == flag).isEmpty()) {
            return WorldFlagOperation.FLAG_NOT_REGISTERED;
        }
        if (this.modifying || this.multiWorldApi.getBackupRegistry().isLocked(context)) return WorldFlagOperation.WORLD_BUSY;
        return null;
    }

    private void persist(final WorldContext context, final WorldFlags updated) {
        this.multiWorldApi.getWorldRepository().update(context, WorldProperty.FLAGS, updated);
        context.setFlags(updated);
    }

    private <T> void rollback(final World world, final RuntimeWorldFlag<T> runtime, final T previous, final RuntimeException cause) {
        if (previous == null) return;
        try {
            runtime.apply(world, previous);
        } catch (final RuntimeException exception) {
            cause.addSuppressed(exception);
        }
    }

    private void refreshPlayers(final WorldContext context, final WorldFlag<?> flag, final boolean reset) {
        if (!flag.getKey().equals(BuiltinWorldFlags.GAME_MODE.getKey())) {
            return;
        }
        try {
            if (this.resolveConfigured(context, BuiltinWorldFlags.GAME_MODE).isPresent()) {
                this.configuredModes.add(context.getKey());
            } else {
                this.configuredModes.remove(context.getKey());
            }
        } catch (final IllegalArgumentException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, "Invalid inherited game mode for " + context.getKey(), exception);
            return;
        }
        // Never mutate a player's state from the global region.
        for (final var user : this.multiWorldApi.getUserRegistry().getOnlineUsers()) {
            final var player = user.getEntity();
            if (player == null) continue;
            try {
                this.multiWorldApi.getScheduler().runOnEntity(player, () -> {
                    if (player.getWorld().getKey().equals(context.getKey())) {
                        this.multiWorldApi.getUserInventoryManager().synchronize(player, reset);
                    }
                });
            } catch (final RuntimeException exception) {
                this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot schedule game mode update for " + user.getName(), exception);
            }
        }
    }
}
