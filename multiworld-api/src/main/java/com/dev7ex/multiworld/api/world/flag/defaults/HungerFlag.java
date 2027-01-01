package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.type.BooleanFlag;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.bukkit.NamespacedKey;

/** Allows players to lose food levels. */
public final class HungerFlag extends BooleanFlag {

    public HungerFlag() {
        super(new NamespacedKey("multiworld", "hunger"), true, Material.COOKED_BEEF, "Hunger", "Allows players to lose food levels.");
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.GAMEPLAY;
    }

}
