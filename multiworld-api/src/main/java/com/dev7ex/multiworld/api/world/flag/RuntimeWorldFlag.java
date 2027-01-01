package com.dev7ex.multiworld.api.world.flag;

import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

/**
 * Optional adapter for a flag backed by a native Bukkit world property.
 * Called only on the global server thread; implementations must opt in to
 * regionized support when their specific Paper/Folia API is safe there.
 */
public interface RuntimeWorldFlag<T> {

    @NotNull
    T read(@NotNull final World world);

    void apply(@NotNull final World world, @NotNull final T value);

    default boolean supportsRegionized() {
        return false;
    }
}
