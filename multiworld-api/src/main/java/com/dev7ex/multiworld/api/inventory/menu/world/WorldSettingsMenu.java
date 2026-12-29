package com.dev7ex.multiworld.api.inventory.menu.world;

import com.dev7ex.multiworld.api.world.WorldContext;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a menu for inspecting and managing a registered world.
 *
 * @author Dev7ex
 * @since 19.06.2025
 */
public interface WorldSettingsMenu {

    /**
     * Returns the world represented by this menu.
     *
     * @return the world context
     */
    @NotNull
    WorldContext getWorldContext();

    /**
     * Populates the available actions for the specified viewer.
     *
     * @param player the menu viewer
     */
    void populateClickableItems(@NotNull final Player player);

}
