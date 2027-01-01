package com.dev7ex.multiworld.api.world.flag.profile;

import com.dev7ex.multiworld.api.world.flag.WorldFlags;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * An immutable named template containing explicit flags only.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public record WorldFlagProfile(@NotNull String name, @NotNull WorldFlags flags) {

    public WorldFlagProfile {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(flags, "flags");
        if (!name.matches("[a-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid profile name: " + name);
        }
    }

}
