package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.RuntimeWorldFlag;
import com.dev7ex.multiworld.api.world.flag.type.EnumFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.Difficulty;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** Changes the vanilla world difficulty. */
public final class DifficultyFlag extends EnumFlag<Difficulty> implements RuntimeWorldFlag<Difficulty> {

    public DifficultyFlag() {
        super(new NamespacedKey("multiworld", "difficulty"), Difficulty.class, Difficulty.NORMAL, Material.ZOMBIE_HEAD, "Difficulty", "Changes the vanilla world difficulty.");
    }

    @Override
    public Optional<RuntimeWorldFlag<Difficulty>> getRuntime() {
        return Optional.of(this);
    }

    @Override
    public Difficulty read(@NotNull final World world) {
        return world.getDifficulty();
    }

    @Override
    public void apply(@NotNull final World world, @NotNull final Difficulty value) {
        this.validate(value);
        world.setDifficulty(value);
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.GENERAL;
    }

}
