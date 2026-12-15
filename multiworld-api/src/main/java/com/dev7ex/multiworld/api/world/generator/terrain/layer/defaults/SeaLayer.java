package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Represents a generation layer responsible for generating
 * oceans and other terrain-based liquid surfaces.
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Accessors(fluent = true)
public final class SeaLayer implements GenerationLayer {

    private final Material material;
    private final int level;

    public SeaLayer(@NotNull final Material material, final int level) {
        this.material = Objects.requireNonNull(material, "material");

        if (!material.isBlock()) {
            throw new IllegalArgumentException("Material must be a block");
        }

        this.level = level;
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunkContext = context.chunkContext();
        final int seaLevel = Math.min(this.level, chunkContext.maxHeight() - 1);

        if (seaLevel < chunkContext.minHeight()) {
            return;
        }

        for (int localX = 0; localX < ChunkGenerationContext.CHUNK_SIZE; localX++) {
            for (int localZ = 0; localZ < ChunkGenerationContext.CHUNK_SIZE; localZ++) {
                if (!context.hasTerrain(localX, localZ)) {
                    continue;
                }

                final int terrainHeight = context.terrainHeight(localX, localZ);

                for (int y = terrainHeight + 1; y <= seaLevel; y++) {
                    if (!chunkContext.chunkData().getType(localX, y, localZ).isAir()) {
                        continue;
                    }

                    chunkContext.chunkData().setBlock(
                            localX, y, localZ, this.material);
                }
            }
        }
    }

}