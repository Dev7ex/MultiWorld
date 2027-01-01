package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.RuntimeWorldFlag;
import com.dev7ex.multiworld.api.world.flag.type.BooleanFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** Controls vanilla animal spawning. */
public final class SpawnAnimalsFlag extends BooleanFlag implements RuntimeWorldFlag<Boolean> {

    public SpawnAnimalsFlag() {
        super(new NamespacedKey("multiworld", "spawn-animals"), true, Material.WHEAT, "Spawn animals", "Controls vanilla animal spawning.");
    }

    @Override
    public Optional<RuntimeWorldFlag<Boolean>> getRuntime() {
        return Optional.of(this);
    }

    @Override
    public Boolean read(@NotNull final World world) {
        return world.getAllowAnimals();
    }

    @Override
    public void apply(@NotNull final World world, @NotNull final Boolean value) {
        this.validate(value);
        world.setSpawnFlags(world.getAllowMonsters(), value);
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.ENTITIES;
    }

}
