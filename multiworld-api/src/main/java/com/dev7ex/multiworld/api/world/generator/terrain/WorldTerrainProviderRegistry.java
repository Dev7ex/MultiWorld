package com.dev7ex.multiworld.api.world.generator.terrain;

import com.dev7ex.multiworld.api.module.WorldModule;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;

/**
 * Represents a registry responsible for managing terrain provider factories.
 *
 * <p>Registered factories are identified by their unique terrain type
 * and used to construct terrain providers from their configurations.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
public interface WorldTerrainProviderRegistry extends WorldModule {

    /**
     * Registers a factory for the specified terrain type.
     *
     * @param type the terrain provider type
     * @param factory the corresponding terrain provider factory
     */
    void register(@NotNull final String type, @NotNull final WorldTerrainProviderFactory factory);

    /**
     * Unregisters the factory associated with the specified terrain type.
     *
     * @param type the terrain provider type
     */
    void unregister(@NotNull final String type);

    /**
     * Unregisters all registered terrain provider factories.
     */
    void unregisterAll();

    /**
     * Determines whether a factory is registered for the specified terrain type.
     *
     * @param type the terrain provider type
     * @return whether the terrain type is registered
     */
    boolean isRegistered(@NotNull final String type);

    /**
     * Finds the factory associated with the specified terrain type.
     *
     * @param type the terrain provider type
     * @return an optional containing the registered factory
     */
    @NotNull
    Optional<WorldTerrainProviderFactory> find(@NotNull final String type);

    /**
     * Returns an immutable snapshot of all registered terrain provider factories.
     *
     * @return the registered factories mapped by their terrain types
     */
    @NotNull
    Map<String, WorldTerrainProviderFactory> getFactories();

}