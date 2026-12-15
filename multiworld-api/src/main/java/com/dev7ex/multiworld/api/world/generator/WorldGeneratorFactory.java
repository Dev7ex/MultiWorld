package com.dev7ex.multiworld.api.world.generator;

import com.dev7ex.multicommon.api.configuration.FileConfiguration;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a factory responsible for constructing configurable
 * world generators from their corresponding configurations.
 *
 * <p>Implementations resolve terrain providers, generation layers,
 * biome providers and generation properties to construct a
 * fully configured {@link WorldGenerator} instance.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@FunctionalInterface
public interface WorldGeneratorFactory {

    /**
     * Creates a world generator using the specified key and configuration.
     *
     * @param key the unique world generator key
     * @param configuration the world generator configuration
     * @return the constructed world generator
     * @throws IllegalArgumentException if the configuration is invalid
     *                                  or references unsupported generation types
     */
    @NotNull
    WorldGenerator create(@NotNull final WorldGeneratorKey key, @NotNull final FileConfiguration configuration);

}