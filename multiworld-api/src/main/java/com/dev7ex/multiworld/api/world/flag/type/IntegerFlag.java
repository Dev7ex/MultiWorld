package com.dev7ex.multiworld.api.world.flag.type;

import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

/** A bounded int flag. */
public abstract class IntegerFlag extends WorldFlag<Integer> {

    private final int minimum;
    private final int maximum;

    protected IntegerFlag(@NotNull final NamespacedKey key, final int defaultValue,
                        final int minimum, final int maximum, @NotNull final Material icon,
                        @NotNull final String name, @NotNull final String description) {
        super(key, Integer.class, defaultValue, icon, name, description);
        if (minimum > maximum || defaultValue < minimum || defaultValue > maximum) {
            throw new IllegalArgumentException("Invalid flag range");
        }
        this.minimum = minimum;
        this.maximum = maximum;
    }

    public final int getMinimum() { return this.minimum; }

    public final int getMaximum() { return this.maximum; }

    @Override
    protected final boolean isValid(@NotNull final Integer value) {
        return value >= this.minimum && value <= this.maximum;
    }

    @Override
    protected final Integer parse(@NotNull final String input) {
        return Integer.parseInt(input);
    }

    @Override
    protected final String format(@NotNull final Integer value) {
        return value.toString();
    }
}
