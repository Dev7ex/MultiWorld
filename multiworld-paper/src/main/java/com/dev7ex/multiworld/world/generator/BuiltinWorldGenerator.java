package com.dev7ex.multiworld.world.generator;

import com.dev7ex.multiworld.api.world.biome.SingleBiomeProvider;
import com.dev7ex.multiworld.api.world.generator.WorldGenerator;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.FlatTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.VoidTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.BedrockLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.SpawnPlatformLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults.SurfaceLayer;
import com.dev7ex.multiworld.world.generator.provider.BuiltinWorldGeneratorProvider;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;

import java.util.List;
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
    VOID("void", Material.BLACK_STAINED_GLASS, BuiltinWorldGenerator::createVoidGenerator);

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

}
