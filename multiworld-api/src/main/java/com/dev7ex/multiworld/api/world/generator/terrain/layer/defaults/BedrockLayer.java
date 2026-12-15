package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Random;

/**
 * Represents a generation layer responsible for generating
 * the bottom foundation of a world.
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Accessors(fluent = true)
public final class BedrockLayer implements GenerationLayer {

    private final Material material;
    private final int thickness;
    private final boolean rough;

    public BedrockLayer(@NotNull final Material material, final int thickness, final boolean rough) {
        this.material = Objects.requireNonNull(material, "material");

        if (!material.isBlock()) {
            throw new IllegalArgumentException("Material must be a block");
        }

        if (thickness <= 0) {
            throw new IllegalArgumentException("Thickness must be positive");
        }

        this.thickness = thickness;
        this.rough = rough;
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunkContext = context.chunkContext();
        final Random random = new Random(chunkContext.seed()
                ^ (chunkContext.chunkX() * 341873128712L)
                ^ (chunkContext.chunkZ() * 132897987541L)
                ^ 0xBED0C5L);

        final int minHeight = chunkContext.minHeight();

        for (int localX = 0; localX < ChunkGenerationContext.CHUNK_SIZE; localX++) {
            for (int localZ = 0; localZ < ChunkGenerationContext.CHUNK_SIZE; localZ++) {
                if (!context.hasTerrain(localX, localZ)) {
                    continue;
                }

                final int thickness = Math.min(this.thickness,
                        context.terrainHeight(localX, localZ) - minHeight + 1);

                for (int offset = 0; offset < thickness; offset++) {
                    if (this.rough && offset > 0
                            && random.nextInt(thickness) < offset) {
                        continue;
                    }

                    chunkContext.chunkData().setBlock(
                            localX, minHeight + offset, localZ, this.material);
                }
            }
        }
    }

}