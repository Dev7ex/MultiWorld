package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.type.BooleanFlag;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.bukkit.NamespacedKey;

/** Allows fall damage to players. */
public final class FallDamageFlag extends BooleanFlag {

    public FallDamageFlag() {
        super(new NamespacedKey("multiworld", "fall-damage"), true, Material.FEATHER, "Fall damage", "Allows fall damage to players.");
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.GAMEPLAY;
    }

}
