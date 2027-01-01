package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.type.BooleanFlag;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.bukkit.NamespacedKey;

/** Allows players to place blocks. */
public final class BlockPlaceFlag extends BooleanFlag {

    public BlockPlaceFlag() {
        super(new NamespacedKey("multiworld", "block-place"), true, Material.BRICKS, "Block placement", "Allows players to place blocks.");
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.PROTECTION;
    }

}
