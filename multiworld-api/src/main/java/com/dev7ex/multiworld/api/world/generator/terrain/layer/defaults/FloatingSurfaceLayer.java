package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.noise.SeededTerrainNoise;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Builds the stratified surface and rock shell of the Skylands islands,
 * including 3D cave networks and luminous mineral pockets.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class FloatingSurfaceLayer implements GenerationLayer {

    private final SkylandsTerrainProvider terrainProvider;

    public FloatingSurfaceLayer(@NotNull final SkylandsTerrainProvider terrainProvider) {
        this.terrainProvider = Objects.requireNonNull(terrainProvider);
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunk = context.chunkContext();

        for (int x = 0; x < ChunkGenerationContext.CHUNK_SIZE; x++) {
            for (int z = 0; z < ChunkGenerationContext.CHUNK_SIZE; z++) {
                if (!context.hasTerrain(x, z)) {
                    continue;
                }

                final int worldX = chunk.worldX(x);
                final int worldZ = chunk.worldZ(z);
                final SkylandsTerrainProvider.Column column = this.terrainProvider.sample(chunk.seed(), worldX, worldZ);
                final SkylandsTerrainProvider.Island island = this.terrainProvider.islandAt(chunk.seed(), worldX, worldZ);
                final int top = context.terrainHeight(x, z);
                final int bottom = Math.max(chunk.minHeight(), top - column.thickness() + 1);
                final int dirt = Math.max(bottom, top - 4);

                if (bottom < dirt) {
                    chunk.chunkData().setRegion(x, bottom, z, x + 1, dirt, z + 1, Material.STONE);
                }
                if (dirt < top) {
                    chunk.chunkData().setRegion(x, dirt, z, x + 1, top, z + 1, Material.DIRT);
                }

                for (int y = bottom; y < dirt; y++) {
                    final double mineral = SeededTerrainNoise.sample3D(chunk.seed() ^ 0xC011L, worldX, y, worldZ, 12.0);
                    final boolean cave = y >= bottom + 3 && y <= top - 7
                            && Math.abs(SeededTerrainNoise.sample3D(chunk.seed() ^ 0xCA7EL, worldX, y, worldZ, 24.0)) < 0.16
                            && SeededTerrainNoise.sample3D(chunk.seed() ^ 0xC412L, worldX, y, worldZ, 15.0) > -0.15;

                    if (cave) {
                        chunk.chunkData().setBlock(x, y, z, Material.CAVE_AIR);
                    } else if (mineral > 0.66) {
                        chunk.chunkData().setBlock(x, y, z, Material.CALCITE);
                    } else if (mineral < -0.66) {
                        chunk.chunkData().setBlock(x, y, z, Material.TUFF);
                    } else if (mineral > 0.45 && island.zone() == SkylandsTerrainProvider.Zone.CRYSTAL_HIGHLANDS) {
                        chunk.chunkData().setBlock(x, y, z, Material.AMETHYST_BLOCK);
                    } else if (mineral < -0.45 && y - bottom < 4
                            && SeededTerrainNoise.random(chunk.seed() ^ (y * 17L), worldX, worldZ) < 0.035) {
                        chunk.chunkData().setBlock(x, y, z, Material.GLOWSTONE);
                    }
                }

                final Material surface = switch (island.zone()) {
                    case CLOUD_FOREST -> SeededTerrainNoise.sample(chunk.seed() ^ 0xC510L, worldX, worldZ, 13) > 0.1
                            ? Material.MOSS_BLOCK : Material.GRASS_BLOCK;
                    case CRYSTAL_HIGHLANDS -> top > island.elevation() + 9
                            ? Material.CALCITE : Material.GRASS_BLOCK;
                    default -> Material.GRASS_BLOCK;
                };

                chunk.chunkData().setBlock(x, top, z, surface);
            }
        }
    }
}
