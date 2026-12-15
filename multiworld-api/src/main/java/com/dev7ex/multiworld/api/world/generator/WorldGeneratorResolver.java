package com.dev7ex.multiworld.api.world.generator;

import org.bukkit.generator.ChunkGenerator;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * @author Dev7ex
 * @since 15.12.2026
 */
public interface WorldGeneratorResolver {

    @NotNull
    Optional<ChunkGenerator> resolve(@NotNull final WorldGeneratorKey key, @NotNull final String worldName);

    @NotNull
    default Optional<ChunkGenerator> resolve(@NotNull final String key, @NotNull final String worldName) {
        return WorldGeneratorKey.tryCreate(key)
                .flatMap(generatorKey -> this.resolve(generatorKey, worldName));
    }

}