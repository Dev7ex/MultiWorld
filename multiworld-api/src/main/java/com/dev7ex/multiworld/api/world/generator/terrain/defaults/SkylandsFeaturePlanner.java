package com.dev7ex.multiworld.api.world.generator.terrain.defaults;

import com.dev7ex.multiworld.api.world.generator.noise.SeededTerrainNoise;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared deterministic placement plan for terrain layers and block populators.
 * No Bukkit state is accessed here.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class SkylandsFeaturePlanner {

    public static final int STRUCTURE_RADIUS = 18;

    public enum MarkerType {
        TREASURE, GUARDIAN
    }

    public record Marker(int x, int y, int z, MarkerType type) {
    }

    public record Waterfall(int x, int z, int spillX, int spillZ, int height) {
    }

    private final SkylandsTerrainProvider terrain;

    public SkylandsFeaturePlanner(final SkylandsTerrainProvider terrain) {
        this.terrain = terrain;
    }

    public List<Marker> markers(final SkylandsTerrainProvider.Island island) {
        final int x = island.x();
        final int y = island.elevation();
        final int z = island.z();
        if (!island.present()) return List.of();

        return switch (island.landmark()) {
            case NONE -> List.of();
            case SANCTUARY -> List.of(
                    new Marker(x + 4, y + 1, z + 4, MarkerType.TREASURE),
                    new Marker(x - 4, y + 1, z + 4, MarkerType.GUARDIAN));
            case ANCIENT_GATE -> List.of(
                    new Marker(x + 3, y + 1, z + 3, MarkerType.TREASURE));
            case VAULT -> List.of(
                    new Marker(x + 9, y - 12, z - 3, MarkerType.TREASURE),
                    new Marker(x + 9, y - 12, z + 3, MarkerType.TREASURE),
                    new Marker(x + 5, y - 12, z, MarkerType.GUARDIAN));
        };
    }

    /**
     * Returns only those waterfall plans whose ray could intersect the given
     * chunk. Both the source and the falling column are world-coordinate based.
     */
    public List<Waterfall> waterfalls(final long seed, final SkylandsTerrainProvider.Island island,
                                       final int chunkX, final int chunkZ) {
        if (!island.present() || SeededTerrainNoise.random(seed ^ 0xFA11L, island.cellX(), island.cellZ()) > 0.82) {
            return List.of();
        }

        final int firstDirection = (int) (SeededTerrainNoise.random(seed ^ 0xFA12L, island.cellX(), island.cellZ()) * 4);
        final List<Waterfall> result = new ArrayList<>();
        final int count = island.giant() ? 2 : 1;

        for (int index = 0; index < count; index++) {
            final int direction = (firstDirection + 2 * index) % 4;
            final int dx = direction == 0 ? 1 : direction == 2 ? -1 : 0;
            final int dz = direction == 1 ? 1 : direction == 3 ? -1 : 0;
            final int offset = (int) Math.round((SeededTerrainNoise.random(seed ^ (0xFA13L + index),
                    island.cellX(), island.cellZ()) * 2.0 - 1.0)
                    * (dx != 0 ? island.radiusZ() : island.radiusX()) * 0.27);
            final int startX = island.x() + (dz != 0 ? offset : 0);
            final int startZ = island.z() + (dx != 0 ? offset : 0);
            final int minX = chunkX * 16;
            final int minZ = chunkZ * 16;

            if ((dx != 0 && (startZ < minZ || startZ > minZ + 15))
                    || (dz != 0 && (startX < minX || startX > minX + 15))) {
                continue;
            }

            final int max = (int) Math.ceil((dx != 0 ? island.radiusX() : island.radiusZ()) + 27);
            int previousX = startX;
            int previousZ = startZ;
            SkylandsTerrainProvider.Column previous = this.terrain.sample(seed, previousX, previousZ);

            for (int step = 1; step <= max; step++) {
                final int x = startX + dx * step;
                final int z = startZ + dz * step;
                final SkylandsTerrainProvider.Column column = this.terrain.sample(seed, x, z);
                if (!column.present()) {
                    if (previous.present() && step > 12) {
                        final boolean sourceHere = Math.floorDiv(previousX, 16) == chunkX && Math.floorDiv(previousZ, 16) == chunkZ;
                        final boolean spillHere = Math.floorDiv(x, 16) == chunkX && Math.floorDiv(z, 16) == chunkZ;
                        if (sourceHere || spillHere) {
                            result.add(new Waterfall(previousX, previousZ, x, z, previous.top()));
                        }
                    }
                    break;
                }
                previousX = x;
                previousZ = z;
                previous = column;
            }
        }

        return List.copyOf(result);
    }
}
