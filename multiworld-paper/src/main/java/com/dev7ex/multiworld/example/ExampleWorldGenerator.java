package com.dev7ex.multiworld.example;

import com.dev7ex.multiworld.api.world.biome.SingleBiomeProvider;
import com.dev7ex.multiworld.api.world.generator.WorldGenerator;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.noise.WorldNoiseProfile;
import com.dev7ex.multiworld.api.world.generator.noise.WorldNoiseSource;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.NoiseTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.BedrockLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.CaveLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.OreLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.SeaLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.SurfaceLayer;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Set;

/**
 * @author Dev7ex
 * @since 15.12.2026
 */
public final class ExampleWorldGenerator {

    @NotNull
    public WorldGenerator create(@NotNull final WorldGeneratorKey key) {
        final WorldNoiseProfile terrainNoiseProfile = WorldNoiseProfile.builder()
                .frequency(0.005f)
                .octaves(5)
                .lacunarity(2.0f)
                .gain(0.5f)
                .seedOffset(0)
                .build();

        final WorldNoiseProfile caveNoiseProfile = WorldNoiseProfile.builder()
                .frequency(0.02f)
                .octaves(3)
                .lacunarity(2.0f)
                .gain(0.5f)
                .seedOffset(100)
                .build();

        final WorldNoiseSource terrainNoiseSource = new WorldNoiseSource(terrainNoiseProfile);
        final WorldNoiseSource caveNoiseSource = new WorldNoiseSource(caveNoiseProfile);

        final NoiseTerrainProvider terrainProvider = NoiseTerrainProvider.builder()
                .baseHeight(80)
                .amplitude(100.0d)
                .noiseSource(terrainNoiseSource)
                .build();

        final SurfaceLayer surfaceLayer = new SurfaceLayer(List.of(
                new SurfaceLayer.BlockLayer(Material.GRASS_BLOCK, 1),
                new SurfaceLayer.BlockLayer(Material.DIRT, 3),
                new SurfaceLayer.BlockLayer(Material.STONE, -1)));

        final SurfaceLayer beachLayer = new SurfaceLayer(List.of(
                new SurfaceLayer.BlockLayer(Material.SAND, 3),
                new SurfaceLayer.BlockLayer(Material.SANDSTONE, 3)),
                (context, x, z) -> context.terrainHeight(x, z) <= 64);

        final SurfaceLayer snowLayer = new SurfaceLayer(List.of(
                new SurfaceLayer.BlockLayer(Material.SNOW_BLOCK, 2)),
                (context, x, z) -> context.terrainHeight(x, z) >= 120);

        final CaveLayer caveLayer = new CaveLayer(
                caveNoiseSource,
                Set.of(Material.STONE),
                0.07d,
                6,
                -54);

        final OreLayer coalLayer = new OreLayer(
                Material.COAL_ORE,
                Set.of(Material.STONE),
                20, 16, 0, 128);

        final OreLayer ironLayer = new OreLayer(
                Material.IRON_ORE,
                Set.of(Material.STONE),
                16, 8, -32, 80);

        final OreLayer diamondLayer = new OreLayer(
                Material.DIAMOND_ORE,
                Set.of(Material.STONE),
                4, 6, -60, 16);

        final SeaLayer seaLayer = new SeaLayer(Material.WATER, 62);

        final BedrockLayer bedrockLayer = new BedrockLayer(
                Material.BEDROCK, 5, true);

        final SingleBiomeProvider biomeProvider = new SingleBiomeProvider(Biome.PLAINS);

        return WorldGenerator.builder()
                .key(key)
                .description("An example mountainous world generator")
                .terrainProvider(terrainProvider)
                .generationLayer(surfaceLayer)
                .generationLayer(beachLayer)
                .generationLayer(snowLayer)
                .generationLayer(caveLayer)
                .generationLayer(coalLayer)
                .generationLayer(ironLayer)
                .generationLayer(diamondLayer)
                .generationLayer(seaLayer)
                .generationLayer(bedrockLayer)
                .biomeProvider(biomeProvider)
                .generateDecorations(true)
                .generateStructures(false)
                .generateMobs(true)
                .build();
    }

}