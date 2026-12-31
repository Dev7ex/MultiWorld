package com.dev7ex.multiworld.api.world.biome;

import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsTerrainProvider;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class SkylandsBiomeProvider extends BiomeProvider {

    private final SkylandsTerrainProvider terrain;

    public SkylandsBiomeProvider(@NotNull final SkylandsTerrainProvider terrain) {
        this.terrain = terrain;
    }

    @Override
    @NotNull
    public Biome getBiome(@NotNull final WorldInfo info, final int x, final int y, final int z) {
        final long seed = info.getSeed();
        final SkylandsTerrainProvider.Column column = this.terrain.sample(seed, x, z);
        if (!column.present() || y < column.bottom() - 3) {
            return Biome.THE_VOID;
        }
        if (y < column.top() - 9 && y >= column.bottom() + 3) {
            return Biome.LUSH_CAVES;
        }
        return switch (this.terrain.islandAt(seed, x, z).zone()) {
            case MEADOW -> Biome.MEADOW;
            case GOLDEN_GROVE -> Biome.BIRCH_FOREST;
            case BLOSSOM_GARDEN -> Biome.CHERRY_GROVE;
            case CLOUD_FOREST -> Biome.FLOWER_FOREST;
            case CRYSTAL_HIGHLANDS -> Biome.WINDSWEPT_HILLS;
        };
    }

    @Override
    @NotNull
    public List<Biome> getBiomes(@NotNull final WorldInfo info) {
        return List.of(Biome.THE_VOID, Biome.LUSH_CAVES, Biome.MEADOW, Biome.BIRCH_FOREST,
                Biome.CHERRY_GROVE, Biome.FLOWER_FOREST, Biome.WINDSWEPT_HILLS);
    }
}
