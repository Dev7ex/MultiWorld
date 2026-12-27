package com.dev7ex.multiworld.api.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.WorldInventoryHolder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * @author Dev7ex
 * @since 12.06.2025
 */
public interface WorldGeneratorSelectMenu extends WorldInventoryHolder {

    void populateNavigationBar(@NotNull final Player player);

    void populateGenerators(@NotNull final Player player);

    List<String> getGenerators();

}
