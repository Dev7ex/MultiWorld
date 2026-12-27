package com.dev7ex.multiworld.api.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.WorldInventoryHolder;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
import com.dev7ex.multiworld.api.world.WorldType;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 12.06.2025
 */
public interface WorldCreateMenu extends WorldInventoryHolder {

    void populateClickableItems(@NotNull final Player player);

    void setWorldType(@NotNull final WorldType worldType);

    void setEnvironment(@NotNull final WorldEnvironment environment);

}
