package com.dev7ex.multiworld.api.world.generator.terrain;

import com.dev7ex.multicommon.api.configuration.FileConfiguration;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a factory responsible for constructing terrain providers
 * from their corresponding configurations.
 *
 * <p>Implementations validate the configured terrain properties and
 * construct a corresponding {@link WorldTerrainProvider} instance.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@FunctionalInterface
public interface WorldTerrainProviderFactory {

    /**
     * Creates a terrain provider from the specified configuration.
     *
     * @param configuration the terrain provider configuration
     * @return the constructed terrain provider
     * @throws IllegalArgumentException if the configuration is invalid
     */
    @NotNull
    WorldTerrainProvider create(@NotNull final FileConfiguration configuration);

}