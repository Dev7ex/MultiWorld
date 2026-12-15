package com.dev7ex.multiworld.api.world.generator.terrain.layer;

import com.dev7ex.multicommon.api.configuration.FileConfiguration;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a factory responsible for constructing generation layers
 * from their corresponding configurations.
 *
 * <p>Implementations resolve the configured layer type, validate
 * its properties and construct the corresponding generation layer.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@FunctionalInterface
public interface GenerationLayerFactory {

    /**
     * Creates a generation layer from the specified configuration.
     *
     * @param configuration the generation layer configuration
     * @return the constructed generation layer
     * @throws IllegalArgumentException if the layer type is unsupported
     *                                  or the configuration is invalid
     */
    @NotNull
    GenerationLayer create(@NotNull final FileConfiguration configuration);

}