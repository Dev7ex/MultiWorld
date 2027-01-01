package com.dev7ex.multiworld.api.world.group;

import com.dev7ex.multiworld.api.world.flag.WorldFlags;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Represents a fluent builder for constructing {@link WorldGroup} instances.
 *
 * <p>The builder provides a configurable construction process for world group
 * identification, hierarchical relationships, presentation properties and
 * registration metadata.</p>
 *
 * <p>Required properties must be specified before invoking {@link #build()}.
 * Optional properties may be initialized with implementation-specific defaults.</p>
 *
 * @author Dev7ex
 * @since 16.10.2025
 */
public interface WorldGroupBuilder {

    /**
     * Specifies the unique numeric identifier of the world group.
     *
     * @param id the world group identifier
     * @return this builder for method chaining
     */
    @NotNull
    WorldGroupBuilder id(final int id);

    /**
     * Specifies the numeric identifier of the parent world group.
     *
     * <p>A {@code null} parent identifier indicates that the resulting
     * world group is a root group.</p>
     *
     * @param parentId the parent group identifier, or {@code null}
     * @return this builder for method chaining
     */
    @NotNull
    WorldGroupBuilder parentId(@Nullable final Integer parentId);

    /**
     * Specifies the internal name of the world group.
     *
     * @param name the world group name
     * @return this builder for method chaining
     */
    @NotNull
    WorldGroupBuilder name(@NotNull final String name);

    /**
     * Specifies the display name of the world group.
     *
     * <p>The display name is intended for user-facing representations and
     * may differ from the internal name.</p>
     *
     * @param displayName the world group display name
     * @return this builder for method chaining
     */
    @NotNull
    WorldGroupBuilder displayName(@NotNull final String displayName);

    /**
     * Specifies the text color associated with the world group.
     *
     * @param color the world group color
     * @return this builder for method chaining
     */
    @NotNull
    WorldGroupBuilder color(@NotNull final TextColor color);

    /**
     * Specifies the material used as the visual icon of the world group.
     *
     * @param icon the world group icon
     * @return this builder for method chaining
     */
    @NotNull
    WorldGroupBuilder icon(@NotNull final Material icon);

    /**
     * Specifies the name of the creator associated with the world group.
     *
     * @param creatorName the creator name
     * @return this builder for method chaining
     */
    @NotNull
    WorldGroupBuilder creatorName(@NotNull final String creatorName);

    /**
     * Specifies the registration timestamp of the world group.
     *
     * @param registrationTimestamp the registration timestamp in milliseconds
     *                              since the Unix epoch
     * @return this builder for method chaining
     */
    @NotNull
    WorldGroupBuilder registrationTimestamp(final long registrationTimestamp);

    /**
     * Specifies the parent world group.
     *
     * <p>The identifier of the specified group is used as the parent
     * identifier without retaining a reference to the group instance.</p>
     *
     * @param parent the parent world group
     * @return this builder for method chaining
     */
    @NotNull
    default WorldGroupBuilder parent(@NotNull final WorldGroup parent) {
        return this.parentId(parent.getId());
    }

    /**
     * Configures the world group as a root group.
     *
     * <p>Any previously specified parent identifier is removed.</p>
     *
     * @return this builder for method chaining
     */
    @NotNull
    default WorldGroupBuilder root() {
        return this.parentId(null);
    }

    /**
     * Constructs a new world group using the currently configured properties.
     *
     * <p>Implementations are responsible for validating the configured properties
     * and applying default values where appropriate.</p>
     *
     * <p>This method only constructs the world group. It does not register
     * or persist the resulting instance.</p>
     *
     * @return the newly constructed world group
     * @throws IllegalStateException if required properties are missing or invalid
     */
    @NotNull
    WorldGroup build();

    @NotNull
    WorldGroupBuilder flags(@NotNull final WorldFlags flags);

}