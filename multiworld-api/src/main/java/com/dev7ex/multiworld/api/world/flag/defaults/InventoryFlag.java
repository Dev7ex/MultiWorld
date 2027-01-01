package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryMode;
import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.type.EnumFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

/**
 * Controls the inventory and player-state scope.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public final class InventoryFlag extends EnumFlag<WorldUserInventoryMode> {

    public InventoryFlag() {
        super(new NamespacedKey("multiworld", "inventory"), WorldUserInventoryMode.class,
                WorldUserInventoryMode.GLOBAL, Material.ENDER_CHEST, "Inventory",
                "Share player data globally, per world or per world group.");
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.GAMEPLAY;
    }

}
