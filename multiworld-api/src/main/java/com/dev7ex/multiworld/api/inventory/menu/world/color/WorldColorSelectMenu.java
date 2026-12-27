package com.dev7ex.multiworld.api.inventory.menu.world.color;

import com.dev7ex.multiworld.api.inventory.WorldInventoryHolder;
import org.bukkit.DyeColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * @author Dev7ex
 * @since 10.07.2025
 */
public interface WorldColorSelectMenu extends WorldInventoryHolder {

    void populateColors(@NotNull final Player player);

    void populateNavigationBar(@NotNull final Player player);

    List<DyeColor> getDyeColors();

}
