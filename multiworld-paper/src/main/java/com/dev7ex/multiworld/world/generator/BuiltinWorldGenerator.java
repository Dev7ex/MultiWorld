package com.dev7ex.multiworld.world.generator;

import com.dev7ex.multiworld.api.world.biome.HeightBiomeProvider;
import com.dev7ex.multiworld.api.world.biome.SingleBiomeProvider;
import com.dev7ex.multiworld.api.world.generator.WorldGenerator;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.FlatTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.IslandTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.VoidTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.BedrockLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.FloatingSurfaceLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.OakTreeLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.OreLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.SeaLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.SpawnPlatformLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.SurfaceLayer;
import com.dev7ex.multiworld.world.generator.provider.BuiltinWorldGeneratorProvider;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Defines the independent built-in generator presets provided by MultiWorld.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
@Getter(AccessLevel.PUBLIC)
public enum BuiltinWorldGenerator {

    FLAT("flat", Material.GRASS_BLOCK, BuiltinWorldGenerator::createFlatGenerator),
    VOID("void", Material.BLACK_STAINED_GLASS, BuiltinWorldGenerator::createVoidGenerator),
    ISLAND("island", Material.OAK_SAPLING, BuiltinWorldGenerator::createIslandGenerator),
    SKYLANDS("skylands", Material.FEATHER, BuiltinWorldGenerator::createSkylandsGenerator);

    private final WorldGeneratorKey key;
    private final Material icon;

    @Getter(AccessLevel.NONE)
    private final Function<WorldGeneratorKey, WorldGenerator> factory;

    BuiltinWorldGenerator(@NotNull final String name,
                          @NotNull final Material icon,
                          @NotNull final Function<WorldGeneratorKey, WorldGenerator> factory) {
        this.key = WorldGeneratorKey.builder()
                .namespace("multiworld")
                .key(name)
                .build();
        this.icon = icon;
        this.factory = factory;
    }

    @NotNull
    public WorldGenerator create() {
        return this.factory.apply(this.key);
    }

    @NotNull
    public WorldGeneratorProvider createProvider() {
        return new BuiltinWorldGeneratorProvider(this.key, this::create);
    }

    @NotNull
    private static WorldGenerator createFlatGenerator(@NotNull final WorldGeneratorKey key) {
        return WorldGenerator.builder()
                .key(key)
                .description("A flat building world with a grass surface at Y=63.")
                .terrainProvider(new FlatTerrainProvider(63))
                .generationLayer(new SurfaceLayer(List.of(
                        new SurfaceLayer.BlockLayer(Material.GRASS_BLOCK, 1),
                        new SurfaceLayer.BlockLayer(Material.DIRT, 3),
                        new SurfaceLayer.BlockLayer(Material.STONE, -1)
                )))
                .generationLayer(new BedrockLayer(Material.BEDROCK, 1, false))
                .biomeProvider(new SingleBiomeProvider(Biome.PLAINS))
                .fixedSpawn(0, 64, 0)
                .generateDecorations(false)
                .generateStructures(false)
                .generateMobs(false)
                .build();
    }

    @NotNull
    private static WorldGenerator createVoidGenerator(@NotNull final WorldGeneratorKey key) {
        return WorldGenerator.builder()
                .key(key)
                .description("An empty world with a small spawn platform.")
                .terrainProvider(new VoidTerrainProvider())
                .generationLayer(new SpawnPlatformLayer(Material.STONE, 63, 2))
                .biomeProvider(new SingleBiomeProvider(Biome.THE_VOID))
                .fixedSpawn(0, 64, 0)
                .generateDecorations(false)
                .generateStructures(false)
                .generateMobs(false)
                .build();
    }

    @NotNull
    private static WorldGenerator createIslandGenerator(@NotNull final WorldGeneratorKey key) {
        final IslandTerrainProvider terrain = new IslandTerrainProvider();

        return WorldGenerator.builder()
                .key(key)
                .description("A forested mountainous island surrounded by an endless ocean.")
                .terrainProvider(terrain)
                .generationLayer(new SurfaceLayer(List.of(
                        new SurfaceLayer.BlockLayer(Material.SAND, 3),
                        new SurfaceLayer.BlockLayer(Material.SANDSTONE, 4),
                        new SurfaceLayer.BlockLayer(Material.STONE, -1)
                ), (context, x, z) -> context.terrainHeight(x, z) <= 66))
                .generationLayer(new SurfaceLayer(List.of(
                        new SurfaceLayer.BlockLayer(Material.GRASS_BLOCK, 1),
                        new SurfaceLayer.BlockLayer(Material.DIRT, 3),
                        new SurfaceLayer.BlockLayer(Material.STONE, -1)
                ), (context, x, z) -> context.terrainHeight(x, z) > 66
                        && context.terrainHeight(x, z) < 108))
                .generationLayer(new SurfaceLayer(List.of(
                        new SurfaceLayer.BlockLayer(Material.STONE, -1)
                ), (context, x, z) -> context.terrainHeight(x, z) >= 108
                        && context.terrainHeight(x, z) < 115))
                .generationLayer(new SurfaceLayer(List.of(
                        new SurfaceLayer.BlockLayer(Material.SNOW_BLOCK, 1),
                        new SurfaceLayer.BlockLayer(Material.STONE, -1)
                ), (context, x, z) -> context.terrainHeight(x, z) >= 115))
                .generationLayer(new BedrockLayer(Material.BEDROCK, 1, false))
                .generationLayer(new OreLayer(Material.COAL_ORE, Set.of(Material.STONE), 18, 12, 0, 100))
                .generationLayer(new OreLayer(Material.IRON_ORE, Set.of(Material.STONE), 14, 8, -48, 80))
                .generationLayer(new OreLayer(Material.DIAMOND_ORE, Set.of(Material.STONE), 3, 5, -56, -8))
                .generationLayer(new SeaLayer(Material.WATER, IslandTerrainProvider.SEA_LEVEL))
                .generationLayer(new OakTreeLayer(terrain, 67, 104, 12, 0.65))
                .biomeProvider(new HeightBiomeProvider(terrain,
                        List.of(Biome.OCEAN, Biome.BEACH, Biome.FOREST, Biome.STONY_PEAKS, Biome.SNOWY_SLOPES),
                        BuiltinWorldGenerator::resolveIslandBiome))
                .fixedSpawn(0, IslandTerrainProvider.SPAWN_SURFACE + 1, 0)
                .generateDecorations(false)
                .generateStructures(false)
                .generateMobs(false)
                .build();
    }

    @NotNull
    private static Biome resolveIslandBiome(final int height) {
        if (height <= IslandTerrainProvider.SEA_LEVEL) {
            return Biome.OCEAN;
        }
        if (height <= 66) {
            return Biome.BEACH;
        }
        if (height >= 115) {
            return Biome.SNOWY_SLOPES;
        }
        if (height >= 108) {
            return Biome.STONY_PEAKS;
        }
        return Biome.FOREST;
    }

    @NotNull
    private static WorldGenerator createSkylandsGenerator(@NotNull final WorldGeneratorKey key) {
        final SkylandsTerrainProvider terrain = new SkylandsTerrainProvider();

        return WorldGenerator.builder()
                .key(key)
                .description("Floating forest islands with tapered stone undersides.")
                .terrainProvider(terrain)
                .generationLayer(new FloatingSurfaceLayer(terrain))
                .generationLayer(new OreLayer(Material.COAL_ORE, Set.of(Material.STONE), 14, 7, 45, 115))
                .generationLayer(new OreLayer(Material.IRON_ORE, Set.of(Material.STONE), 10, 5, 45, 105))
                .generationLayer(new OreLayer(Material.DIAMOND_ORE, Set.of(Material.STONE), 2, 4, 45, 90))
                .generationLayer(new OakTreeLayer(terrain, 65, 110, 11, 0.58))
                .biomeProvider(new HeightBiomeProvider(terrain, List.of(Biome.THE_VOID, Biome.FOREST),
                        height -> height == WorldTerrainProvider.NO_TERRAIN ? Biome.THE_VOID : Biome.FOREST))
                .fixedSpawn(0, SkylandsTerrainProvider.SPAWN_SURFACE + 1, 0)
                .generateDecorations(false)
                .generateStructures(false)
                .generateMobs(false)
                .build();
    }
}
