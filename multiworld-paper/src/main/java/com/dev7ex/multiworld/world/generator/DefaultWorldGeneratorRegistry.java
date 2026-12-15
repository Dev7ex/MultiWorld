package com.dev7ex.multiworld.world.generator;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorRegistry;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import org.bukkit.NamespacedKey;
import org.bukkit.generator.ChunkGenerator;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class DefaultWorldGeneratorRegistry extends DefaultWorldModule implements WorldGeneratorRegistry {

    private final Map<NamespacedKey, ChunkGenerator> generators = new ConcurrentHashMap<>();

    public DefaultWorldGeneratorRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {
    }

    @Override
    public void onDisable() {
        this.unregisterAll();
    }

    @Override
    public void register(@NotNull final NamespacedKey key, @NotNull final ChunkGenerator generator) {
        if (this.generators.putIfAbsent(key, generator) != null) {
            throw new IllegalArgumentException("Generator already registered: " + key);
        }
    }

    @Override
    public void unregister(@NotNull final NamespacedKey key) {
        this.generators.remove(key);
    }

    @Override
    public void unregisterAll() {
        this.generators.clear();
    }

    @Override
    public boolean isRegistered(@NotNull final NamespacedKey key) {
        return this.generators.containsKey(key);
    }

    @Override
    @NotNull
    public Optional<ChunkGenerator> find(@NotNull final NamespacedKey key) {
        return Optional.ofNullable(this.generators.get(key));
    }

    @Override
    @NotNull
    public Map<NamespacedKey, ChunkGenerator> getGenerators() {
        return Map.copyOf(this.generators);
    }

}