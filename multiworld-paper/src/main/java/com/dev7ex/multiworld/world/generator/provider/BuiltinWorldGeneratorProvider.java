package com.dev7ex.multiworld.world.generator.provider;

import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorProvider;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorSource;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.bukkit.generator.ChunkGenerator;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Represents a world generator provider responsible for supplying
 * built-in world generators.
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@RequiredArgsConstructor
public final class BuiltinWorldGeneratorProvider implements WorldGeneratorProvider {

    @Getter
    @NonNull
    @Accessors(fluent = true)
    private final WorldGeneratorKey key;

    @NonNull
    private final Supplier<? extends ChunkGenerator> generatorSupplier;

    @Override
    @NotNull
    public WorldGeneratorSource source() {
        return WorldGeneratorSource.BUILTIN;
    }

    @Override
    @NotNull
    public Optional<ChunkGenerator> createGenerator(@NotNull final String worldName) {
        return Optional.of(this.generatorSupplier.get());
    }

}