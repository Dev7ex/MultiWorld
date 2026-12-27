package com.dev7ex.multiworld.api.world.group;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Represents a storage-independent repository responsible for
 * the persistent management of world groups.
 *
 * <p>All persistence operations are performed asynchronously.
 * Implementations may use different storage technologies without
 * exposing their underlying persistence mechanisms.</p>
 *
 * <p>Hierarchical relationships are persisted through the parent
 * identifier associated with each world group.</p>
 *
 * <p>Persistence failures must be reported through exceptional
 * completion of the corresponding {@link CompletableFuture}.</p>
 *
 * @author Dev7ex
 * @since 09.07.2025
 */
public interface WorldGroupRepository {

    /**
     * Inserts the specified world group into persistent storage.
     *
     * <p>The operation completes successfully only after the group has
     * been persisted. Existing groups must not be overwritten.</p>
     *
     * @param group the world group to insert
     * @return a future representing the insertion operation
     */
    @NotNull
    CompletableFuture<Void> insert(@NotNull final WorldGroup group);

    /**
     * Deletes the world group associated with the specified identifier.
     *
     * <p>This operation does not recursively delete any subgroups.
     * Hierarchical validation is handled by the world group manager.</p>
     *
     * @param id the world group identifier
     * @return a future representing the deletion operation
     */
    @NotNull
    CompletableFuture<Void> delete(final int id);

    /**
     * Deletes all world groups from persistent storage.
     *
     * @return a future representing the deletion operation
     */
    @NotNull
    CompletableFuture<Void> deleteAll();

    /**
     * Updates the persistent representation of the specified world group.
     *
     * <p>All mutable properties, including the parent identifier,
     * are included in the update operation.</p>
     *
     * <p>If the group does not exist, the operation must complete
     * exceptionally rather than silently succeeding.</p>
     *
     * @param group the world group to update
     * @return a future representing the update operation
     */
    @NotNull
    CompletableFuture<Void> update(@NotNull final WorldGroup group);

    /**
     * Finds the persisted world group associated with the specified identifier.
     *
     * @param id the world group identifier
     * @return a future containing the matching group or an empty optional
     */
    @NotNull
    CompletableFuture<Optional<WorldGroup>> find(final int id);

    /**
     * Returns all persisted world groups.
     *
     * <p>The returned map contains both root groups and subgroups,
     * indexed by their unique numeric identifiers.</p>
     *
     * @return a future containing the persisted world groups
     */
    @NotNull
    CompletableFuture<Map<Integer, WorldGroup>> findAll();

    /**
     * Deletes the specified world group from persistent storage.
     *
     * @param group the world group to delete
     * @return a future representing the deletion operation
     */
    @NotNull
    default CompletableFuture<Void> delete(@NotNull final WorldGroup group) {
        return this.delete(group.getId());
    }

    /**
     * Tests whether a world group with the specified identifier exists
     * in persistent storage.
     *
     * @param id the world group identifier
     * @return a future containing whether the world group exists
     */
    @NotNull
    default CompletableFuture<Boolean> exists(final int id) {
        return this.find(id).thenApply(Optional::isPresent);
    }

    /**
     * Tests whether the specified world group exists in persistent storage.
     *
     * @param group the world group to test
     * @return a future containing whether the world group exists
     */
    @NotNull
    default CompletableFuture<Boolean> exists(@NotNull final WorldGroup group) {
        return this.exists(group.getId());
    }

    /**
     * Returns all persisted world groups associated with the specified
     * parent identifier.
     *
     * <p>A {@code null} parent identifier returns all root groups.
     * Only direct subgroups are included.</p>
     *
     * <p>Implementations may override this method to provide
     * storage-specific query optimizations.</p>
     *
     * @param parentId the parent group identifier, or {@code null}
     * @return a future containing the matching world groups
     */
    @NotNull
    default CompletableFuture<Map<Integer, WorldGroup>> findAllByParentId(@Nullable final Integer parentId) {
        return this.findAll().thenApply(groups -> groups.entrySet().stream()
                .filter(entry -> Objects.equals(entry.getValue().getParentId(), parentId))
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue)));
    }

}