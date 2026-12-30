package com.dev7ex.multiworld.api.world.generator.terrain.defaults;

import com.dev7ex.multiworld.api.world.generator.noise.SeededTerrainNoise;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;

/**
 * Generates one mountainous island surrounded by an endless ocean.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class IslandTerrainProvider implements WorldTerrainProvider {

    public static final int SEA_LEVEL = 62;
    public static final int SPAWN_SURFACE = 100;
    private static final double RADIUS = 380.0;

    @Override
    public int computeHeight(final long seed, final int x, final int z) {
        final double distance = Math.hypot(x, z);
        final double coast = SeededTerrainNoise.sample(seed ^ 0xA11CE, x, z, 90.0) * 46.0
                + SeededTerrainNoise.sample(seed ^ 0xB34C, x, z, 35.0) * 17.0;
        final double radius = Math.max(0.0, (distance + coast) / RADIUS);

        final double continentalHeight = 63.0 + 51.0 * (1.0 - radius);
        final double seabed = 32.0 + SeededTerrainNoise.sample(seed ^ 0x5EA, x, z, 110.0) * 7.0;
        final double mountains = SeededTerrainNoise.sample(seed ^ 0xA77, x, z, 90.0) * 17.0
                + SeededTerrainNoise.sample(seed ^ 0xB77, x, z, 28.0) * 6.0;
        final double inland = SeededTerrainNoise.smooth((1.0 - radius) / 0.6);
        final double shore = SeededTerrainNoise.smooth((radius - 0.93) / 0.45);
        final double terrain = SeededTerrainNoise.lerp(continentalHeight + mountains * inland, seabed, shore);

        // A small level area keeps the spawn predictable for every seed.
        final double spawnBlend = SeededTerrainNoise.smooth((distance - 8.0) / 35.0);
        return (int) Math.round(SeededTerrainNoise.lerp(SPAWN_SURFACE,
                Math.max(20.0, Math.min(118.0, terrain)), spawnBlend));
    }
}
