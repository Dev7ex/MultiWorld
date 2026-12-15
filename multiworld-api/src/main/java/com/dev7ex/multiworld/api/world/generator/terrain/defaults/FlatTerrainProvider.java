package com.dev7ex.multiworld.api.world.generator.terrain.defaults;

import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * Represents a terrain provider that generates terrain at a constant height.
 *
 * <p>The configured height is independent of the generation seed
 * and world coordinates, resulting in a completely flat terrain surface.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@RequiredArgsConstructor
@Accessors(fluent = true)
public final class FlatTerrainProvider implements WorldTerrainProvider {

    private final int height;

    /**
     * Returns the configured terrain height regardless of the
     * generation seed and world coordinates.
     *
     * @param seed the generation seed
     * @param x the world x-coordinate
     * @param z the world z-coordinate
     * @return the configured terrain height
     */
    @Override
    public int computeHeight(final long seed, final int x, final int z) {
        return this.height;
    }

}