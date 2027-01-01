package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.RuntimeWorldFlag;
import com.dev7ex.multiworld.api.world.flag.type.BooleanFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** Allows player-versus-player combat. */
public final class PvpFlag extends BooleanFlag implements RuntimeWorldFlag<Boolean> {

    public PvpFlag() {
        super(new NamespacedKey("multiworld", "pvp"), true, Material.IRON_SWORD, "PvP", "Allows player-versus-player combat.");
    }

    @Override
    public Optional<RuntimeWorldFlag<Boolean>> getRuntime() {
        return Optional.of(this);
    }

    @Override
    public Boolean read(@NotNull final World world) {
        return world.getPVP();
    }

    @Override
    public void apply(@NotNull final World world, @NotNull final Boolean value) {
        this.validate(value);
        world.setPVP(value);
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.PROTECTION;
    }

}
