package com.dev7ex.multiworld.api.world.generator.chunk;

import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.bukkit.generator.ChunkGenerator.ChunkData;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

/**
 * Represents the context of an individual chunk generation operation.
 *
 * <p>Provides access to the world information, chunk data, generation
 * seed, random source and chunk coordinates.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@RequiredArgsConstructor
@Accessors(fluent = true)
public final class ChunkGenerationContext {

    public static final int CHUNK_SIZE = 16;

    @NonNull
    private final WorldInfo worldInfo;

    @NonNull
    private final ChunkData chunkData;

    @NonNull
    private final Random random;

    private final long seed;
    private final int chunkX;
    private final int chunkZ;

    /**
     * Returns the minimum inclusive generation height.
     *
     * @return the minimum generation height
     */
    public int minHeight() {
        return this.chunkData.getMinHeight();
    }

    /**
     * Returns the maximum exclusive generation height.
     *
     * @return the maximum generation height
     */
    public int maxHeight() {
        return this.chunkData.getMaxHeight();
    }

    /**
     * Converts a chunk-local x-coordinate into a world coordinate.
     *
     * @param localX the chunk-local x-coordinate
     * @return the corresponding world x-coordinate
     */
    public int worldX(final int localX) {
        return (this.chunkX * CHUNK_SIZE) + localX;
    }

    /**
     * Converts a chunk-local z-coordinate into a world coordinate.
     *
     * @param localZ the chunk-local z-coordinate
     * @return the corresponding world z-coordinate
     */
    public int worldZ(final int localZ) {
        return (this.chunkZ * CHUNK_SIZE) + localZ;
    }

}