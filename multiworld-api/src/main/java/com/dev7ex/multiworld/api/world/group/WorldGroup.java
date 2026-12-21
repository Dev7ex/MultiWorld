package com.dev7ex.multiworld.api.world.group;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a uniquely identified group of worlds within the MultiWorld system.
 *
 * <p>A world group provides identification, customizable presentation properties
 * and registration metadata.</p>
 *
 * <p>The natural ordering of world groups is based on their numeric identifiers
 * in ascending order.</p>
 *
 * @author Dev7ex
 * @since 09.07.2025
 */
public interface WorldGroup extends Comparable<WorldGroup> {

    /**
     * Returns the unique numeric identifier of this world group.
     *
     * @return the world group identifier
     */
    int getId();

    /**
     * Returns the internal name of this world group.
     *
     * @return the world group name
     */
    @NotNull
    String getName();

    /**
     * Sets the internal name of this world group.
     *
     * @param name the new world group name
     */
    void setName(@NotNull final String name);

    /**
     * Returns the display name of this world group.
     *
     * <p>The display name is intended for user-facing representations and
     * may differ from the internal name.</p>
     *
     * @return the world group display name
     */
    @NotNull
    String getDisplayName();

    /**
     * Sets the display name of this world group.
     *
     * @param displayName the new display name
     */
    void setDisplayName(@NotNull final String displayName);

    /**
     * Returns the text color associated with this world group.
     *
     * @return the world group color
     */
    @NotNull
    TextColor getColor();

    /**
     * Sets the text color associated with this world group.
     *
     * @param color the new world group color
     */
    void setColor(@NotNull final TextColor color);

    /**
     * Returns the material used as the visual icon of this world group.
     *
     * @return the world group icon
     */
    @NotNull
    Material getIcon();

    /**
     * Sets the material used as the visual icon of this world group.
     *
     * @param icon the new world group icon
     */
    void setIcon(@NotNull final Material icon);

    /**
     * Returns the name of the creator associated with this world group.
     *
     * @return the creator name
     */
    @NotNull
    String getCreatorName();

    /**
     * Sets the name of the creator associated with this world group.
     *
     * @param creatorName the new creator name
     */
    void setCreatorName(@NotNull final String creatorName);

    /**
     * Returns the timestamp at which this world group was registered.
     *
     * @return the registration timestamp in milliseconds since the Unix epoch
     */
    long getRegistrationTimestamp();

    /**
     * Sets the registration timestamp of this world group.
     *
     * @param registrationTimestamp the registration timestamp in milliseconds
     *                              since the Unix epoch
     */
    void setRegistrationTimestamp(final long registrationTimestamp);

    /**
     * Returns the internal name of this world group as a colored component.
     *
     * <p>The component is derived from the current name and text color.</p>
     *
     * @return the colored world group name
     */
    @NotNull
    default Component getColoredName() {
        return Component.text(this.getName(), this.getColor());
    }

    /**
     * Returns the display name of this world group as a colored component.
     *
     * <p>The component is derived from the current display name and text color.</p>
     *
     * @return the colored world group display name
     */
    @NotNull
    default Component getColoredDisplayName() {
        return Component.text(this.getDisplayName(), this.getColor());
    }

    /**
     * Compares this world group with the specified group by their identifiers.
     *
     * @param group the world group to compare against
     * @return a negative integer, zero or a positive integer if this group's
     * identifier is less than, equal to or greater than the specified
     * group's identifier, respectively
     */
    @Override
    default int compareTo(@NotNull final WorldGroup group) {
        return Integer.compare(this.getId(), group.getId());
    }

}