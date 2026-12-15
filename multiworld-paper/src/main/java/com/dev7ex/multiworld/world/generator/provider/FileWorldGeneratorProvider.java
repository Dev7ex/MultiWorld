package com.dev7ex.multiworld.world.generator.provider;

import com.dev7ex.multiworld.api.world.generator.WorldGeneratorFactory;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorProvider;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorRepository;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorSource;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.bukkit.generator.ChunkGenerator;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Represents a world generator provider backed by a persistent
 * generator configuration.
 *
 * <p>Retrieves the generator configuration from the
 * {@link WorldGeneratorRepository} and delegates generator
 * construction to the {@link WorldGeneratorFactory}.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@RequiredArgsConstructor
public final class FileWorldGeneratorProvider implements WorldGeneratorProvider {

    @Getter
    @NonNull
    @Accessors(fluent = true)
    private final WorldGeneratorKey key;

    @NonNull
    private final WorldGeneratorFactory generatorFactory;

    @NonNull
    private final WorldGeneratorRepository generatorRepository;

    @Override
    @NotNull
    public WorldGeneratorSource source() {
        return WorldGeneratorSource.FILE;
    }

    @Override
    @NotNull
    public Optional<ChunkGenerator> createGenerator(@NotNull final String worldName) {
        return this.generatorRepository.find(this.key)
                .map(configuration -> this.generatorFactory.create(this.key, configuration));
    }

}