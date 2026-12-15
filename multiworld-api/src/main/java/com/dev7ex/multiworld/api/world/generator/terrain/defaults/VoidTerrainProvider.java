package com.dev7ex.multiworld.api.world.generator.terrain.defaults;

import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;

/**
 * Represents a terrain provider that generates no terrain.
 *
 * <p>All terrain height computations return
 * {@link WorldTerrainProvider#NO_TERRAIN}, allowing the generation
 * of void worlds without a predefined terrain surface.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
public final class VoidTerrainProvider implements WorldTerrainProvider {

    @Override
    public int computeHeight(final long seed, final int x, final int z) {
        return WorldTerrainProvider.NO_TERRAIN;
    }

}