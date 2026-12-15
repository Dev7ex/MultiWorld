package com.dev7ex.multiworld.api.world.generator;

import com.dev7ex.multiworld.api.module.WorldModule;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Optional;

/**
 * @author Dev7ex
 * @since 15.12.2026
 */
public interface WorldGeneratorRegistry extends WorldModule {

    void register(@NotNull final WorldGeneratorProvider provider);

    void unregister(@NotNull final WorldGeneratorKey key);

    void unregisterBySource(@NotNull final WorldGeneratorSource source);

    void unregisterByOwner(@NotNull final String owner);

    void unregisterAll();

    boolean isRegistered(@NotNull final WorldGeneratorKey key);

    @NotNull
    Optional<WorldGeneratorProvider> find(@NotNull final WorldGeneratorKey key);

    @NotNull
    Collection<WorldGeneratorProvider> getProviders();

}