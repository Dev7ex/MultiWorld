package com.dev7ex.multiworld.api.world.flag;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Builder for simple extension flags. A codec is independent of the flag effect.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public final class WorldFlagBuilder<T> {

    private final NamespacedKey key;
    private final Class<T> type;
    private final Function<String, T> parser;
    private final Function<T, String> formatter;

    private T defaultValue;
    private String displayName;
    private String description = "";
    private Material icon = Material.PAPER;
    private WorldFlagCategory category = WorldFlagCategory.CUSTOM;
    private Predicate<T> validator = value -> true;
    private List<T> values = List.of();

    private WorldFlagBuilder(@NotNull final NamespacedKey key, @NotNull final Class<T> type,
                             @NotNull final Function<String, T> parser, @NotNull final Function<T, String> formatter) {
        this.key = Objects.requireNonNull(key);
        this.type = Objects.requireNonNull(type);
        this.parser = Objects.requireNonNull(parser);
        this.formatter = Objects.requireNonNull(formatter);
        this.displayName = key.getKey();
    }

    @NotNull
    public static <T> WorldFlagBuilder<T> of(@NotNull final NamespacedKey key, @NotNull final Class<T> type,
            @NotNull final Function<String, T> parser, @NotNull final Function<T, String> formatter) {
        return new WorldFlagBuilder<>(key, type, parser, formatter);
    }

    @NotNull
    public static WorldFlagBuilder<Boolean> booleanFlag(@NotNull final NamespacedKey key) {
        return of(key, Boolean.class, input -> switch (input.toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Expected true or false");
        }, value -> value.toString()).defaultValue(true).values(List.of(true, false));
    }

    @NotNull
    public static WorldFlagBuilder<String> stringFlag(@NotNull final NamespacedKey key) {
        return of(key, String.class, Function.identity(), Function.identity()).defaultValue("");
    }

    @NotNull
    public static WorldFlagBuilder<Integer> integerFlag(@NotNull final NamespacedKey key) {
        return of(key, Integer.class, Integer::valueOf, value -> value.toString()).defaultValue(0);
    }

    @NotNull
    public WorldFlagBuilder<T> defaultValue(@NotNull final T value) {
        this.defaultValue = Objects.requireNonNull(value);
        return this;
    }

    @NotNull
    public WorldFlagBuilder<T> displayName(@NotNull final String value) {
        this.displayName = Objects.requireNonNull(value);
        return this;
    }

    @NotNull
    public WorldFlagBuilder<T> description(@NotNull final String value) {
        this.description = Objects.requireNonNull(value);
        return this;
    }

    @NotNull
    public WorldFlagBuilder<T> icon(@NotNull final Material value) {
        this.icon = Objects.requireNonNull(value);
        return this;
    }

    @NotNull
    public WorldFlagBuilder<T> category(@NotNull final WorldFlagCategory value) {
        this.category = Objects.requireNonNull(value);
        return this;
    }

    @NotNull
    public WorldFlagBuilder<T> validator(@NotNull final Predicate<T> value) {
        this.validator = Objects.requireNonNull(value);
        return this;
    }

    @NotNull
    public WorldFlagBuilder<T> values(@NotNull final List<T> value) {
        this.values = List.copyOf(value);
        return this;
    }

    @NotNull
    public WorldFlag<T> build() {
        final Function<String, T> parse = this.parser;
        final Function<T, String> format = this.formatter;
        final Predicate<T> validate = this.validator;
        final WorldFlagCategory selectedCategory = this.category;
        final List<T> choices = this.values;
        final WorldFlag<T> flag = new WorldFlag<>(this.key, this.type, Objects.requireNonNull(this.defaultValue),
                this.icon, this.displayName, this.description) {
            @Override
            protected T parse(@NotNull final String input) {
                return parse.apply(input);
            }

            @Override
            protected String format(@NotNull final T value) {
                return format.apply(value);
            }

            @Override
            protected boolean isValid(@NotNull final T value) {
                return validate.test(value) && (choices.isEmpty() || choices.contains(value));
            }

            @Override
            @NotNull
            public List<T> getValues() {
                return choices;
            }

            @Override
            @NotNull
            public WorldFlagCategory getCategory() {
                return selectedCategory;
            }
        };
        flag.validate(flag.getDefaultValue());
        choices.forEach(flag::validate);
        return flag;
    }

}
