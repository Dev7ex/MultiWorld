package com.dev7ex.multiworld.api.inventory.menu.world;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.List;

/**
 * Represents a menu for discovering and importing existing world directories.
 *
 * @author Dev7ex
 * @since 19.06.2025
 */
public interface WorldImportMenu {

    /**
     * Returns a snapshot of discovered, unregistered world directories.
     *
     * @return the discovered directories
     */
    @NotNull
    List<Path> getWorldDirectories();

    void populateDirectories(@NotNull final Player player);

    void populateNavigationBar(@NotNull final Player player);

}
