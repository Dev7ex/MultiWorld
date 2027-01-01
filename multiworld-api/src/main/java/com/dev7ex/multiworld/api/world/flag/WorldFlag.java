package com.dev7ex.multiworld.api.world.flag;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable definition of a typed, namespaced world flag.
 * A flag definition does not contain a world's current value.
 *
 * @param <T> the flag value type
 * @author Dev7ex
 * @since 01.01.2027
 */
public abstract class WorldFlag<T> {

    private final NamespacedKey key;
    private final Class<T> valueType;
    private final T defaultValue;
    private final Material icon;
    private final String displayName;
    private final String description;

    protected WorldFlag(@NotNull final NamespacedKey key, @NotNull final Class<T> valueType,
                        @NotNull final T defaultValue, @NotNull final Material icon,
                        @NotNull final String displayName, @NotNull final String description) {
        this.key = Objects.requireNonNull(key, "key");
        this.valueType = Objects.requireNonNull(valueType, "valueType");
        this.defaultValue = valueType.cast(Objects.requireNonNull(defaultValue, "defaultValue"));
        this.icon = Objects.requireNonNull(icon, "icon");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.description = Objects.requireNonNull(description, "description");
    }

    @NotNull
    public final NamespacedKey getKey() {
        return this.key;
    }

    @NotNull
    public final Class<T> getValueType() {
        return this.valueType;
    }

    @NotNull
    public final T getDefaultValue() {
        return this.defaultValue;
    }

    @NotNull
    public final Material getIcon() {
        return this.icon;
    }

    @NotNull
    public final String getDisplayName() {
        return this.displayName;
    }

    @NotNull
    public final String getDescription() {
        return this.description;
    }

    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.CUSTOM;
    }

    /** Encodes a valid value in a stable, locale-independent form. */
    @NotNull
    public final String serialize(@NotNull final T value) {
        return Objects.requireNonNull(this.format(this.validate(value)), "encoded value");
    }

    /** Strictly parses input. Invalid input must never silently become the default. */
    @NotNull
    public final T deserialize(@NotNull final String input) {
        return this.validate(this.parse(Objects.requireNonNull(input, "input")));
    }

    @NotNull
    public final T validate(@NotNull final T value) {
        final T typed = this.valueType.cast(Objects.requireNonNull(value, "value"));
        if (!this.isValid(typed)) throw new IllegalArgumentException("Invalid value for flag " + this.key);
        return typed;
    }

    protected boolean isValid(@NotNull final T value) {
        return true;
    }

    @NotNull
    protected abstract T parse(@NotNull final String input);

    @NotNull
    protected abstract String format(@NotNull final T value);

    /** Runtime adapter, if this flag directly controls a native world property. */
    @NotNull
    public Optional<RuntimeWorldFlag<T>> getRuntime() {
        return Optional.empty();
    }

    /** Finite selectable values. An empty list means free-form input. */
    @NotNull
    public List<T> getValues() {
        return List.of();
    }

    @NotNull
    public final List<String> getSuggestions() {
        return this.getValues().stream().map(this::serialize).toList();
    }

    @NotNull
    public final Optional<T> getNextValue(@NotNull final T value) {
        final List<T> values = this.getValues();
        if (values.isEmpty()) return Optional.empty();
        return Optional.of(values.get((values.indexOf(value) + 1) % values.size()));
    }
}
