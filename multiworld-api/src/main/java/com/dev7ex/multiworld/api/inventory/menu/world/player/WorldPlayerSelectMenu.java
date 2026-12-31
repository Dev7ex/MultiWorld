package com.dev7ex.multiworld.api.inventory.menu.world.player;

import com.dev7ex.multiworld.api.inventory.WorldInventoryHolder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * @author Dev7ex
 * @since 12.06.2025
 */
public interface WorldPlayerSelectMenu extends WorldInventoryHolder {

    void populatePlayers(@NotNull final Player player);

    void populateNavigationBar(@NotNull final Player player);

    List<Player> getPlayers();

}
