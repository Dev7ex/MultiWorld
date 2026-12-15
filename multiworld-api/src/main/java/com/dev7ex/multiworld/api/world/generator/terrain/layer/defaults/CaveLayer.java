package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.noise.WorldNoiseSource;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Set;

/**
 * Represents a generation layer responsible for carving
 * underground cave systems using three-dimensional noise.
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Accessors(fluent = true)
public final class CaveLayer implements GenerationLayer {

    private final WorldNoiseSource noiseSource;
    private final Set<Material> replaceableMaterials;
    private final double width;
    private final int surfaceMargin;
    private final int lavaLevel;

    public CaveLayer(@NotNull final WorldNoiseSource noiseSource, @NotNull final Set<Material> replaceableMaterials, final double width, final int surfaceMargin, final int lavaLevel) {
        this.noiseSource = Objects.requireNonNull(noiseSource, "noiseSource");
        this.replaceableMaterials = Set.copyOf(replaceableMaterials);

        if (!Double.isFinite(width) || width <= 0.0d || width > 1.0d) {
            throw new IllegalArgumentException("Invalid cave width: " + width);
        }

        if (surfaceMargin < 0) {
            throw new IllegalArgumentException("Surface margin must not be negative");
        }

        this.width = width;
        this.surfaceMargin = surfaceMargin;
        this.lavaLevel = lavaLevel;
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunkContext = context.chunkContext();

        for (int localX = 0; localX < ChunkGenerationContext.CHUNK_SIZE; localX++) {
            for (int localZ = 0; localZ < ChunkGenerationContext.CHUNK_SIZE; localZ++) {
                if (!context.hasTerrain(localX, localZ)) {
                    continue;
                }

                final int worldX = chunkContext.worldX(localX);
                final int worldZ = chunkContext.worldZ(localZ);
                final int maxHeight = context.terrainHeight(localX, localZ) - this.surfaceMargin;

                for (int y = chunkContext.minHeight(); y <= maxHeight; y++) {
                    final Material material = chunkContext.chunkData().getType(localX, y, localZ);

                    if (!this.replaceableMaterials.contains(material)) {
                        continue;
                    }

                    final float noise = this.noiseSource.computeNoise(
                            chunkContext.seed(), worldX, y, worldZ);

                    if (Math.abs(noise) >= this.width) {
                        continue;
                    }

                    chunkContext.chunkData().setBlock(
                            localX, y, localZ,
                            y <= this.lavaLevel ? Material.LAVA : Material.CAVE_AIR);
                }
            }
        }
    }

}