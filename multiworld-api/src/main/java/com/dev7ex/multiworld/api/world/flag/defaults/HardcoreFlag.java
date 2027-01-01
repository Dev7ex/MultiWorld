package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.RuntimeWorldFlag;
import com.dev7ex.multiworld.api.world.flag.type.BooleanFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** Controls hardcore mode. */
public final class HardcoreFlag extends BooleanFlag implements RuntimeWorldFlag<Boolean> {

    public HardcoreFlag() {
        super(new NamespacedKey("multiworld", "hardcore"), false, Material.WITHER_SKELETON_SKULL, "Hardcore", "Controls hardcore mode.");
    }

    @Override
    public Optional<RuntimeWorldFlag<Boolean>> getRuntime() {
        return Optional.of(this);
    }

    @Override
    public Boolean read(@NotNull final World world) {
        return world.isHardcore();
    }

    @Override
    public void apply(@NotNull final World world, @NotNull final Boolean value) {
        this.validate(value);
        world.setHardcore(value);
    }

    @Override
    public boolean supportsRegionized() {
        return true;
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.GENERAL;
    }

}
