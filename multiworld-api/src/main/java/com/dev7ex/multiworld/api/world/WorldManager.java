package com.dev7ex.multiworld.api.world;

import com.dev7ex.multiworld.api.world.result.WorldLifecycleResult;
import net.kyori.adventure.audience.Audience;
import org.bukkit.NamespacedKey;
import org.bukkit.WorldCreator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * @author Dev7ex
 * @since 02.11.2026
 */
public interface WorldManager {

    @Nullable
    WorldContext create(@NotNull final Audience audience, @NotNull final WorldCreator worldCreator);

    @NotNull
    WorldLifecycleResult load(@NotNull final Audience audience, @NotNull final NamespacedKey key);

    default void load(@NotNull final Audience audience, @NotNull final NamespacedKey key, @NotNull final Consumer<WorldLifecycleResult> callback) {
        callback.accept(this.load(audience, key));
    }

    @NotNull
    WorldLifecycleResult unload(@NotNull final Audience audience, @NotNull final NamespacedKey key, final boolean save);

    default void unload(@NotNull final Audience audience, @NotNull final NamespacedKey key, final boolean save, @NotNull final Consumer<WorldLifecycleResult> callback) {
        callback.accept(this.unload(audience, key, save));
    }

}