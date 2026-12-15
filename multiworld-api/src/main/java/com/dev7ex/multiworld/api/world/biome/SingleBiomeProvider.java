package com.dev7ex.multiworld.api.world.biome;

import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * @author Dev7ex
 * @since 05.09.2025
 */
@Getter(AccessLevel.PUBLIC)
public class SingleBiomeProvider extends BiomeProvider {

    private final Biome biome;

    public SingleBiomeProvider(@NotNull final Biome biome) {
        this.biome = biome;
    }

    @Override
    public @NotNull Biome getBiome(@NotNull final WorldInfo info, final int x, final int y, final int z) {
        return biome;
    }

    @Override
    public @NotNull List<Biome> getBiomes(@NotNull final WorldInfo info) {
        return List.of(this.biome);
    }

}
