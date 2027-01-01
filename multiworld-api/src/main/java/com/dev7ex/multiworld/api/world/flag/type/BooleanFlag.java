package com.dev7ex.multiworld.api.world.flag.type;

import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import java.util.List;
import org.jetbrains.annotations.NotNull;

/** A strictly parsed on/off flag. */
public abstract class BooleanFlag extends WorldFlag<Boolean> {

    protected BooleanFlag(@NotNull final NamespacedKey key, final boolean defaultValue,
                          @NotNull final Material icon, @NotNull final String name, @NotNull final String description) {
        super(key, Boolean.class, defaultValue, icon, name, description);
    }

    @Override
    protected Boolean parse(@NotNull final String input) {
        if (input.equalsIgnoreCase("true")) return true;
        if (input.equalsIgnoreCase("false")) return false;
        throw new IllegalArgumentException("Expected true or false");
    }

    @Override
    protected String format(@NotNull final Boolean value) {
        return value.toString();
    }

    @Override
    public List<Boolean> getValues() {
        return List.of(true, false);
    }
}
