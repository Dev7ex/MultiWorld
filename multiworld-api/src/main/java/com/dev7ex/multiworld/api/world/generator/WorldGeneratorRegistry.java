package com.dev7ex.multiworld.api.world.generator;

import com.dev7ex.multiworld.api.module.WorldModule;
import org.bukkit.NamespacedKey;
import org.bukkit.generator.ChunkGenerator;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;

public interface WorldGeneratorRegistry extends WorldModule {

    void register(@NotNull final NamespacedKey key, @NotNull final ChunkGenerator generator);

    void unregister(@NotNull final NamespacedKey key);

    void unregisterAll();

    boolean isRegistered(@NotNull final NamespacedKey key);

    @NotNull
    Optional<ChunkGenerator> find(@NotNull final NamespacedKey key);

    @NotNull
    Map<NamespacedKey, ChunkGenerator> getGenerators();

}