package com.dev7ex.multiworld.api.world.group;

import com.dev7ex.multiworld.api.module.WorldModule;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * Represents a registry responsible for managing world groups
 * within the runtime environment of MultiWorld.
 *
 * <p>The registry provides centralized registration, unregistration,
 * retrieval and validation of world group instances.</p>
 *
 * <p>Hierarchical relationships between world groups can be resolved
 * through parent, subgroup and descendant lookups.</p>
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
     * Finds the direct parent of the world group associated with
     * the specified identifier.
     *
     * @param id the world group identifier
     * @return the parent world group or an empty optional
     */
    @NotNull
    default Optional<WorldGroup> findParent(final int id) {
        return this.find(id).flatMap(this::findParent);
    }

    /**
     * Finds the direct parent of the specified world group.
     *
     * @param group the world group whose parent should be resolved
     * @return the parent world group or an empty optional
     */
    @NotNull
    default Optional<WorldGroup> findParent(@NotNull final WorldGroup group) {
        final Integer parentId = group.getParentId();

        return (parentId == null) ? Optional.empty() : this.find(parentId);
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
     * Returns all registered world groups without a parent group.
     *
     * @return an unmodifiable list of root world groups
     */
    @NotNull
    default List<WorldGroup> getRootGroups() {
        return this.getGroups().stream()
                .filter(WorldGroup::isRoot)
                .sorted()
                .toList();
    }

    /**
     * Returns all direct subgroups associated with the specified
     * parent identifier.
     *
     * <p>Indirect descendants are not included.</p>
     *
     * @param id the parent group identifier
     * @return an unmodifiable list of direct subgroups
     */
    @NotNull
    default List<WorldGroup> getSubGroups(final int id) {
        return this.getGroups().stream()
                .filter(group -> Objects.equals(group.getParentId(), id))
                .sorted()
                .toList();
    }

    /**
     * Returns all direct subgroups of the specified world group.
     *
     * @param group the parent world group
     * @return an unmodifiable list of direct subgroups
     */
    @NotNull
    default List<WorldGroup> getSubGroups(@NotNull final WorldGroup group) {
        return this.getSubGroups(group.getId());
    }

    /**
     * Returns all direct and indirect descendants of the world group
     * associated with the specified identifier.
     *
     * <p>The specified group itself is not included. The returned groups
     * are ordered by their numeric identifiers.</p>
     *
     * @param id the ancestor group identifier
     * @return an unmodifiable list of descendant world groups
     */
    @NotNull
    default List<WorldGroup> getDescendants(final int id) {
        return this.getGroups().stream()
                .filter(group -> this.isDescendant(group.getId(), id))
                .sorted()
                .toList();
    }

    /**
     * Returns all direct and indirect descendants of the specified world group.
     *
     * @param group the ancestor world group
     * @return an unmodifiable list of descendant world groups
     */
    @NotNull
    default List<WorldGroup> getDescendants(@NotNull final WorldGroup group) {
        return this.getDescendants(group.getId());
    }

    /**
     * Tests whether the specified world group identifier is associated
     * with any direct subgroups.
     *
     * @param id the parent group identifier
     * @return {@code true} if direct subgroups exist
     */
    default boolean hasSubGroups(final int id) {
        return this.getGroups().stream()
                .anyMatch(group -> Objects.equals(group.getParentId(), id));
    }

    /**
     * Tests whether the specified world group contains direct subgroups.
     *
     * @param group the world group to test
     * @return {@code true} if direct subgroups exist
     */
    default boolean hasSubGroups(@NotNull final WorldGroup group) {
        return this.hasSubGroups(group.getId());
    }

    /**
     * Tests whether a world group is a direct or indirect descendant
     * of another registered world group.
     *
     * <p>A world group is never considered a descendant of itself.
     * Circular relationships are handled without infinite traversal.</p>
     *
     * @param groupId    the world group identifier
     * @param ancestorId the potential ancestor group identifier
     * @return {@code true} if the group is a descendant of the ancestor
     */
    default boolean isDescendant(final int groupId, final int ancestorId) {
        if ((groupId == ancestorId) || (!this.isRegistered(ancestorId))) {
            return false;
        }
        final Set<Integer> visitedGroups = new HashSet<>();
        Optional<WorldGroup> currentGroup = this.find(groupId);

        while (currentGroup.isPresent()) {
            final WorldGroup group = currentGroup.get();

            if (!visitedGroups.add(group.getId())) {
                return false;
            }
            final Integer parentId = group.getParentId();

            if (parentId == null) {
                return false;
            }

            if (parentId == ancestorId) {
                return true;
            }
            currentGroup = this.find(parentId);
        }

        return false;
    }

    /**
     * Tests whether a world group is a direct or indirect descendant
     * of the specified ancestor group.
     *
     * @param group    the world group to test
     * @param ancestor the potential ancestor world group
     * @return {@code true} if the group is a descendant of the ancestor
     */
    default boolean isDescendant(@NotNull final WorldGroup group, @NotNull final WorldGroup ancestor) {
        return this.isDescendant(group.getId(), ancestor.getId());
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