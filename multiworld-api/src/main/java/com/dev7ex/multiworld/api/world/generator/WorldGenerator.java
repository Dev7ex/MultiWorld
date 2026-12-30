package com.dev7ex.multiworld.api.world.generator;

import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationContext;
import com.dev7ex.multiworld.api.world.generator.chunk.ChunkGenerationEngine;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.VoidTerrainProvider;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayer;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Represents a configurable world generator that delegates chunk generation
 * to a {@link ChunkGenerationEngine}.
 *
 * <p>Instances are constructed using the {@link Builder} and support
 * custom terrain providers, generation layers and biome providers.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Accessors(fluent = true)
public final class WorldGenerator extends ChunkGenerator {

    private final WorldGeneratorKey key;
    private final String description;

    private final ChunkGenerationEngine generationEngine;
    private final BiomeProvider biomeProvider;

    private final Long fixedSeed;
    private final SpawnPosition fixedSpawn;

    private final boolean generateDecorations;
    private final boolean generateStructures;
    private final boolean generateMobs;

    private WorldGenerator(@NotNull final Builder builder) {
        this.key = Objects.requireNonNull(builder.key, "key");
        this.description = builder.description;

        this.generationEngine = new ChunkGenerationEngine(
                builder.terrainProvider,
                List.copyOf(builder.generationLayers));

        this.biomeProvider = builder.biomeProvider;
        this.fixedSeed = builder.fixedSeed;
        this.fixedSpawn = builder.fixedSpawn;

        this.generateDecorations = builder.generateDecorations;
        this.generateStructures = builder.generateStructures;
        this.generateMobs = builder.generateMobs;
    }

    /**
     * Creates a new builder for configuring a world generator.
     *
     * @return the newly created builder
     */
    @NotNull
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public void generateNoise(@NotNull final WorldInfo worldInfo, @NotNull final Random random, final int chunkX, final int chunkZ, @NotNull final ChunkData chunkData) {
        final ChunkGenerationContext context = new ChunkGenerationContext(
                worldInfo,
                chunkData,
                random,
                this.resolveSeed(worldInfo.getSeed()),
                chunkX,
                chunkZ);

        this.generationEngine.generate(context);
    }

    @Override
    @Nullable
    public BiomeProvider getDefaultBiomeProvider(@NotNull final WorldInfo worldInfo) {
        return this.biomeProvider;
    }

    @Override
    @Nullable
    public Location getFixedSpawnLocation(@NotNull final World world, @NotNull final Random random) {
        if (this.fixedSpawn == null) {
            return super.getFixedSpawnLocation(world, random);
        }

        return new Location(world, this.fixedSpawn.x() + 0.5,
                this.fixedSpawn.y(), this.fixedSpawn.z() + 0.5);
    }

    /**
     * A fixed spawn position. The y coordinate represents the player's feet.
     */
    public record SpawnPosition(int x, int y, int z) {
    }

    /**
     * Resolves the seed used for custom chunk generation.
     *
     * @param worldSeed the original world seed
     * @return the configured fixed seed or the original world seed
     */
    public long resolveSeed(final long worldSeed) {
        return this.fixedSeed != null ? this.fixedSeed : worldSeed;
    }

    @Override
    public boolean shouldGenerateNoise() {
        return false;
    }

    @Override
    public boolean shouldGenerateSurface() {
        return false;
    }

    @Override
    public boolean shouldGenerateBedrock() {
        return false;
    }

    @Override
    public boolean shouldGenerateCaves() {
        return false;
    }

    @Override
    public boolean shouldGenerateDecorations() {
        return this.generateDecorations;
    }

    @Override
    public boolean shouldGenerateStructures() {
        return this.generateStructures;
    }

    @Override
    public boolean shouldGenerateMobs() {
        return this.generateMobs;
    }

    /**
     * Provides a fluent API for constructing world generator instances.
     *
     * <p>Generation layers are executed in their registration order.</p>
     */
    public static final class Builder {

        private WorldGeneratorKey key;
        private String description = "";

        private WorldTerrainProvider terrainProvider = new VoidTerrainProvider();
        private final List<GenerationLayer> generationLayers = new ArrayList<>();

        private BiomeProvider biomeProvider;
        private Long fixedSeed;
        private SpawnPosition fixedSpawn;

        private boolean generateDecorations;
        private boolean generateStructures;
        private boolean generateMobs = true;

        private Builder() {
        }

        @NotNull
        public Builder key(@NotNull final WorldGeneratorKey key) {
            this.key = Objects.requireNonNull(key, "key");
            return this;
        }

        @NotNull
        public Builder description(@NotNull final String description) {
            this.description = Objects.requireNonNull(description, "description");
            return this;
        }

        @NotNull
        public Builder terrainProvider(@NotNull final WorldTerrainProvider terrainProvider) {
            this.terrainProvider = Objects.requireNonNull(terrainProvider, "terrainProvider");
            return this;
        }

        @NotNull
        public Builder generationLayer(@NotNull final GenerationLayer generationLayer) {
            this.generationLayers.add(Objects.requireNonNull(generationLayer, "generationLayer"));
            return this;
        }

        @NotNull
        public Builder generationLayers(@NotNull final List<GenerationLayer> generationLayers) {
            this.generationLayers.addAll(List.copyOf(generationLayers));
            return this;
        }

        @NotNull
        public Builder biomeProvider(@Nullable final BiomeProvider biomeProvider) {
            this.biomeProvider = biomeProvider;
            return this;
        }

        @NotNull
        public Builder fixedSeed(@Nullable final Long fixedSeed) {
            this.fixedSeed = fixedSeed;
            return this;
        }

        /**
         * Sets the initial spawn location without accessing generated chunks.
         *
         * @param x the spawn block x-coordinate
         * @param y the spawn feet y-coordinate
         * @param z the spawn block z-coordinate
         * @return this builder
         */
        @NotNull
        public Builder fixedSpawn(final int x, final int y, final int z) {
            this.fixedSpawn = new SpawnPosition(x, y, z);
            return this;
        }

        @NotNull
        public Builder generateDecorations(final boolean generateDecorations) {
            this.generateDecorations = generateDecorations;
            return this;
        }

        @NotNull
        public Builder generateStructures(final boolean generateStructures) {
            this.generateStructures = generateStructures;
            return this;
        }

        @NotNull
        public Builder generateMobs(final boolean generateMobs) {
            this.generateMobs = generateMobs;
            return this;
        }

        /**
         * Constructs a world generator using the configured properties.
         *
         * @return the configured world generator
         * @throws NullPointerException if no generator key has been configured
         */
        @NotNull
        public WorldGenerator build() {
            return new WorldGenerator(this);
        }

    }

}
