package com.dev7ex.multiworld.example;

import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorProvider;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorSource;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Accessors(fluent = true)
public final class ExampleWorldGeneratorProvider implements WorldGeneratorProvider {

    private final WorldGeneratorKey key;
    private final ExampleWorldGenerator generator = new ExampleWorldGenerator();

    public ExampleWorldGeneratorProvider(@NotNull final Plugin plugin) {
        this.key = WorldGeneratorKey.builder()
                .namespace(plugin)
                .key("example")
                .build();
    }

    @Override
    @NotNull
    public WorldGeneratorSource source() {
        return WorldGeneratorSource.API;
    }

    @Override
    @NotNull
    public Optional<ChunkGenerator> createGenerator(@NotNull final String worldName) {
        return Optional.of(this.generator.create(this.key));
    }

}