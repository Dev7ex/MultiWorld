package com.dev7ex.multiworld.api.world.flag.type;

import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

/** A bounded long flag. */
public abstract class LongFlag extends WorldFlag<Long> {

    private final long minimum;
    private final long maximum;

    protected LongFlag(@NotNull final NamespacedKey key, final long defaultValue,
                        final long minimum, final long maximum, @NotNull final Material icon,
                        @NotNull final String name, @NotNull final String description) {
        super(key, Long.class, defaultValue, icon, name, description);
        if (minimum > maximum || defaultValue < minimum || defaultValue > maximum) {
            throw new IllegalArgumentException("Invalid flag range");
        }
        this.minimum = minimum;
        this.maximum = maximum;
    }

    public final long getMinimum() { return this.minimum; }

    public final long getMaximum() { return this.maximum; }

    @Override
    protected final boolean isValid(@NotNull final Long value) {
        return value >= this.minimum && value <= this.maximum;
    }

    @Override
    protected final Long parse(@NotNull final String input) {
        return Long.parseLong(input);
    }

    @Override
    protected final String format(@NotNull final Long value) {
        return value.toString();
    }
}
