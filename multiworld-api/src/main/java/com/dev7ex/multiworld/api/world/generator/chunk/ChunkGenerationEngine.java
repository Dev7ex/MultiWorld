package com.dev7ex.multiworld.api.world.generator.chunk;

import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Coordinates chunk generation using a terrain provider and an
 * ordered collection of generation layers.
 *
 * <p>Terrain heights are computed once per chunk and shared
 * across all generation layers.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Accessors(fluent = true)
public final class ChunkGenerationEngine {

    private final WorldTerrainProvider terrainProvider;
    private final List<GenerationLayer> generationLayers;

    public ChunkGenerationEngine(@NotNull final WorldTerrainProvider terrainProvider, @NotNull final List<GenerationLayer> generationLayers) {
        this.terrainProvider = Objects.requireNonNull(terrainProvider, "terrainProvider");
        this.generationLayers = List.copyOf(generationLayers);
    }

    /**
     * Generates a chunk by computing its terrain heights and
     * executing the configured generation layers sequentially.
     *
     * @param context the chunk generation context
     */
    public void generate(@NotNull final ChunkGenerationContext context) {
        final int[] terrainHeights = this.computeTerrainHeights(context);
        final GenerationLayerContext layerContext = new GenerationLayerContext(context, terrainHeights);

        for (final GenerationLayer generationLayer : this.generationLayers) {
            generationLayer.generate(layerContext);
        }
    }

    /**
     * Computes the terrain heights for all columns within a chunk.
     *
     * @param context the chunk generation context
     * @return the computed terrain heights
     */
    @NotNull
    private int[] computeTerrainHeights(@NotNull final ChunkGenerationContext context) {
        final int chunkSize = ChunkGenerationContext.CHUNK_SIZE;
        final int[] terrainHeights = new int[chunkSize * chunkSize];

        final int minHeight = context.minHeight();
        final int maxHeight = context.maxHeight() - 1;

        for (int localZ = 0; localZ < chunkSize; localZ++) {
            for (int localX = 0; localX < chunkSize; localX++) {
                final int height = this.terrainProvider.computeHeight(
                        context.seed(),
                        context.worldX(localX),
                        context.worldZ(localZ));

                terrainHeights[(localZ * chunkSize) + localX] = height == WorldTerrainProvider.NO_TERRAIN
                        ? WorldTerrainProvider.NO_TERRAIN
                        : Math.max(minHeight, Math.min(height, maxHeight));
            }
        }

        return terrainHeights;
    }

}