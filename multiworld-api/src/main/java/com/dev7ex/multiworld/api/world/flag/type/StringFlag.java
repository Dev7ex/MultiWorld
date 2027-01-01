package com.dev7ex.multiworld.api.world.flag.type;

import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

/** A case-preserving string flag. Subclasses may add validation. */
public abstract class StringFlag extends WorldFlag<String> {

    private final int maximumLength;

    protected StringFlag(@NotNull final NamespacedKey key, @NotNull final String defaultValue,
                         final int maximumLength, @NotNull final Material icon,
                         @NotNull final String name, @NotNull final String description) {
        super(key, String.class, defaultValue, icon, name, description);
        if (maximumLength < 0 || defaultValue.length() > maximumLength) {
            throw new IllegalArgumentException("Invalid flag length");
        }
        this.maximumLength = maximumLength;
    }

    @Override
    protected boolean isValid(@NotNull final String value) {
        return value.length() <= this.maximumLength;
    }

    @Override
    protected final String parse(@NotNull final String input) {
        return input;
    }

    @Override
    protected final String format(@NotNull final String value) {
        return value;
    }
}
