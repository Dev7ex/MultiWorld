package com.dev7ex.multiworld.world.generator;

import com.dev7ex.multicommon.api.configuration.FileConfiguration;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.biome.SingleBiomeProvider;
import com.dev7ex.multiworld.api.world.generator.WorldGenerator;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorFactory;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProviderRegistry;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerRegistry;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Represents the default implementation of the world generator factory.
 *
 * <p>Constructs world generators by resolving registered terrain provider
 * factories, generation layer factories and biome configurations.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
public final class DefaultWorldGeneratorFactory implements WorldGeneratorFactory {

    private final MultiWorldApi multiWorldApi;

    public DefaultWorldGeneratorFactory(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
    }

    @Override
    @NotNull
    public WorldGenerator create(@NotNull final WorldGeneratorKey key, @NotNull final FileConfiguration configuration) {
        return WorldGenerator.builder()
                .key(key)
                .description(configuration.getString("description", ""))
                .terrainProvider(this.createTerrainProvider(configuration))
                .generationLayers(this.createGenerationLayers(configuration))
                .biomeProvider(this.createBiomeProvider(configuration))
                .fixedSeed(this.resolveSeed(configuration))
                .generateDecorations(configuration.getBoolean("decorations", false))
                .generateStructures(configuration.getBoolean("structures", false))
                .generateMobs(configuration.getBoolean("mobs", true))
                .build();
    }

    /**
     * Creates the configured terrain provider using its registered factory.
     *
     * @param configuration the world generator configuration
     * @return the constructed terrain provider
     */
    @NotNull
    private WorldTerrainProvider createTerrainProvider(@NotNull final FileConfiguration configuration) {
        final Object terrain = configuration.get("terrain");

        if (terrain == null) {
            throw new IllegalArgumentException("Missing terrain configuration");
        }

        final FileConfiguration terrainConfiguration = this.resolveConfiguration(terrain);
        final String type = this.resolveType(terrainConfiguration);

        return this.multiWorldApi.getTerrainProviderRegistry().find(type)
                .orElseThrow(() -> new IllegalArgumentException("Unknown terrain provider type: " + type))
                .create(terrainConfiguration);
    }

    /**
     * Creates the configured generation layers in their declared order.
     *
     * @param configuration the world generator configuration
     * @return the constructed generation layers
     */
    @NotNull
    private List<GenerationLayer> createGenerationLayers(@NotNull final FileConfiguration configuration) {
        final List<?> layerConfigurations = configuration.getList("layers");

        if (layerConfigurations == null || layerConfigurations.isEmpty()) {
            return List.of();
        }

        final List<GenerationLayer> generationLayers = new ArrayList<>();

        for (final Object entry : layerConfigurations) {
            final FileConfiguration layerConfiguration = this.resolveConfiguration(entry);
            final String type = this.resolveType(layerConfiguration);

            final GenerationLayer generationLayer = this.multiWorldApi.getGenerationLayerRegistry().find(type)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown generation layer type: " + type))
                    .create(layerConfiguration);

            generationLayers.add(generationLayer);
        }

        return List.copyOf(generationLayers);
    }

    /**
     * Creates the configured biome provider.
     *
     * @param configuration the world generator configuration
     * @return the constructed biome provider or null
     */
    @Nullable
    private BiomeProvider createBiomeProvider(@NotNull final FileConfiguration configuration) {
        final String biomeName = configuration.getString("biome", "");

        if (biomeName.isBlank()) {
            return null;
        }

        final NamespacedKey biomeKey = NamespacedKey.fromString(biomeName.trim().toLowerCase(Locale.ROOT));

        if (biomeKey == null) {
            throw new IllegalArgumentException("Invalid biome key: " + biomeName);
        }

        final Biome biome = Registry.BIOME.get(biomeKey);

        if (biome == null) {
            throw new IllegalArgumentException("Unknown biome: " + biomeName);
        }

        return new SingleBiomeProvider(biome);
    }

    /**
     * Resolves the optional fixed generation seed.
     *
     * @param configuration the world generator configuration
     * @return the configured seed or null
     */
    @Nullable
    private Long resolveSeed(@NotNull final FileConfiguration configuration) {
        final Object seed = configuration.get("seed");

        if (seed == null) {
            return null;
        }

        if (seed instanceof Integer || seed instanceof Long) {
            return ((Number) seed).longValue();
        }

        throw new IllegalArgumentException("Invalid generation seed: " + seed);
    }

    /**
     * Resolves the normalized type of a generation component.
     *
     * @param configuration the component configuration
     * @return the normalized component type
     */
    @NotNull
    private String resolveType(@NotNull final FileConfiguration configuration) {
        final String type = configuration.getString("type", "");

        if (type.isBlank()) {
            throw new IllegalArgumentException("Missing generation component type");
        }

        return type.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Resolves a configuration from an existing configuration instance
     * or a map containing configuration properties.
     *
     * @param value the configuration value
     * @return the resolved configuration
     */
    @NotNull
    private FileConfiguration resolveConfiguration(@NotNull final Object value) {
        if (value instanceof final FileConfiguration configuration) {
            return configuration;
        }

        if (!(value instanceof final Map<?, ?> properties)) {
            throw new IllegalArgumentException("Invalid generation component configuration: " + value);
        }

        final FileConfiguration configuration = new FileConfiguration();

        for (final Map.Entry<?, ?> entry : properties.entrySet()) {
            if (!(entry.getKey() instanceof final String key)) {
                throw new IllegalArgumentException("Invalid configuration key: " + entry.getKey());
            }

            final Object property = entry.getValue();

            if (property instanceof Map<?, ?>) {
                configuration.set(key, this.resolveConfiguration(property));
                continue;
            }

            configuration.set(key, property);
        }

        return configuration;
    }

}