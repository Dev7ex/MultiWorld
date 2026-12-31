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
 * Seeded trees and ground plants, generated in world coordinates without
 * reading or writing any neighbouring chunk.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class LandscapeVegetationLayer implements GenerationLayer {

    public enum Style {
        NONE(null, null, 0, 0, 0.0, new Material[0]),
        MEADOW(Material.OAK_LOG, Material.OAK_LEAVES, 5, 2, 0.23,
                new Material[]{Material.SHORT_GRASS, Material.DANDELION, Material.OXEYE_DAISY, Material.CORNFLOWER}),
        OAK(Material.OAK_LOG, Material.OAK_LEAVES, 6, 3, 0.72,
                new Material[]{Material.FERN, Material.SHORT_GRASS, Material.AZURE_BLUET, Material.LILY_OF_THE_VALLEY}),
        BIRCH(Material.BIRCH_LOG, Material.BIRCH_LEAVES, 7, 2, 0.68,
                new Material[]{Material.SHORT_GRASS, Material.ALLIUM, Material.DANDELION}),
        CHERRY(Material.CHERRY_LOG, Material.CHERRY_LEAVES, 5, 3, 0.65,
                new Material[]{Material.PINK_PETALS, Material.ALLIUM, Material.OXEYE_DAISY}),
        SPRUCE(Material.SPRUCE_LOG, Material.SPRUCE_LEAVES, 8, 3, 0.42,
                new Material[]{Material.FERN, Material.SHORT_GRASS, Material.SWEET_BERRY_BUSH}),
        CRYSTAL(null, null, 0, 0, 0.0,
                new Material[]{Material.AMETHYST_BLOCK, Material.CALCITE, Material.BLUE_ORCHID});

        private final Material log;
        private final Material leaves;
        private final int height;
        private final int radius;
        private final double density;
        private final Material[] plants;

        Style(final Material log, final Material leaves, final int height, final int radius,
              final double density, final Material[] plants) {
            this.log = log;
            this.leaves = leaves;
            this.height = height;
            this.radius = radius;
            this.density = density;
            this.plants = plants;
        }
    }

    @FunctionalInterface
    public interface StyleResolver {
        Style resolve(long seed, int x, int z);
    }

    private static final int GRID = 12;
    private static final int MAX_RADIUS = 3;

    private final WorldTerrainProvider terrain;
    private final StyleResolver styles;

    public LandscapeVegetationLayer(@NotNull final WorldTerrainProvider terrain,
                                    @NotNull final StyleResolver styles) {
        this.terrain = Objects.requireNonNull(terrain);
        this.styles = Objects.requireNonNull(styles);
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunk = context.chunkContext();
        final int firstX = chunk.worldX(0);
        final int firstZ = chunk.worldZ(0);
        final int lastX = chunk.worldX(15);
        final int lastZ = chunk.worldZ(15);

        for (int gx = Math.floorDiv(firstX - MAX_RADIUS, GRID); gx <= Math.floorDiv(lastX + MAX_RADIUS, GRID); gx++) {
            for (int gz = Math.floorDiv(firstZ - MAX_RADIUS, GRID); gz <= Math.floorDiv(lastZ + MAX_RADIUS, GRID); gz++) {
                this.tree(chunk, gx, gz);
            }
        }

        for (int x = 0; x < ChunkGenerationContext.CHUNK_SIZE; x++) {
            for (int z = 0; z < ChunkGenerationContext.CHUNK_SIZE; z++) {
                if (context.hasTerrain(x, z)) {
                    this.plant(chunk, x, context.terrainHeight(x, z), z);
                }
            }
        }
    }

    private void tree(final ChunkGenerationContext chunk, final int gx, final int gz) {
        final long seed = chunk.seed();
        final int x = gx * GRID + GRID / 2 + (int) (SeededTerrainNoise.random(seed ^ 0x7EE2L, gx, gz) * 5) - 2;
        final int z = gz * GRID + GRID / 2 + (int) (SeededTerrainNoise.random(seed ^ 0x7EE3L, gx, gz) * 5) - 2;
        final Style style = this.styles.resolve(seed, x, z);
        if (style.log == null || SeededTerrainNoise.random(seed ^ 0x7EE1L, gx, gz) >= style.density) {
            return;
        }
        final int ground = this.terrain.computeHeight(seed, x, z);
        final int height = style.height + (int) (SeededTerrainNoise.random(seed ^ 0x7EE4L, gx, gz) * 3);
        if (ground < chunk.minHeight() || ground + height + 2 >= chunk.maxHeight()
                || !this.stable(seed, x, z, ground)) {
            return;
        }

        for (int dy = 1; dy <= height; dy++) {
            place(chunk, x, ground + dy, z, style.log, true);
        }
        if (style == Style.SPRUCE) {
            for (int dy = 0; dy < 6; dy++) {
                final int radius = Math.max(0, Math.min(3, (5 - dy) / 2 + 1));
                this.crown(chunk, x, ground + height - 4 + dy, z, radius, style.leaves);
            }
        } else {
            for (int dy = -2; dy <= 2; dy++) {
                final int radius = Math.max(1, style.radius - (Math.abs(dy) == 2 ? 1 : 0));
                this.crown(chunk, x, ground + height + dy, z, radius, style.leaves);
            }
        }
    }

    private void crown(final ChunkGenerationContext chunk, final int x, final int y, final int z,
                       final int radius, final Material leaves) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius + 1) {
                    place(chunk, x + dx, y, z + dz, leaves, false);
                }
            }
        }
    }

    private boolean stable(final long seed, final int x, final int z, final int height) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                final int neighbour = this.terrain.computeHeight(seed, x + dx, z + dz);
                if (neighbour == WorldTerrainProvider.NO_TERRAIN || Math.abs((long) neighbour - height) > 3) {
                    return false;
                }
            }
        }
        return true;
    }

    private void plant(final ChunkGenerationContext chunk, final int x, final int ground, final int z) {
        if (ground + 1 >= chunk.maxHeight()) return;
        final Material soil = chunk.chunkData().getType(x, ground, z);
        if (soil != Material.GRASS_BLOCK && soil != Material.MOSS_BLOCK && soil != Material.CALCITE) return;

        final int wx = chunk.worldX(x);
        final int wz = chunk.worldZ(z);
        final Style style = this.styles.resolve(chunk.seed(), wx, wz);
        if (style.plants.length == 0) return;
        final double cluster = SeededTerrainNoise.sample(chunk.seed() ^ 0x7EE5L, wx, wz, 13);
        final double chance = style == Style.CRYSTAL ? 0.015 : 0.035 + Math.max(0, cluster) * 0.15;
        if (SeededTerrainNoise.random(chunk.seed() ^ 0x7EE6L, wx, wz) >= chance) return;

        final Material plant = style.plants[(int) (SeededTerrainNoise.random(chunk.seed() ^ 0x7EE7L, wx, wz) * style.plants.length)];
        if (soil == Material.CALCITE && plant != Material.AMETHYST_BLOCK && plant != Material.CALCITE) return;

        place(chunk, wx, ground + 1, wz, plant, false);
    }

    private static void place(final ChunkGenerationContext chunk, final int wx, final int y, final int wz,
                              final Material material, final boolean trunk) {
        final int x = wx - chunk.worldX(0);
        final int z = wz - chunk.worldZ(0);
        if (x < 0 || x >= 16 || z < 0 || z >= 16 || y < chunk.minHeight() || y >= chunk.maxHeight()) return;
        final Material current = chunk.chunkData().getType(x, y, z);
        if (current.isAir() || (trunk && current.name().endsWith("_LEAVES"))) {
            chunk.chunkData().setBlock(x, y, z, material);
        }
    }
}
