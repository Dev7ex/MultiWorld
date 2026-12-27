package com.dev7ex.multiworld.api.inventory.menu.world.group;

import com.dev7ex.multiworld.api.world.group.WorldGroup;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Represents an inventory menu for viewing and modifying
 * the properties of a {@link WorldGroup}.
 *
 * <p>The menu provides access to configurable presentation properties,
 * group hierarchy and administrative settings.</p>
 *
 * @author Dev7ex
 * @since 27.12.2026
 */
public interface WorldGroupSettingsMenu {

    /**
     * Populates the navigation bar of this menu.
     *
     * @param player the player viewing the menu
     */
    void populateNavigationBar(@NotNull final Player player);

    /**
     * Populates the menu with the configurable properties
     * of the associated world group.
     *
     * @param player the player viewing the menu
     */
    void populateSettings(@NotNull final Player player);

    /**
     * Returns the world group associated with this settings menu.
     *
     * @return the world group being managed
     */
    @NotNull
    WorldGroup getGroup();

}