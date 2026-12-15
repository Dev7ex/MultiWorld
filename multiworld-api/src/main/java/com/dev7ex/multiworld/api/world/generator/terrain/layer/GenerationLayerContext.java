package com.dev7ex.multiworld.api.world.generator.terrain.layer;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * Represents the context provided to a terrain generation layer.
 *
 * <p>Provides access to the underlying chunk generation context
 * and the precomputed terrain heights for each chunk column.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@RequiredArgsConstructor
@Accessors(fluent = true)
public final class GenerationLayerContext {

    @NonNull
    private final ChunkGenerationContext chunkContext;

    @NonNull
    @Getter(AccessLevel.NONE)
    private final int[] terrainHeights;

    /**
     * Returns the precomputed terrain height at the specified
     * chunk-local coordinates.
     *
     * @param localX the chunk-local x-coordinate
     * @param localZ the chunk-local z-coordinate
     * @return the terrain height or {@link WorldTerrainProvider#NO_TERRAIN}
     *         if no terrain exists
     */
    public int terrainHeight(final int localX, final int localZ) {
        return this.terrainHeights[(localZ * ChunkGenerationContext.CHUNK_SIZE) + localX];
    }

    /**
     * Determines whether terrain exists at the specified
     * chunk-local coordinates.
     *
     * @param localX the chunk-local x-coordinate
     * @param localZ the chunk-local z-coordinate
     * @return {@code true} if terrain exists, otherwise {@code false}
     */
    public boolean hasTerrain(final int localX, final int localZ) {
        return this.terrainHeight(localX, localZ) != WorldTerrainProvider.NO_TERRAIN;
    }

}