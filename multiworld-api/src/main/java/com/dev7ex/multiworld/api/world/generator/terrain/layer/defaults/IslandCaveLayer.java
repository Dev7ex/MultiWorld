package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.noise.SeededTerrainNoise;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.IslandTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * Carves seed-dependent subterranean passages without breaking the seabed surface.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class IslandCaveLayer implements GenerationLayer {

    private final IslandTerrainProvider terrain;

    public IslandCaveLayer(@NotNull final IslandTerrainProvider terrain) {
        this.terrain = java.util.Objects.requireNonNull(terrain);
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunk = context.chunkContext();

        for (int x = 0; x < ChunkGenerationContext.CHUNK_SIZE; x++) {
            for (int z = 0; z < ChunkGenerationContext.CHUNK_SIZE; z++) {
                final int wx = chunk.worldX(x);
                final int wz = chunk.worldZ(z);
                final int top = context.terrainHeight(x, z);
                final boolean exposed = top > 79 && Math.hypot(wx, wz) > 24.0
                        && SeededTerrainNoise.sample(chunk.seed() ^ 0xC11FFL, wx, wz, 54.0) > 0.25
                        && (Math.abs(top - this.terrain.computeHeight(chunk.seed(), wx + 2, wz)) >= 3
                        || Math.abs(top - this.terrain.computeHeight(chunk.seed(), wx, wz + 2)) >= 3);
                final int limit = top - (exposed ? 1 : 9);
                for (int y = chunk.minHeight() + 3; y < limit; y++) {
                    if (chunk.chunkData().getType(x, y, z) != Material.STONE) {
                        continue;
                    }
                    final double tunnel = SeededTerrainNoise.sample3D(chunk.seed() ^ 0x1CA7EL, wx, y, wz, 26.0);
                    final double chambers = SeededTerrainNoise.sample3D(chunk.seed() ^ 0x2CA7EL, wx, y, wz, 17.0);
                    if (Math.abs(tunnel) < 0.12 && chambers > -0.18) {
                        chunk.chunkData().setBlock(x, y, z, y < -52 ? Material.LAVA : Material.CAVE_AIR);
                    }
                }
            }
        }
    }
}
