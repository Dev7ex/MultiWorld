package com.dev7ex.multiworld.api.world.generator.terrain.defaults;

import com.dev7ex.multiworld.api.world.generator.noise.SeededTerrainNoise;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;

/**
 * Generates isolated, irregular floating islands with seed-dependent elevations.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class SkylandsTerrainProvider implements WorldTerrainProvider {

    public static final int CELL_SIZE = 192;
    public static final int SPAWN_SURFACE = 100;

    /** An absent column has no surface or thickness. */
    public record Column(int top, int thickness) {
        public boolean present() {
            return this.top != WorldTerrainProvider.NO_TERRAIN;
        }
    }

    private static final Column EMPTY = new Column(NO_TERRAIN, 0);

    @Override
    public int computeHeight(final long seed, final int x, final int z) {
        return this.sample(seed, x, z).top();
    }

    public Column sample(final long seed, final int x, final int z) {
        final int cellX = Math.floorDiv(x + CELL_SIZE / 2, CELL_SIZE);
        final int cellZ = Math.floorDiv(z + CELL_SIZE / 2, CELL_SIZE);
        final boolean origin = cellX == 0 && cellZ == 0;

        if (!origin && SeededTerrainNoise.random(seed ^ 0x51L, cellX, cellZ) < 0.12) {
            return EMPTY;
        }

        final double offsetX = origin ? 0.0
                : (SeededTerrainNoise.random(seed ^ 0x52L, cellX, cellZ) - 0.5) * 28.0;
        final double offsetZ = origin ? 0.0
                : (SeededTerrainNoise.random(seed ^ 0x53L, cellX, cellZ) - 0.5) * 28.0;
        final double radius = origin ? 66.0
                : 38.0 + SeededTerrainNoise.random(seed ^ 0x54L, cellX, cellZ) * 25.0;

        final double dx = x - ((double) cellX * CELL_SIZE + offsetX);
        final double dz = z - ((double) cellZ * CELL_SIZE + offsetZ);
        final double distance = Math.hypot(dx, dz);

        // Even at maximum radius and distortion, islands stay inside their cell.
        final double edge = SeededTerrainNoise.sample(seed ^ 0x55L, x, z, 29.0) * 9.0;
        final double normalized = Math.max(0.0, (distance + edge) / radius);

        if (normalized >= 1.0) {
            return EMPTY;
        }

        final int base = origin ? SPAWN_SURFACE
                : 81 + (int) (SeededTerrainNoise.random(seed ^ 0x56L, cellX, cellZ) * 21.0);
        final double detail = SeededTerrainNoise.sample(seed ^ 0x57L, x, z, 26.0) * 7.0
                + SeededTerrainNoise.sample(seed ^ 0x58L, x, z, 9.0) * 2.5;
        final double profile = base + (1.0 - normalized) * 7.0 + detail;
        final double spawnBlend = origin
                ? SeededTerrainNoise.smooth((distance - 8.0) / 19.0) : 1.0;

        final int top = (int) Math.round(SeededTerrainNoise.lerp(SPAWN_SURFACE, profile, spawnBlend));
        final double underside = Math.pow(1.0 - normalized * normalized, 1.45);
        final int thickness = Math.max(2, (int) Math.round(3.0 + underside * 31.0
                + SeededTerrainNoise.sample(seed ^ 0x59L, x, z, 16.0) * underside * 6.0));

        return new Column(top, thickness);
    }
}
