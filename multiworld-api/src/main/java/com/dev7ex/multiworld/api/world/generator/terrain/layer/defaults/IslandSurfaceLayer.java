package com.dev7ex.multiworld.api.world.generator.terrain.layer.defaults;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.noise.SeededTerrainNoise;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.IslandTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerContext;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Generates the distinct coastal, forest and alpine surfaces of Island.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class IslandSurfaceLayer implements GenerationLayer {

    private final IslandTerrainProvider terrain;

    public IslandSurfaceLayer(@NotNull final IslandTerrainProvider terrain) {
        this.terrain = Objects.requireNonNull(terrain);
    }

    @Override
    public void generate(@NotNull final GenerationLayerContext context) {
        final ChunkGenerationContext chunk = context.chunkContext();

        for (int x = 0; x < ChunkGenerationContext.CHUNK_SIZE; x++) {
            for (int z = 0; z < ChunkGenerationContext.CHUNK_SIZE; z++) {
                final int top = context.terrainHeight(x, z);
                final int wx = chunk.worldX(x);
                final int wz = chunk.worldZ(z);
                final long seed = chunk.seed();
                final IslandTerrainProvider.Zone zone = this.terrain.zone(seed, wx, wz, top);
                final double palette = SeededTerrainNoise.fractal(seed ^ 0xA55L, wx, wz, 18.0);
                final int subsoil = Math.max(chunk.minHeight(), top - 5);

                if (subsoil > chunk.minHeight()) {
                    chunk.chunkData().setRegion(x, chunk.minHeight(), z, x + 1, subsoil, z + 1, Material.STONE);
                }

                final boolean sand = zone == IslandTerrainProvider.Zone.BEACH || zone == IslandTerrainProvider.Zone.REEF;
                final Material base = sand ? Material.SANDSTONE
                        : zone == IslandTerrainProvider.Zone.ALPINE || zone == IslandTerrainProvider.Zone.HIGHLANDS
                        ? Material.STONE : Material.DIRT;
                if (subsoil < top) {
                    chunk.chunkData().setRegion(x, subsoil, z, x + 1, top, z + 1, base);
                }

                final Material surface = switch (zone) {
                    case DEEP_OCEAN -> palette > 0.12 ? Material.GRAVEL : Material.STONE;
                    case REEF -> palette > 0.4 ? Material.GRAVEL : Material.SAND;
                    case BEACH -> Material.SAND;
                    case COAST -> palette > 0.48 ? Material.COARSE_DIRT : Material.GRASS_BLOCK;
                    case MEADOW, FOREST -> Material.GRASS_BLOCK;
                    case HIGHLANDS -> palette > 0.22 ? Material.STONE : Material.GRASS_BLOCK;
                    case ALPINE -> palette > -0.28 ? Material.SNOW_BLOCK : Material.STONE;
                };

                chunk.chunkData().setBlock(x, top, z, surface);
            }
        }
    }
}
