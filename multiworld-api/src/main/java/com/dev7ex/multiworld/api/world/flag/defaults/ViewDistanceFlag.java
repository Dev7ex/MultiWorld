package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.RuntimeWorldFlag;
import com.dev7ex.multiworld.api.world.flag.type.IntegerFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** Controls the server-side view distance (2–32 chunks). */
public final class ViewDistanceFlag extends IntegerFlag implements RuntimeWorldFlag<Integer> {

    public ViewDistanceFlag() {
        super(new NamespacedKey("multiworld", "view-distance"), 10, 2, 32, Material.SPYGLASS, "View distance", "Controls the server-side view distance (2–32 chunks).");
    }

    @Override
    public Optional<RuntimeWorldFlag<Integer>> getRuntime() {
        return Optional.of(this);
    }

    @Override
    public Integer read(@NotNull final World world) {
        return world.getViewDistance();
    }

    @Override
    public void apply(@NotNull final World world, @NotNull final Integer value) {
        this.validate(value);
        world.setViewDistance(value);
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.PERFORMANCE;
    }

}
