package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerCondition;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Represents a generation layer responsible for generating
 * terrain surface and underground block layers.
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Accessors(fluent = true)
public final class SurfaceLayer implements GenerationLayer {

    private final List<BlockLayer> blockLayers;
    private final GenerationLayerCondition condition;

    public SurfaceLayer(@NotNull final List<BlockLayer> blockLayers, @NotNull final GenerationLayerCondition condition) {
        this.blockLayers = List.copyOf(blockLayers);
        this.condition = Objects.requireNonNull(condition, "condition");
    }

    public SurfaceLayer(@NotNull final List<BlockLayer> blockLayers) {
        this(blockLayers, GenerationLayerCondition.ALWAYS);
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunkContext = context.chunkContext();

        for (int localX = 0; localX < ChunkGenerationContext.CHUNK_SIZE; localX++) {
            for (int localZ = 0; localZ < ChunkGenerationContext.CHUNK_SIZE; localZ++) {
                if (!context.hasTerrain(localX, localZ)
                        || !this.condition.matches(context, localX, localZ)) {
                    continue;
                }

                int currentHeight = context.terrainHeight(localX, localZ);

                for (final BlockLayer blockLayer : this.blockLayers) {
                    if (currentHeight < chunkContext.minHeight()) {
                        break;
                    }

                    final int minimumHeight = blockLayer.thickness() == -1
                            ? chunkContext.minHeight()
                            : (int) Math.max(chunkContext.minHeight(),
                            (long) currentHeight - blockLayer.thickness() + 1);

                    chunkContext.chunkData().setRegion(
                            localX, minimumHeight, localZ,
                            localX + 1, currentHeight + 1, localZ + 1,
                            blockLayer.material());

                    currentHeight = minimumHeight - 1;
                }
            }
        }
    }

    /**
     * Represents an individual material layer within a terrain surface.
     *
     * @param material the block material
     * @param thickness the layer thickness or -1 for unlimited thickness
     */
    public record BlockLayer(@NotNull Material material, int thickness) {

        public BlockLayer {
            Objects.requireNonNull(material, "material");

            if (!material.isBlock()) {
                throw new IllegalArgumentException("Material must be a block");
            }

            if (thickness != -1 && thickness <= 0) {
                throw new IllegalArgumentException("Invalid layer thickness: " + thickness);
            }
        }

    }

}