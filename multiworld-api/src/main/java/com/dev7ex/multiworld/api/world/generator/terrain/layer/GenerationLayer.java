package com.dev7ex.multiworld.api.world.generator.terrain.layer;

import org.jetbrains.annotations.NotNull;

/**
 * Represents an individual layer of the terrain generation process.
 *
 * <p>Generation layers modify chunk data based on the provided
 * {@link GenerationLayerContext} and are executed sequentially
 * in their configured order.</p>
 *
 * <p>Implementations must support concurrent execution during
 * asynchronous chunk generation.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@FunctionalInterface
public interface GenerationLayer {

    /**
     * Applies this generation layer to the specified context.
     *
     * @param context the context containing chunk generation data
     *                and precomputed terrain heights
     */
    void generate(@NotNull final GenerationLayerContext context);

}