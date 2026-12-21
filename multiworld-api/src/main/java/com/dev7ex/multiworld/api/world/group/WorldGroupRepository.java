package com.dev7ex.multiworld.api.world.group;

import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Represents a storage-independent repository responsible for
 * the persistent management of world groups.
 *
 * <p>All persistence operations are performed asynchronously.
 * Implementations may use different storage technologies without
 * exposing their underlying persistence mechanisms.</p>
 *
 * @author Dev7ex
 * @since 09.07.2025
 */
public interface WorldGroupRepository {

    @NotNull
    CompletableFuture<Void> insert(@NotNull final WorldGroup group);

    @NotNull
    CompletableFuture<Void> delete(final int id);

    @NotNull
    CompletableFuture<Void> deleteAll();

    @NotNull
    CompletableFuture<Void> update(@NotNull final WorldGroup group);

    @NotNull
    CompletableFuture<Optional<WorldGroup>> find(final int id);

    @NotNull
    CompletableFuture<Map<Integer, WorldGroup>> findAll();

    @NotNull
    default CompletableFuture<Void> delete(@NotNull final WorldGroup group) {
        return this.delete(group.getId());
    }

    @NotNull
    default CompletableFuture<Boolean> exists(final int id) {
        return this.find(id).thenApply(Optional::isPresent);
    }

    @NotNull
    default CompletableFuture<Boolean> exists(@NotNull final WorldGroup group) {
        return this.exists(group.getId());
    }

}