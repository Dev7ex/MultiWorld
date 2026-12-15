package com.dev7ex.multiworld.api.world.generator;

import com.dev7ex.multicommon.api.configuration.ConfigurationBase;
import com.dev7ex.multicommon.api.configuration.FileConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;

/**
 * Represents a repository responsible for the persistent storage
 * and retrieval of world generator configurations.
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
public interface WorldGeneratorRepository extends ConfigurationBase {

    void insert(@NotNull final WorldGeneratorKey key, @NotNull final FileConfiguration configuration);

    void delete(@NotNull final WorldGeneratorKey key);

    boolean exists(@NotNull final WorldGeneratorKey key);

    void deleteAll();

    void update(@NotNull final WorldGeneratorKey key, @NotNull final FileConfiguration configuration);

    @NotNull
    Optional<FileConfiguration> find(@NotNull final WorldGeneratorKey key);

    @NotNull
    Map<WorldGeneratorKey, FileConfiguration> findAll();

    void cleanup();

}