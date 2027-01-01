package com.dev7ex.multiworld.api.world.flag;

import com.dev7ex.multiworld.api.module.WorldModule;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/** Registry of flag definitions, not world-specific values. */
public interface WorldFlagRegistry extends WorldModule {

    void register(@NotNull final WorldFlag<?> flag);

    /** Registers a flag under the owning plugin's namespace. */
    void register(@NotNull final Plugin owner, @NotNull final WorldFlag<?> flag);

    boolean unregister(@NotNull final NamespacedKey key);

    boolean unregister(@NotNull final Plugin owner, @NotNull final NamespacedKey key);

    /** Removes definitions only; persisted values are retained. */
    void unregisterAll(@NotNull final Plugin owner);

    @NotNull
    Optional<Plugin> findOwner(@NotNull final NamespacedKey key);

    @NotNull
    Optional<WorldFlag<?>> find(@NotNull final NamespacedKey key);

    /** Built-in keys may be abbreviated; external keys must be qualified. */
    @NotNull
    Optional<WorldFlag<?>> find(@NotNull final String key);

    /** Returns a flag of this class only if the class is registered exactly once. */
    @NotNull
    <F extends WorldFlag<?>> Optional<F> find(@NotNull final Class<F> type);

    @NotNull
    List<WorldFlag<?>> getFlags();
}
