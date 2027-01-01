package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.type.BooleanFlag;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.bukkit.NamespacedKey;

/** Allows explosions to destroy blocks. */
public final class ExplosionBlockDamageFlag extends BooleanFlag {

    public ExplosionBlockDamageFlag() {
        super(new NamespacedKey("multiworld", "explosion-block-damage"), true, Material.TNT, "Explosion block damage", "Allows explosions to destroy blocks.");
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.PROTECTION;
    }

}
