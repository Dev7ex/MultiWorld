package com.dev7ex.multiworld.api.world.group;

import com.dev7ex.multiworld.api.module.WorldModule;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * Represents a registry responsible for managing world groups
 * within the runtime environment of MultiWorld.
 *
 * <p>The registry provides centralized registration, unregistration,
 * retrieval and validation of world group instances.</p>
 *
 * <p>Persistence and lifecycle operations are handled separately by
 * {@link WorldGroupRepository} and {@link WorldGroupManager}.</p>
 *
 * @author Dev7ex
 * @since 09.07.2025
 */
public interface WorldGroupRegistry extends WorldModule {

    /**
     * Registers the specified world group.
     *
     * @param group the world group to register
     */
    void register(@NotNull final WorldGroup group);

    /**
     * Unregisters the specified world group.
     *
     * @param group the world group to unregister
     */
    void unregister(@NotNull final WorldGroup group);

    /**
     * Unregisters the world group associated with the specified identifier.
     *
     * @param id the world group identifier
     */
    void unregister(final int id);

    /**
     * Unregisters all currently registered world groups.
     *
     * <p>This operation does not remove their persistent representations.</p>
     */
    void unregisterAll();

    /**
     * Finds the world group associated with the specified identifier.
     *
     * @param id the world group identifier
     * @return the matching world group or an empty optional
     */
    @NotNull
    Optional<WorldGroup> find(final int id);

    /**
     * Finds the world group associated with the specified name.
     *
     * @param groupName the internal world group name
     * @return the matching world group or an empty optional
     */
    @NotNull
    Optional<WorldGroup> find(@NotNull final String groupName);

    /**
     * Returns the default world group used by the MultiWorld system.
     *
     * @return the default world group
     */
    @NotNull
    WorldGroup getDefaultGroup();

    /**
     * Returns a snapshot of all currently registered world groups.
     *
     * @return the registered world groups
     */
    @NotNull
    List<WorldGroup> getGroups();

    /**
     * Unregisters the world group associated with the specified name.
     *
     * <p>If no matching world group is registered, this method has no effect.</p>
     *
     * @param groupName the internal world group name
     */
    default void unregister(@NotNull final String groupName) {
        this.find(groupName).ifPresent(this::unregister);
    }

    /**
     * Tests whether a world group with the specified identifier is registered.
     *
     * @param id the world group identifier
     * @return {@code true} if the world group is registered
     */
    default boolean isRegistered(final int id) {
        return this.find(id).isPresent();
    }

    /**
     * Tests whether a world group with the specified name is registered.
     *
     * @param groupName the internal world group name
     * @return {@code true} if the world group is registered
     */
    default boolean isRegistered(@NotNull final String groupName) {
        return this.find(groupName).isPresent();
    }

    /**
     * Tests whether a world group with the identifier of the specified
     * group is registered.
     *
     * @param group the world group to test
     * @return {@code true} if its identifier is registered
     */
    default boolean isRegistered(@NotNull final WorldGroup group) {
        return this.isRegistered(group.getId());
    }

    /**
     * Tests whether the specified identifier belongs to the default
     * world group.
     *
     * @param id the world group identifier
     * @return {@code true} if the identifier belongs to the default group
     */
    default boolean isDefaultGroup(final int id) {
        return this.getDefaultGroup().getId() == id;
    }

    /**
     * Tests whether the specified world group represents the default group.
     *
     * @param group the world group to test
     * @return {@code true} if the world group is the default group
     */
    default boolean isDefaultGroup(@NotNull final WorldGroup group) {
        return this.isDefaultGroup(group.getId());
    }

    /**
     * Returns the world group associated with the specified identifier
     * or the default world group if no matching group is registered.
     *
     * @param id the world group identifier
     * @return the matching world group or the default world group
     */
    @NotNull
    default WorldGroup findOrDefault(final int id) {
        return this.find(id).orElseGet(this::getDefaultGroup);
    }

    /**
     * Returns the world group associated with the specified name
     * or the default world group if no matching group is registered.
     *
     * @param groupName the internal world group name
     * @return the matching world group or the default world group
     */
    @NotNull
    default WorldGroup findOrDefault(@NotNull final String groupName) {
        return this.find(groupName).orElseGet(this::getDefaultGroup);
    }

    /**
     * Returns the world group associated with the specified identifier.
     *
     * @param id the world group identifier
     * @return the registered world group
     * @throws NoSuchElementException if no matching world group is registered
     */
    @NotNull
    default WorldGroup require(final int id) {
        return this.find(id).orElseThrow(() -> new NoSuchElementException(
                "World group with ID " + id + " is not registered"));
    }

    /**
     * Returns the world group associated with the specified name.
     *
     * @param groupName the internal world group name
     * @return the registered world group
     * @throws NoSuchElementException if no matching world group is registered
     */
    @NotNull
    default WorldGroup require(@NotNull final String groupName) {
        return this.find(groupName).orElseThrow(() -> new NoSuchElementException(
                "World group '" + groupName + "' is not registered"));
    }

    /**
     * Returns all registered world groups sorted according to the
     * specified comparator.
     *
     * <p>The returned list is unmodifiable. Sorting does not affect
     * the internal ordering of the registry.</p>
     *
     * @param comparator the comparator defining the ordering of world groups
     * @return a sorted, unmodifiable list of registered world groups
     */
    @NotNull
    default List<WorldGroup> getGroups(@NotNull final Comparator<? super WorldGroup> comparator) {
        return this.getGroups().stream()
                .sorted(comparator)
                .toList();
    }

    /**
     * Returns the number of currently registered world groups.
     *
     * @return the number of registered world groups
     */
    default int size() {
        return this.getGroups().size();
    }

    /**
     * Tests whether this registry contains any registered world groups.
     *
     * @return {@code true} if no world groups are registered
     */
    default boolean isEmpty() {
        return this.size() == 0;
    }

}