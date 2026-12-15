package com.dev7ex.multiworld.api.world.generator.terrain;

/**
 * Provides terrain height computations for procedural world generation.
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@FunctionalInterface
public interface WorldTerrainProvider {

    int NO_TERRAIN = Integer.MIN_VALUE;

    /**
     * Computes the terrain height at the specified world coordinates.
     *
     * @param seed the generation seed
     * @param x the world x-coordinate
     * @param z the world z-coordinate
     * @return the computed terrain height or {@link #NO_TERRAIN}
     */
    int computeHeight(final long seed, final int x, final int z);

}