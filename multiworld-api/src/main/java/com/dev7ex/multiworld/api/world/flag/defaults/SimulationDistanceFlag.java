package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.RuntimeWorldFlag;
import com.dev7ex.multiworld.api.world.flag.type.IntegerFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** Controls simulation distance (2–32 chunks). */
public final class SimulationDistanceFlag extends IntegerFlag implements RuntimeWorldFlag<Integer> {

    public SimulationDistanceFlag() {
        super(new NamespacedKey("multiworld", "simulation-distance"), 10, 2, 32, Material.COMPASS, "Simulation distance", "Controls simulation distance (2–32 chunks).");
    }

    @Override
    public Optional<RuntimeWorldFlag<Integer>> getRuntime() {
        return Optional.of(this);
    }

    @Override
    public Integer read(@NotNull final World world) {
        return world.getSimulationDistance();
    }

    @Override
    public void apply(@NotNull final World world, @NotNull final Integer value) {
        this.validate(value);
        world.setSimulationDistance(value);
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.PERFORMANCE;
    }

}
