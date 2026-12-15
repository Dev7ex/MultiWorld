package com.dev7ex.multiworld.api.world.generator.terrain.layer;

import com.dev7ex.multiworld.api.module.WorldModule;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;

/**
 * Represents a registry responsible for managing generation layer factories.
 *
 * <p>Registered factories are identified by their unique layer type
 * and used to construct generation layers from their configurations.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
public interface GenerationLayerRegistry extends WorldModule {

    /**
     * Registers a factory for the specified generation layer type.
     *
     * @param type the generation layer type
     * @param factory the corresponding generation layer factory
     */
    void register(@NotNull final String type, @NotNull final GenerationLayerFactory factory);

    /**
     * Unregisters the factory associated with the specified layer type.
     *
     * @param type the generation layer type
     */
    void unregister(@NotNull final String type);

    /**
     * Unregisters all registered generation layer factories.
     */
    void unregisterAll();

    /**
     * Determines whether a factory is registered for the specified layer type.
     *
     * @param type the generation layer type
     * @return whether the layer type is registered
     */
    boolean isRegistered(@NotNull final String type);

    /**
     * Finds the factory associated with the specified generation layer type.
     *
     * @param type the generation layer type
     * @return an optional containing the registered factory
     */
    @NotNull
    Optional<GenerationLayerFactory> find(@NotNull final String type);

    /**
     * Returns an immutable snapshot of all registered generation layer factories.
     *
     * @return the registered factories mapped by their layer types
     */
    @NotNull
    Map<String, GenerationLayerFactory> getFactories();

}