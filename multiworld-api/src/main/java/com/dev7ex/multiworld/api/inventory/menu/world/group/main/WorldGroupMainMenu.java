package com.dev7ex.multiworld.api.inventory.menu.world.group.main;

import com.dev7ex.multiworld.api.inventory.WorldInventoryHolder;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Represents the main inventory menu for browsing and managing
 * world groups within MultiWorld.
 *
 * <p>The menu supports hierarchical world groups and paginated
 * navigation between registered groups.</p>
 *
 * @author Dev7ex
 * @since 27.12.2026
 */
public interface WorldGroupMainMenu extends WorldInventoryHolder {

    /**
     * Populates the navigation bar of this menu.
     *
     * @param player the player viewing the menu
     */
    void populateNavigationBar(@NotNull final Player player);

    /**
     * Populates the menu with the world groups visible on the
     * current page.
     *
     * @param player the player viewing the menu
     */
    void populateGroups(@NotNull final Player player);

    /**
     * Returns all world groups belonging to the currently
     * displayed hierarchy level, regardless of pagination.
     *
     * @return the world groups available within this menu
     */
    @NotNull
    List<WorldGroup> getGroups();

}