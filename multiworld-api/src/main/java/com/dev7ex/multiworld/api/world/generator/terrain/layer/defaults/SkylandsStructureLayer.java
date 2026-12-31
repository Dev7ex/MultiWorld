package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.noise.SeededTerrainNoise;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsFeaturePlanner;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Generates original sky sanctuaries, weathered gateways and underground
 * treasure vaults. Coordinates are clipped to the current chunk.
 */
public final class SkylandsStructureLayer implements GenerationLayer {

    private final SkylandsTerrainProvider terrain;
    private final SkylandsFeaturePlanner planner;

    public SkylandsStructureLayer(@NotNull final SkylandsTerrainProvider terrain,
                                   @NotNull final SkylandsFeaturePlanner planner) {
        this.terrain = Objects.requireNonNull(terrain);
        this.planner = Objects.requireNonNull(planner);
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunk = context.chunkContext();
        final SkylandsTerrainProvider.Island island = this.terrain.islandAt(chunk.seed(),
                chunk.worldX(8), chunk.worldZ(8));
        if (!island.present() || island.landmark() == SkylandsTerrainProvider.Landmark.NONE
                || island.elevation() + 12 >= chunk.maxHeight() || island.elevation() - 16 < chunk.minHeight()) {
            return;
        }

        final int radius = SkylandsFeaturePlanner.STRUCTURE_RADIUS;
        if (island.x() + radius < chunk.worldX(0) || island.x() - radius > chunk.worldX(15)
                || island.z() + radius < chunk.worldZ(0) || island.z() - radius > chunk.worldZ(15)) return;

        final Painter blocks = new Painter(chunk, island);
        switch (island.landmark()) {
            case SANCTUARY -> this.sanctuary(blocks);
            case ANCIENT_GATE -> this.gateway(blocks);
            case VAULT -> this.vault(blocks);
            default -> { }
        }
        for (final SkylandsFeaturePlanner.Marker marker : this.planner.markers(island)) {
            blocks.set(marker.x() - island.x(), marker.y() - island.elevation(), marker.z() - island.z(),
                    marker.type() == SkylandsFeaturePlanner.MarkerType.TREASURE ? Material.CHEST : Material.SPAWNER);
        }
    }

    private void sanctuary(final Painter p) {
        p.fill(-10, -1, -10, 10, 0, 10, Material.SMOOTH_SANDSTONE);
        p.fill(-9, 1, -9, 9, 7, 9, Material.AIR);

        for (int x = -8; x <= 8; x += 8) {
            for (int z = -8; z <= 8; z += 8) {
                if (x == 0 && z == 0) continue;
                p.fill(x, 1, z, x, 6, z, Material.QUARTZ_PILLAR);
                p.set(x, 7, z, Material.OCHRE_FROGLIGHT);
            }
        }

        p.fill(-9, 7, -9, 9, 7, -7, Material.SMOOTH_QUARTZ);
        p.fill(-9, 7, 7, 9, 7, 9, Material.SMOOTH_QUARTZ);
        p.fill(-9, 7, -6, -7, 7, 6, Material.SMOOTH_QUARTZ);
        p.fill(7, 7, -6, 9, 7, 6, Material.SMOOTH_QUARTZ);
        p.fill(-5, 8, -5, 5, 8, 5, Material.WHITE_STAINED_GLASS);
        p.fill(-2, 0, -9, 2, 0, 9, Material.CALCITE);
        p.fill(-9, 0, -2, 9, 0, 2, Material.CALCITE);
        p.set(0, 1, 0, Material.AMETHYST_BLOCK);
        p.set(0, 2, 0, Material.SEA_LANTERN);
        p.set(0, 3, 0, Material.AMETHYST_BLOCK);
        for (int x : new int[]{-9, 9}) {
            for (int z : new int[]{-9, 9}) p.set(x, 1, z, Material.CHISELED_QUARTZ_BLOCK);
        }
    }

    private void gateway(final Painter p) {
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                if (x * x + z * z <= 100) {
                    p.set(x, 0, z, (x + z) % 3 == 0 ? Material.MOSSY_STONE_BRICKS : Material.STONE_BRICKS);
                }
            }
        }
        p.fill(-7, 1, -1, -5, 7, 1, Material.STONE_BRICKS);
        p.fill(5, 1, -1, 7, 6, 1, Material.MOSSY_STONE_BRICKS);
        p.fill(-5, 7, -1, -3, 8, 1, Material.CRACKED_STONE_BRICKS);
        p.fill(3, 6, -1, 5, 8, 1, Material.STONE_BRICKS);
        p.fill(-3, 8, -1, 1, 9, 1, Material.CRACKED_STONE_BRICKS);
        p.set(-4, 6, 0, Material.SEA_LANTERN);
        p.set(6, 6, 0, Material.SEA_LANTERN);
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                if (x * x + z * z > 55 && x * x + z * z < 95
                        && SeededTerrainNoise.random(p.seed(), p.worldX(x), p.worldZ(z)) < 0.12) {
                    p.set(x, 1, z, Material.MOSSY_COBBLESTONE);
                }
            }
        }
    }

    private void vault(final Painter p) {
        // Underground chamber: walls, roof, floor and an unobstructed interior.
        p.fill(0, -13, -7, 13, -7, 7, Material.STONE_BRICKS);
        p.fill(1, -12, -6, 12, -8, 6, Material.CAVE_AIR);
        p.fill(2, -13, -5, 11, -13, 5, Material.POLISHED_DEEPSLATE);
        p.fill(0, -12, -1, 1, -9, 1, Material.CAVE_AIR);

        for (int x : new int[]{2, 11}) {
            for (int z : new int[]{-5, 5}) {
                p.fill(x, -12, z, x, -9, z, Material.CHISELED_STONE_BRICKS);
                p.set(x, -8, z, Material.SEA_LANTERN);
            }
        }

        // Surface shrine and a three-block-wide descending staircase.
        p.fill(-15, 0, -3, -11, 0, 3, Material.CHISELED_STONE_BRICKS);
        for (int x = -13; x <= 0; x++) {
            final int floor = -(x + 13);
            p.fill(x, floor, -1, x, floor, 1, Material.STONE_BRICKS);
            p.fill(x, floor + 1, -1, x, floor + 4, 1, Material.AIR);
            p.set(x, floor + 1, -2, Material.STONE_BRICKS);
            p.set(x, floor + 1, 2, Material.STONE_BRICKS);
            if ((x + 13) % 4 == 0) p.set(x, floor + 2, 2, Material.SEA_LANTERN);
        }

        p.fill(-15, 1, -3, -15, 4, -3, Material.QUARTZ_PILLAR);
        p.fill(-15, 1, 3, -15, 4, 3, Material.QUARTZ_PILLAR);
        p.fill(-15, 5, -3, -15, 5, 3, Material.SMOOTH_QUARTZ);
    }

    /** Local writer: never touches a different chunk. */
    private record Painter(ChunkGenerationContext chunk, SkylandsTerrainProvider.Island island) {

        long seed() { return this.chunk.seed(); }
        int worldX(final int x) { return this.island.x() + x; }
        int worldZ(final int z) { return this.island.z() + z; }

        void set(final int dx, final int dy, final int dz, final Material type) {
            final int x = this.worldX(dx) - this.chunk.worldX(0);
            final int y = this.island.elevation() + dy;
            final int z = this.worldZ(dz) - this.chunk.worldZ(0);
            if (x >= 0 && x < 16 && z >= 0 && z < 16
                    && y >= this.chunk.minHeight() && y < this.chunk.maxHeight()) {
                this.chunk.chunkData().setBlock(x, y, z, type);
            }
        }

        void fill(final int x1, final int y1, final int z1, final int x2, final int y2, final int z2, final Material type) {
            final int firstX = Math.max(x1, this.chunk.worldX(0) - this.island.x());
            final int lastX = Math.min(x2, this.chunk.worldX(15) - this.island.x());
            final int firstZ = Math.max(z1, this.chunk.worldZ(0) - this.island.z());
            final int lastZ = Math.min(z2, this.chunk.worldZ(15) - this.island.z());
            for (int x = firstX; x <= lastX; x++) {
                for (int z = firstZ; z <= lastZ; z++) {
                    for (int y = y1; y <= y2; y++) this.set(x, y, z, type);
                }
            }
        }
    }
}
