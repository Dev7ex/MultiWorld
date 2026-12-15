package com.dev7ex.multiworld.world.generator.terrain;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.module.WorldModule;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProviderFactory;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProviderRegistry;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Represents the default implementation of the world terrain provider registry.
 *
 * <p>Manages registered terrain provider factories and provides
 * access to them through their unique type identifiers.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
public final class DefaultWorldTerrainProviderRegistry extends DefaultWorldModule implements WorldTerrainProviderRegistry {

    private final Map<String, WorldTerrainProviderFactory> factories = new ConcurrentHashMap<>();

    public DefaultWorldTerrainProviderRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {

    }

    @Override
    public void onDisable() {

    }

    @Override
    public void register(@NotNull final String type, @NotNull final WorldTerrainProviderFactory factory) {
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
    public Optional<WorldTerrainProviderFactory> find(@NotNull final String type) {
        return Optional.ofNullable(this.factories.get(this.normalizeType(type)));
    }

    @Override
    @NotNull
    public Map<String, WorldTerrainProviderFactory> getFactories() {
        return Map.copyOf(this.factories);
    }

    /**
     * Normalizes the specified terrain provider type identifier.
     *
     * @param type the terrain provider type
     * @return the normalized type identifier
     * @throws IllegalArgumentException if the type is blank
     */
    @NotNull
    private String normalizeType(@NotNull final String type) {
        if (type.isBlank()) {
            throw new IllegalArgumentException("Terrain provider type must not be blank");
        }

        return type.trim().toLowerCase(Locale.ROOT);
    }

}