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
import java.util.Set;

/**
 * Represents a generation layer responsible for distributing
 * underground ore deposits within a configurable height range.
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Accessors(fluent = true)
public final class OreLayer implements GenerationLayer {

    private final Material material;
    private final Set<Material> replaceableMaterials;
    private final int attempts;
    private final int size;
    private final int minHeight;
    private final int maxHeight;

    public OreLayer(@NotNull final Material material, @NotNull final Set<Material> replaceableMaterials, final int attempts, final int size, final int minHeight, final int maxHeight) {
        this.material = Objects.requireNonNull(material, "material");
        this.replaceableMaterials = Set.copyOf(replaceableMaterials);

        if (!material.isBlock()) {
            throw new IllegalArgumentException("Material must be a block");
        }

        if (attempts < 0) {
            throw new IllegalArgumentException("Attempts must not be negative");
        }

        if (size <= 0) {
            throw new IllegalArgumentException("Size must be positive");
        }

        if (minHeight > maxHeight) {
            throw new IllegalArgumentException("Invalid height range");
        }

        this.attempts = attempts;
        this.size = size;
        this.minHeight = minHeight;
        this.maxHeight = maxHeight;
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunkContext = context.chunkContext();

        final int minHeight = Math.max(this.minHeight, chunkContext.minHeight());
        final int maxHeight = Math.min(this.maxHeight, chunkContext.maxHeight() - 1);

        if (minHeight > maxHeight) {
            return;
        }

        final Random random = new Random(chunkContext.seed()
                ^ (chunkContext.chunkX() * 341873128712L)
                ^ (chunkContext.chunkZ() * 132897987541L)
                ^ this.material.name().hashCode());

        for (int attempt = 0; attempt < this.attempts; attempt++) {
            final int localX = random.nextInt(ChunkGenerationContext.CHUNK_SIZE);
            final int localZ = random.nextInt(ChunkGenerationContext.CHUNK_SIZE);
            final int y = minHeight + random.nextInt(maxHeight - minHeight + 1);

            this.generateVein(context, random, localX, y, localZ, minHeight, maxHeight);
        }
    }

    private void generateVein(@NotNull final GenerationLayerContext context, @NotNull final Random random, final int startX, final int startY, final int startZ, final int minHeight, final int maxHeight) {
        final ChunkGenerationContext chunkContext = context.chunkContext();

        int localX = startX;
        int localZ = startZ;
        int y = startY;

        for (int index = 0; index < this.size; index++) {
            if (context.hasTerrain(localX, localZ)
                    && y <= context.terrainHeight(localX, localZ)) {

                final Material material = chunkContext.chunkData().getType(localX, y, localZ);

                if (this.replaceableMaterials.contains(material)) {
                    chunkContext.chunkData().setBlock(localX, y, localZ, this.material);
                }
            }

            switch (random.nextInt(6)) {
                case 0 -> localX++;
                case 1 -> localX--;
                case 2 -> y++;
                case 3 -> y--;
                case 4 -> localZ++;
                case 5 -> localZ--;
            }

            if (localX < 0 || localX >= ChunkGenerationContext.CHUNK_SIZE
                    || localZ < 0 || localZ >= ChunkGenerationContext.CHUNK_SIZE
                    || y < minHeight || y > maxHeight) {
                break;
            }
        }
    }

}