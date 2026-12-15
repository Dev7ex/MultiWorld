package com.dev7ex.multiworld.world.generator.provider;

import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorProvider;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorSource;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Optional;

/**
 * Represents a world generator provider backed by an external Bukkit plugin.
 *
 * <p>Delegates generator creation to the owning plugin through its
 * default world generator implementation.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Accessors(fluent = true)
public final class PluginWorldGeneratorProvider implements WorldGeneratorProvider {

    private final Plugin plugin;
    private final WorldGeneratorKey key;

    public PluginWorldGeneratorProvider(@NotNull final Plugin plugin, @NotNull final String generatorName) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.key = WorldGeneratorKey.builder()
                .namespace(plugin)
                .key(generatorName)
                .build();
    }

    @Override
    @NotNull
    public WorldGeneratorSource source() {
        return WorldGeneratorSource.EXTERNAL;
    }

    @Override
    @NotNull
    public String owner() {
        return this.plugin.getName();
    }

    @Override
    @NotNull
    public Optional<ChunkGenerator> createGenerator(@NotNull final String worldName) {
        if (!this.plugin.isEnabled()) {
            return Optional.empty();
        }

        return Optional.ofNullable(this.plugin.getDefaultWorldGenerator(worldName, this.key.key()));
    }

}