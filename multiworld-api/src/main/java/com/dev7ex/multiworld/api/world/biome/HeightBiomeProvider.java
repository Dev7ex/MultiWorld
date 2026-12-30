package com.dev7ex.multiworld.api.world.biome;

import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;

/**
 * Resolves the biome of a column from its procedural terrain height.
 * The selector and terrain provider must be safe for concurrent calls.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class HeightBiomeProvider extends BiomeProvider {

    private final WorldTerrainProvider terrainProvider;
    private final List<Biome> biomes;
    private final IntFunction<Biome> selector;

    public HeightBiomeProvider(@NotNull final WorldTerrainProvider terrainProvider,
                               @NotNull final List<Biome> biomes,
                               @NotNull final IntFunction<Biome> selector) {
        this.terrainProvider = Objects.requireNonNull(terrainProvider);
        this.biomes = List.copyOf(biomes);
        this.selector = Objects.requireNonNull(selector);
        if (this.biomes.isEmpty()) {
            throw new IllegalArgumentException("At least one biome is required");
        }
    }

    @Override
    @NotNull
    public Biome getBiome(@NotNull final WorldInfo worldInfo, final int x, final int y, final int z) {
        return this.selector.apply(this.terrainProvider.computeHeight(worldInfo.getSeed(), x, z));
    }

    @Override
    @NotNull
    public List<Biome> getBiomes(@NotNull final WorldInfo worldInfo) {
        return this.biomes;
    }
}
