package com.dev7ex.multiworld.api.world.flag.type;

import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import java.util.List;
import java.util.Locale;
import org.jetbrains.annotations.NotNull;

/** An enum-backed flag with stable enum names and finite choices. */
public abstract class EnumFlag<T extends Enum<T>> extends WorldFlag<T> {

    protected EnumFlag(@NotNull final NamespacedKey key, @NotNull final Class<T> type,
                       @NotNull final T defaultValue, @NotNull final Material icon,
                       @NotNull final String name, @NotNull final String description) {
        super(key, type, defaultValue, icon, name, description);
    }

    @Override
    protected T parse(@NotNull final String input) {
        return Enum.valueOf(this.getValueType(), input.toUpperCase(Locale.ROOT));
    }

    @Override
    protected String format(@NotNull final T value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public List<T> getValues() {
        return List.of(this.getValueType().getEnumConstants());
    }
}
