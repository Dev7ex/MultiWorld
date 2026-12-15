package com.dev7ex.multiworld.api.world.generator;

import org.bukkit.generator.ChunkGenerator;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * @author Dev7ex
 * @since 15.12.2026
 */
public interface WorldGeneratorProvider {

    @NotNull
    WorldGeneratorKey key();

    @NotNull
    WorldGeneratorSource source();

    @NotNull
    default String owner() {
        return this.key().namespace();
    }

    @NotNull
    Optional<ChunkGenerator> createGenerator(@NotNull final String worldName);

}