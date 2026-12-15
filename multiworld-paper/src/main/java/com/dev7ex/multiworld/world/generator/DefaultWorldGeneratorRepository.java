package com.dev7ex.multiworld.world.generator;

import com.dev7ex.multicommon.api.configuration.Configuration;
import com.dev7ex.multicommon.api.configuration.ConfigurationHolder;
import com.dev7ex.multicommon.api.configuration.ConfigurationProperties;
import com.dev7ex.multicommon.api.configuration.FileConfiguration;
import com.dev7ex.multicommon.api.configuration.JsonConfiguration;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorRepository;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Represents the default repository for persistent world generator
 * configurations.
 *
 * @author Dev7ex
 * @since 14.11.2026
 */
@ConfigurationProperties(fileName = "generator.json", provider = JsonConfiguration.class)
public class DefaultWorldGeneratorRepository extends Configuration implements WorldGeneratorRepository {

    private static final String GENERATORS_PATH = "generators";

    public DefaultWorldGeneratorRepository(@NotNull final ConfigurationHolder configurationHolder) {
        super(configurationHolder);
    }

    @Override
    public void insert(@NotNull final WorldGeneratorKey key, @NotNull final FileConfiguration configuration) {
        if (this.exists(key)) {
            throw new IllegalStateException("World generator already exists: " + key);
        }

        super.getFileConfiguration().set(this.resolvePath(key), configuration);
        super.saveFile();
    }

    @Override
    public void delete(@NotNull final WorldGeneratorKey key) {
        super.getFileConfiguration().set(this.resolvePath(key), null);
        super.saveFile();
    }

    @Override
    public boolean exists(@NotNull final WorldGeneratorKey key) {
        return super.getFileConfiguration().get(this.resolvePath(key)) instanceof FileConfiguration;
    }

    @Override
    public void deleteAll() {
        super.getFileConfiguration().set(GENERATORS_PATH, null);
        super.saveFile();
    }

    @Override
    public void update(@NotNull final WorldGeneratorKey key, @NotNull final FileConfiguration configuration) {
        if (!this.exists(key)) {
            throw new IllegalStateException("Unknown world generator: " + key);
        }

        super.getFileConfiguration().set(this.resolvePath(key), configuration);
        super.saveFile();
    }

    @Override
    @NotNull
    public Optional<FileConfiguration> find(@NotNull final WorldGeneratorKey key) {
        final Object configuration = super.getFileConfiguration().get(this.resolvePath(key));

        if (!(configuration instanceof final FileConfiguration generatorConfiguration)) {
            return Optional.empty();
        }

        return Optional.of(generatorConfiguration);
    }

    @Override
    @NotNull
    public Map<WorldGeneratorKey, FileConfiguration> findAll() {
        final Map<WorldGeneratorKey, FileConfiguration> configurations = new LinkedHashMap<>();
        final Object section = super.getFileConfiguration().get(GENERATORS_PATH);

        if (!(section instanceof final FileConfiguration generators)) {
            return configurations;
        }

        for (final String identifier : generators.getKeys()) {
            WorldGeneratorKey.tryCreate(identifier).ifPresent(key ->
                    this.find(key).ifPresent(configuration ->
                            configurations.put(key, configuration)));
        }
        return configurations;
    }

    @Override
    public void cleanup() {
        final Object section = super.getFileConfiguration().get(GENERATORS_PATH);

        if (!(section instanceof final FileConfiguration generators)) {
            return;
        }

        for (final String identifier : generators.getKeys().stream().toList()) {
            if (WorldGeneratorKey.tryCreate(identifier).isEmpty()
                    || !(generators.get(identifier) instanceof FileConfiguration)) {
                generators.set(identifier, null);
            }
        }
        super.saveFile();
    }

    @NotNull
    private String resolvePath(@NotNull final WorldGeneratorKey key) {
        return GENERATORS_PATH + "." + key;
    }

}