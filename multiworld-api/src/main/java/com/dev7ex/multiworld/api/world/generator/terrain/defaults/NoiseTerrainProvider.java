package com.dev7ex.multiworld.api.world.generator.terrain.defaults;

import com.dev7ex.multiworld.api.world.generator.noise.WorldNoiseSource;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;
import lombok.Builder;
import lombok.Getter;
import lombok.NonNull;
import lombok.experimental.Accessors;

/**
 * Represents a terrain provider that computes terrain heights
 * using a configurable noise source.
 *
 * <p>Terrain heights are determined by combining a base height
 * with the sampled noise value scaled by the configured amplitude.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Builder
@Accessors(fluent = true)
public final class NoiseTerrainProvider implements WorldTerrainProvider {

    @NonNull
    private final WorldNoiseSource noiseSource;

    @Builder.Default
    private final int baseHeight = 64;

    @Builder.Default
    private final double amplitude = 32.0d;

    /**
     * Computes the terrain height at the specified world coordinates
     * using the configured noise source.
     *
     * @param seed the generation seed
     * @param x the world x-coordinate
     * @param z the world z-coordinate
     * @return the computed terrain height
     */
    @Override
    public int computeHeight(final long seed, final int x, final int z) {
        final float noise = this.noiseSource.computeNoise(seed, x, z);
        return this.baseHeight + (int) Math.round(noise * this.amplitude);
    }

}