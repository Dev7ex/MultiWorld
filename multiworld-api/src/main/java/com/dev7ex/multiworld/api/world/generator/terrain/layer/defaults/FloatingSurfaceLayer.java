package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Creates grass-covered floating terrain with tapered stone undersides.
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

                final SkylandsTerrainProvider.Column column = this.terrainProvider.sample(
                        chunk.seed(), chunk.worldX(x), chunk.worldZ(z));
                final int top = context.terrainHeight(x, z);
                final int bottom = Math.max(chunk.minHeight(), top - column.thickness() + 1);
                final int dirt = Math.max(bottom, top - 3);

                if (bottom < dirt) {
                    chunk.chunkData().setRegion(x, bottom, z, x + 1, dirt, z + 1, Material.STONE);
                }
                if (dirt < top) {
                    chunk.chunkData().setRegion(x, dirt, z, x + 1, top, z + 1, Material.DIRT);
                }
                chunk.chunkData().setBlock(x, top, z, Material.GRASS_BLOCK);
            }
        }
    }
}
