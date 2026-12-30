package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.noise.SeededTerrainNoise;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Generates seed-dependent oak trees without accessing neighbouring chunks.
 * Each chunk calculates intersecting trees in world coordinates and writes
 * only the blocks that belong to its own chunk.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class OakTreeLayer implements GenerationLayer {

    private static final int CROWN_RADIUS = 2;

    private final WorldTerrainProvider terrainProvider;
    private final int minimumHeight;
    private final int maximumHeight;
    private final int spacing;
    private final double density;

    public OakTreeLayer(@NotNull final WorldTerrainProvider terrainProvider,
                        final int minimumHeight, final int maximumHeight,
                        final int spacing, final double density) {
        this.terrainProvider = Objects.requireNonNull(terrainProvider);
        if (minimumHeight > maximumHeight || spacing < 8
                || !Double.isFinite(density) || density < 0.0 || density > 1.0) {
            throw new IllegalArgumentException("Invalid tree generation settings");
        }
        this.minimumHeight = minimumHeight;
        this.maximumHeight = maximumHeight;
        this.spacing = spacing;
        this.density = density;
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunk = context.chunkContext();
        final int firstX = chunk.worldX(0);
        final int firstZ = chunk.worldZ(0);
        final int lastX = chunk.worldX(15);
        final int lastZ = chunk.worldZ(15);

        // Visit all grid cells whose trees could extend into this chunk.
        for (int cellX = Math.floorDiv(firstX - CROWN_RADIUS, this.spacing);
             cellX <= Math.floorDiv(lastX + CROWN_RADIUS, this.spacing); cellX++) {
            for (int cellZ = Math.floorDiv(firstZ - CROWN_RADIUS, this.spacing);
                 cellZ <= Math.floorDiv(lastZ + CROWN_RADIUS, this.spacing); cellZ++) {
                this.generateTree(chunk, cellX, cellZ);
            }
        }
    }

    private void generateTree(@NotNull final ChunkGenerationContext chunk, final int cellX, final int cellZ) {
        final long seed = chunk.seed();
        if (SeededTerrainNoise.random(seed ^ 0x7EE1L, cellX, cellZ) >= this.density) {
            return;
        }

        final int x = cellX * this.spacing + this.spacing / 2
                + (int) (SeededTerrainNoise.random(seed ^ 0x7EE2L, cellX, cellZ) * 5.0) - 2;
        final int z = cellZ * this.spacing + this.spacing / 2
                + (int) (SeededTerrainNoise.random(seed ^ 0x7EE3L, cellX, cellZ) * 5.0) - 2;

        // Leave the initial spawn area clear.
        if (Math.hypot(x, z) < 15.0) {
            return;
        }

        final int ground = this.terrainProvider.computeHeight(seed, x, z);
        final int trunk = 4 + (int) (SeededTerrainNoise.random(seed ^ 0x7EE4L, cellX, cellZ) * 3.0);

        if (ground < this.minimumHeight || ground > this.maximumHeight
                || ground < chunk.minHeight() || ground + trunk + 1 >= chunk.maxHeight()
                || !this.hasStableGround(seed, x, z, ground)) {
            return;
        }

        for (int y = ground + 1; y <= ground + trunk; y++) {
            this.place(chunk, x, y, z, Material.OAK_LOG);
        }

        for (int dy = -2; dy <= 1; dy++) {
            final int radius = dy == 1 ? 1 : CROWN_RADIUS;
            final int y = ground + trunk + dy;

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) == radius && Math.abs(dz) == radius) {
                        continue;
                    }
                    this.place(chunk, x + dx, y, z + dz, Material.OAK_LEAVES);
                }
            }
        }
    }

    private boolean hasStableGround(final long seed, final int x, final int z, final int height) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                final int neighbour = this.terrainProvider.computeHeight(seed, x + dx, z + dz);
                if (neighbour == WorldTerrainProvider.NO_TERRAIN || Math.abs((long) neighbour - height) > 3) {
                    return false;
                }
            }
        }
        return true;
    }

    private void place(@NotNull final ChunkGenerationContext chunk, final int worldX, final int y,
                       final int worldZ, @NotNull final Material material) {
        final int x = worldX - chunk.worldX(0);
        final int z = worldZ - chunk.worldZ(0);

        if (x < 0 || x >= ChunkGenerationContext.CHUNK_SIZE
                || z < 0 || z >= ChunkGenerationContext.CHUNK_SIZE
                || y < chunk.minHeight() || y >= chunk.maxHeight()) {
            return;
        }

        final Material existing = chunk.chunkData().getType(x, y, z);
        if (existing.isAir() || (material == Material.OAK_LOG && existing == Material.OAK_LEAVES)) {
            chunk.chunkData().setBlock(x, y, z, material);
        }
    }
}
