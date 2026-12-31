package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.noise.SeededTerrainNoise;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.IslandTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * Adds submerged coral outcrops to the shallow coastal shelf.
 */
public final class OceanReefLayer implements GenerationLayer {

    private static final Material[] CORALS = {
            Material.TUBE_CORAL_BLOCK, Material.BRAIN_CORAL_BLOCK, Material.BUBBLE_CORAL_BLOCK,
            Material.FIRE_CORAL_BLOCK, Material.HORN_CORAL_BLOCK
    };

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunk = context.chunkContext();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                final int height = context.terrainHeight(x, z);
                if (height < 43 || height > IslandTerrainProvider.SEA_LEVEL - 4) continue;
                final int wx = chunk.worldX(x);
                final int wz = chunk.worldZ(z);
                if (SeededTerrainNoise.fractal(chunk.seed() ^ 0xCEEF, wx, wz, 19.0) < 0.30) continue;
                final int size = 1 + (int) (SeededTerrainNoise.random(chunk.seed() ^ 0x1EEF, wx, wz) * 3);
                final Material coral = CORALS[(int) (SeededTerrainNoise.random(chunk.seed() ^ 0x2EEF,
                        Math.floorDiv(wx, 4), Math.floorDiv(wz, 4)) * CORALS.length)];
                for (int dy = 1; dy <= size; dy++) {
                    if (height + dy >= chunk.maxHeight() || chunk.chunkData().getType(x, height + dy, z) != Material.WATER) break;
                    chunk.chunkData().setBlock(x, height + dy, z, coral);
                }
            }
        }
    }
}
