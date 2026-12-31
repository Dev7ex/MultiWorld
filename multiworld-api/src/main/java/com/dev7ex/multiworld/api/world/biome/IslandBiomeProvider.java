package com.dev7ex.multiworld.api.world.biome;

import com.dev7ex.multiworld.api.world.generator.terrain.defaults.IslandTerrainProvider;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class IslandBiomeProvider extends BiomeProvider {

    private final IslandTerrainProvider terrain;

    public IslandBiomeProvider(@NotNull final IslandTerrainProvider terrain) {
        this.terrain = terrain;
    }

    @Override
    @NotNull
    public Biome getBiome(@NotNull final WorldInfo info, final int x, final int y, final int z) {
        final long seed = info.getSeed();
        return switch (this.terrain.zone(seed, x, z, this.terrain.computeHeight(seed, x, z))) {
            case DEEP_OCEAN -> Biome.DEEP_LUKEWARM_OCEAN;
            case REEF -> Biome.WARM_OCEAN;
            case BEACH -> Biome.BEACH;
            case COAST -> Biome.PLAINS;
            case MEADOW -> Biome.MEADOW;
            case FOREST -> Biome.FOREST;
            case HIGHLANDS -> Biome.WINDSWEPT_HILLS;
            case ALPINE -> Biome.SNOWY_SLOPES;
        };
    }

    @Override
    @NotNull
    public List<Biome> getBiomes(@NotNull final WorldInfo info) {
        return List.of(Biome.DEEP_LUKEWARM_OCEAN, Biome.WARM_OCEAN, Biome.BEACH, Biome.PLAINS,
                Biome.MEADOW, Biome.FOREST, Biome.WINDSWEPT_HILLS, Biome.SNOWY_SLOPES);
    }
}
