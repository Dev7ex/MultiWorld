package com.dev7ex.multiworld.api.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.WorldInventoryHolder;
import com.dev7ex.multiworld.api.world.WorldType;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 19.06.2025
 */
public interface WorldTypeSelectMenu extends WorldInventoryHolder {

    void populateClickableItems(@NotNull final Player player);

    WorldType getSelectedType();

    void setSelectedType(@NotNull final WorldType selectedType);

}
