package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.type.BooleanFlag;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.bukkit.NamespacedKey;

/** Allows creature spawn events (not items or projectiles). */
public final class SpawnEntitiesFlag extends BooleanFlag {

    public SpawnEntitiesFlag() {
        super(new NamespacedKey("multiworld", "spawn-entities"), true, Material.SPAWNER, "Spawn creatures", "Allows creature spawn events (not items or projectiles).");
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.ENTITIES;
    }

}
