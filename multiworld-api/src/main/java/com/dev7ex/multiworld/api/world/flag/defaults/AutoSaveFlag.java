package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.RuntimeWorldFlag;
import com.dev7ex.multiworld.api.world.flag.type.BooleanFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** Controls automatic world saving. */
public final class AutoSaveFlag extends BooleanFlag implements RuntimeWorldFlag<Boolean> {

    public AutoSaveFlag() {
        super(new NamespacedKey("multiworld", "auto-save"), true, Material.CHEST, "Automatic saving", "Controls automatic world saving.");
    }

    @Override
    public Optional<RuntimeWorldFlag<Boolean>> getRuntime() {
        return Optional.of(this);
    }

    @Override
    public Boolean read(@NotNull final World world) {
        return world.isAutoSave();
    }

    @Override
    public void apply(@NotNull final World world, @NotNull final Boolean value) {
        this.validate(value);
        world.setAutoSave(value);
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.PERFORMANCE;
    }

}
