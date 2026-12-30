package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Generates a small spawn platform at the world origin, even without terrain.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class SpawnPlatformLayer implements GenerationLayer {

    private final Material material;
    private final int height;
    private final int radius;

    public SpawnPlatformLayer(@NotNull final Material material, final int height, final int radius) {
        this.material = Objects.requireNonNull(material);
        if (!material.isBlock() || material.isAir() || radius < 0) {
            throw new IllegalArgumentException("Invalid spawn platform");
        }
        this.height = height;
        this.radius = radius;
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunk = context.chunkContext();

        if (this.height < chunk.minHeight() || this.height >= chunk.maxHeight()) {
            return;
        }

        for (int x = 0; x < ChunkGenerationContext.CHUNK_SIZE; x++) {
            for (int z = 0; z < ChunkGenerationContext.CHUNK_SIZE; z++) {
                if (Math.abs((long) chunk.worldX(x)) <= this.radius
                        && Math.abs((long) chunk.worldZ(z)) <= this.radius) {
                    chunk.chunkData().setBlock(x, this.height, z, this.material);
                }
            }
        }
    }
}
