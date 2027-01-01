package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.type.BooleanFlag;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.bukkit.NamespacedKey;

/** Allows players to break blocks. */
public final class BlockBreakFlag extends BooleanFlag {

    public BlockBreakFlag() {
        super(new NamespacedKey("multiworld", "block-break"), true, Material.DIAMOND_PICKAXE, "Block breaking", "Allows players to break blocks.");
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.PROTECTION;
    }

}
