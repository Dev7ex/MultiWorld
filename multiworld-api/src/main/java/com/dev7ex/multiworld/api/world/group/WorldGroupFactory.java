package com.dev7ex.multiworld.api.world.group;

import org.jetbrains.annotations.NotNull;

/**
 * Represents a factory responsible for constructing, copying and deriving
 * {@link WorldGroup} instances.
 *
 * <p>The factory operates exclusively on the object creation level.
 * Registration, persistence and lifecycle management are handled by
 * the corresponding world group components.</p>
 *
 * @author Dev7ex
 * @since 16.10.2025
 */
public interface WorldGroupFactory {

    /**
     * Returns a new, independent builder for constructing a world group.
     *
     * @return a new world group builder
     */
    @NotNull
    WorldGroupBuilder builder();

    /**
     * Returns a new builder initialized with the properties of the
     * specified world group.
     *
     * <p>The original identifier and registration metadata are preserved.</p>
     *
     * @param group the source world group
     * @return a preconfigured world group builder
     */
    @NotNull
    default WorldGroupBuilder builder(@NotNull final WorldGroup group) {
        return this.builder()
                .id(group.getId())
                .name(group.getName())
                .displayName(group.getDisplayName())
                .color(group.getColor())
                .icon(group.getIcon())
                .creatorName(group.getCreatorName())
                .registrationTimestamp(group.getRegistrationTimestamp());
    }

    /**
     * Creates a new world group using the specified identification
     * and creator information.
     *
     * @param id          the world group identifier
     * @param groupName   the internal world group name
     * @param creatorName the name of the creator
     * @return the newly constructed world group
     */
    @NotNull
    default WorldGroup create(final int id, @NotNull final String groupName, @NotNull final String creatorName) {
        return this.builder()
                .id(id)
                .name(groupName)
                .creatorName(creatorName)
                .build();
    }

    /**
     * Creates a new world group using the presentation properties
     * of an existing world group.
     *
     * <p>The newly constructed group receives its own identifier, name,
     * creator and registration timestamp.</p>
     *
     * @param source      the world group used as a template
     * @param id          the new world group identifier
     * @param groupName   the new world group name
     * @param creatorName the name of the new creator
     * @return the newly constructed world group
     */
    @NotNull
    default WorldGroup createFrom(@NotNull final WorldGroup source, final int id, @NotNull final String groupName, @NotNull final String creatorName) {
        return this.builder()
                .id(id)
                .name(groupName)
                .displayName(groupName)
                .color(source.getColor())
                .icon(source.getIcon())
                .creatorName(creatorName)
                .registrationTimestamp(System.currentTimeMillis())
                .build();
    }

    /**
     * Creates an independent copy of the specified world group.
     *
     * <p>All properties, including the identifier and registration metadata,
     * are preserved. The resulting instance represents the same logical
     * world group as the source.</p>
     *
     * @param group the world group to copy
     * @return an independent copy of the world group
     */
    @NotNull
    default WorldGroup copyOf(@NotNull final WorldGroup group) {
        return this.builder(group).build();
    }

}