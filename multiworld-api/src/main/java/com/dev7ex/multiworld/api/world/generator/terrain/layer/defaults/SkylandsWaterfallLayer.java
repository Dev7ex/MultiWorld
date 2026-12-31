package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsFeaturePlanner;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import org.bukkit.Material;
import org.bukkit.block.data.Levelled;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Places water sources on island cliffs and falling water in the adjacent void.
 */
public final class SkylandsWaterfallLayer implements GenerationLayer {

    private final SkylandsTerrainProvider terrain;
    private final SkylandsFeaturePlanner planner;

    public SkylandsWaterfallLayer(@NotNull final SkylandsTerrainProvider terrain,
                                   @NotNull final SkylandsFeaturePlanner planner) {
        this.terrain = Objects.requireNonNull(terrain);
        this.planner = Objects.requireNonNull(planner);
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunk = context.chunkContext();
        final int half = SkylandsTerrainProvider.CELL_SIZE / 2;
        final int size = SkylandsTerrainProvider.CELL_SIZE;
        final int firstCellX = Math.floorDiv(chunk.worldX(0) + half - 2, size);
        final int lastCellX = Math.floorDiv(chunk.worldX(15) + half + 2, size);
        final int firstCellZ = Math.floorDiv(chunk.worldZ(0) + half - 2, size);
        final int lastCellZ = Math.floorDiv(chunk.worldZ(15) + half + 2, size);

        for (int cx = firstCellX; cx <= lastCellX; cx++) {
            for (int cz = firstCellZ; cz <= lastCellZ; cz++) {
                final SkylandsTerrainProvider.Island island = this.terrain.island(chunk.seed(), cx, cz);
                for (final SkylandsFeaturePlanner.Waterfall fall : this.planner.waterfalls(
                        chunk.seed(), island, chunk.chunkX(), chunk.chunkZ())) {
                    this.place(chunk, fall);
                }
            }
        }
    }

    private void place(final ChunkGenerationContext chunk, final SkylandsFeaturePlanner.Waterfall fall) {
        final int x = fall.x() - chunk.worldX(0);
        final int z = fall.z() - chunk.worldZ(0);
        final int spillX = fall.spillX() - chunk.worldX(0);
        final int spillZ = fall.spillZ() - chunk.worldZ(0);
        final int top = Math.min(fall.height() + 1, chunk.maxHeight() - 1);

        if (inside(x, z) && top >= chunk.minHeight()) {
            chunk.chunkData().setBlock(x, top, z, Material.WATER);
        }

        if (inside(spillX, spillZ)) {
            final Levelled falling = (Levelled) Material.WATER.createBlockData();
            falling.setLevel(8);
            for (int y = top; y >= chunk.minHeight(); y--) {
                if (!chunk.chunkData().getType(spillX, y, spillZ).isAir()) break;
                chunk.chunkData().setBlock(spillX, y, spillZ, falling);
            }
        }
    }

    private static boolean inside(final int x, final int z) {
        return x >= 0 && x < 16 && z >= 0 && z < 16;
    }
}
