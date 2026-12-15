package com.dev7ex.multiworld.world.generator.terrain.layer;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerFactory;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerRegistry;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Represents the default implementation of the generation layer registry.
 *
 * <p>Manages registered generation layer factories and provides
 * access to them through their unique type identifiers.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
public final class DefaultGenerationLayerRegistry extends DefaultWorldModule implements GenerationLayerRegistry {

    private final Map<String, GenerationLayerFactory> factories = new ConcurrentHashMap<>();

    public DefaultGenerationLayerRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {

    }

    @Override
    public void onDisable() {

    }

    @Override
    public void register(@NotNull final String type, @NotNull final GenerationLayerFactory factory) {
        this.factories.put(this.normalizeType(type), factory);
    }

    @Override
    public void unregister(@NotNull final String type) {
        this.factories.remove(this.normalizeType(type));
    }

    @Override
    public void unregisterAll() {
        this.factories.clear();
    }

    @Override
    public boolean isRegistered(@NotNull final String type) {
        return this.factories.containsKey(this.normalizeType(type));
    }

    @Override
    @NotNull
    public Optional<GenerationLayerFactory> find(@NotNull final String type) {
        return Optional.ofNullable(this.factories.get(this.normalizeType(type)));
    }

    @Override
    @NotNull
    public Map<String, GenerationLayerFactory> getFactories() {
        return Map.copyOf(this.factories);
    }

    /**
     * Normalizes the specified generation layer type identifier.
     *
     * @param type the generation layer type
     * @return the normalized type identifier
     * @throws IllegalArgumentException if the type is blank
     */
    @NotNull
    private String normalizeType(@NotNull final String type) {
        if (type.isBlank()) {
            throw new IllegalArgumentException("Generation layer type must not be blank");
        }

        return type.trim().toLowerCase(Locale.ROOT);
    }


}