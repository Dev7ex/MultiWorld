package com.dev7ex.multiworld.api;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

public interface MultiWorldApiConfiguration {

    @NotNull
    Component getPrefix();

    /** Explicit global flag overrides, separate from a flag definition's default. */
    @NotNull
    default com.dev7ex.multiworld.api.world.flag.WorldFlags getFlagDefaults() {
        return com.dev7ex.multiworld.api.world.flag.WorldFlags.EMPTY;
    }

}
