package com.dev7ex.multiworld.api.world.generator.terrain.defaults;

import com.dev7ex.multiworld.api.world.generator.noise.SeededTerrainNoise;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;

/**
 * Generates a seed-dependent archipelago of elevated land masses.
 * All coordinates and island descriptors are independent of chunk order.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class SkylandsTerrainProvider implements WorldTerrainProvider {

    public static final int CELL_SIZE = 416;
    public static final int SPAWN_SURFACE = 146;

    public enum Zone {
        MEADOW, GOLDEN_GROVE, BLOSSOM_GARDEN, CLOUD_FOREST, CRYSTAL_HIGHLANDS
    }

    private static final Zone[] ZONES = Zone.values();

    public enum Landmark {
        NONE, SANCTUARY, ANCIENT_GATE, VAULT
    }

    public record Island(int cellX, int cellZ, int x, int z, double radiusX, double radiusZ,
                         int elevation, Zone zone, Landmark landmark, boolean giant, boolean present) {
        public boolean origin() {
            return this.cellX == 0 && this.cellZ == 0;
        }
    }

    public record Column(int top, int thickness) {
        public boolean present() {
            return this.top != WorldTerrainProvider.NO_TERRAIN;
        }

        public int bottom() {
            return this.present() ? this.top - this.thickness + 1 : NO_TERRAIN;
        }
    }

    private static final Column EMPTY = new Column(NO_TERRAIN, 0);

    public Island islandAt(final long seed, final int x, final int z) {
        return this.island(seed, Math.floorDiv(x + CELL_SIZE / 2, CELL_SIZE),
                Math.floorDiv(z + CELL_SIZE / 2, CELL_SIZE));
    }

    public Island island(final long seed, final int cellX, final int cellZ) {
        final boolean origin = cellX == 0 && cellZ == 0;
        final boolean giant = !origin && roll(seed, cellX, cellZ, 1) < 0.11;
        final boolean present = origin || giant || roll(seed, cellX, cellZ, 2) > 0.10;
        final int offset = giant ? 11 : 27;
        final int x = cellX * CELL_SIZE + (origin ? 0 : (int) Math.round((roll(seed, cellX, cellZ, 3) * 2 - 1) * offset));
        final int z = cellZ * CELL_SIZE + (origin ? 0 : (int) Math.round((roll(seed, cellX, cellZ, 4) * 2 - 1) * offset));
        final double size = origin ? 121 : giant ? 153 + roll(seed, cellX, cellZ, 5) * 20
                : 49 + roll(seed, cellX, cellZ, 5) * 75;
        final double radiusZ = size * (0.72 + roll(seed, cellX, cellZ, 6) * 0.28);
        final int elevation = origin ? SPAWN_SURFACE : 92 + (int) (roll(seed, cellX, cellZ, 7) * 132);
        final Zone zone = origin ? Zone.MEADOW : ZONES[(int) (roll(seed, cellX, cellZ, 8) * ZONES.length)];
        final double landmarkRoll = roll(seed, cellX, cellZ, 9);
        final Landmark landmark = origin || !present ? Landmark.NONE
                : giant ? Landmark.VAULT
                : landmarkRoll < 0.28 ? Landmark.SANCTUARY
                : landmarkRoll < 0.56 ? Landmark.ANCIENT_GATE
                : landmarkRoll < 0.72 ? Landmark.VAULT : Landmark.NONE;

        return new Island(cellX, cellZ, x, z, size, radiusZ, elevation, zone, landmark, giant, present);
    }

    @Override
    public int computeHeight(final long seed, final int x, final int z) {
        return this.sample(seed, x, z).top();
    }

    public Column sample(final long seed, final int x, final int z) {
        final Island island = this.islandAt(seed, x, z);
        if (!island.present()) {
            return EMPTY;
        }

        final double dx = (double) x - island.x();
        final double dz = (double) z - island.z();
        final double distance = Math.hypot(dx, dz);
        final double edgeWarp = SeededTerrainNoise.fractal(seed ^ 0x551L, x, z, 42.0) * 15.0;
        final double radial = Math.max(0.0, Math.hypot(dx / island.radiusX(), dz / island.radiusZ())
                + edgeWarp / Math.min(island.radiusX(), island.radiusZ()));
        if (radial >= 1.0) {
            return EMPTY;
        }

        final double detail = SeededTerrainNoise.fractal(seed ^ 0x552L, x, z, 58.0) * (island.giant() ? 32.0 : 20.0);
        final double ridge = (1.0 - Math.abs(SeededTerrainNoise.sample(seed ^ 0x553L, x, z, 32.0))) * 9.0;
        final double edgeDrop = SeededTerrainNoise.smooth((radial - 0.68) / 0.32) * 14.0;
        final double profile = island.elevation() + detail + ridge - edgeDrop;
        final double plateauRadius = island.origin() ? 9.0 : island.landmark() != Landmark.NONE ? 16.0 : 0.0;
        final double blend = plateauRadius > 0.0
                ? SeededTerrainNoise.smooth((distance - plateauRadius) / 32.0) : 1.0;

        final int top = (int) Math.round(SeededTerrainNoise.lerp(island.elevation(), profile, blend));
        final double taper = Math.pow(Math.max(0.0, 1.0 - radial * radial), 1.25);
        final double thicknessDetail = SeededTerrainNoise.fractal(seed ^ 0x554L, x, z, 24.0) * 15.0;
        final int thickness = Math.max(3, (int) Math.round(4 + taper
                * ((island.giant() ? 76 : 47) + thicknessDetail)));

        return new Column(Math.max(70, Math.min(263, top)), thickness);
    }

    private static double roll(final long seed, final int x, final int z, final long salt) {
        return SeededTerrainNoise.random(seed ^ (salt * 0x9E3779B97F4A7C15L), x, z);
    }
}
