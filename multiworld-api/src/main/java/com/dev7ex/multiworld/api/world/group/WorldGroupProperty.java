package com.dev7ex.multiworld.api.world.group;

import lombok.AccessLevel;
import lombok.Getter;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Represents the configurable properties of a {@link WorldGroup}.
 *
 * <p>Each property defines a stable configuration key, an expected value
 * type, nullability and an accessor for retrieving its corresponding value.</p>
 *
 * <p>Properties may also be represented as command arguments using
 * the {@code --property-name} notation.</p>
 *
 * @author Dev7ex
 * @since 09.07.2025
 */
@Getter(AccessLevel.PUBLIC)
public enum WorldGroupProperty {

    PARENT_ID("parent-id", Integer.class, true, WorldGroup::getParentId),
    NAME("name", String.class, WorldGroup::getName),
    DISPLAY_NAME("display-name", String.class, WorldGroup::getDisplayName),
    COLOR("color", TextColor.class, WorldGroup::getColor),
    ICON("icon", Material.class, WorldGroup::getIcon),
    CREATOR_NAME("creator-name", String.class, WorldGroup::getCreatorName),
    REGISTRATION_TIMESTAMP("registration-timestamp", Long.class, WorldGroup::getRegistrationTimestamp);

    private static final Map<String, WorldGroupProperty> BY_KEY = Arrays.stream(WorldGroupProperty.values())
            .collect(Collectors.toUnmodifiableMap(WorldGroupProperty::getKey, Function.identity()));

    private final String key;
    private final Class<?> type;
    private final boolean nullable;

    @Getter(AccessLevel.NONE)
    private final Function<WorldGroup, ?> accessor;

    WorldGroupProperty(@NotNull final String key,
                       @NotNull final Class<?> type,
                       @NotNull final Function<WorldGroup, ?> accessor) {
        this(key, type, false, accessor);
    }

    WorldGroupProperty(@NotNull final String key,
                       @NotNull final Class<?> type,
                       final boolean nullable,
                       @NotNull final Function<WorldGroup, ?> accessor) {
        this.key = key;
        this.type = type;
        this.nullable = nullable;
        this.accessor = accessor;
    }

    /**
     * Tests whether the specified value is compatible with the expected
     * type and nullability of this property.
     *
     * @param value the value to validate
     * @return {@code true} if the value is compatible with this property
     */
    public boolean isValidType(@Nullable final Object value) {
        return (value == null) ? this.nullable : this.type.isInstance(value);
    }

    /**
     * Retrieves the value associated with this property from the
     * specified world group.
     *
     * <p>Properties supporting nullable values may return {@code null}.</p>
     *
     * @param group the world group from which to retrieve the value
     * @return the corresponding property value, or {@code null}
     */
    @Nullable
    public Object read(@NotNull final WorldGroup group) {
        return this.accessor.apply(group);
    }

    /**
     * Returns the command argument associated with this property.
     *
     * <p>The argument consists of the property key prefixed
     * with two hyphens.</p>
     *
     * @return the command argument
     */
    @NotNull
    public String getArgument() {
        return "--" + this.key;
    }

    /**
     * Finds the world group property associated with the specified key.
     *
     * <p>The lookup is case-insensitive.</p>
     *
     * @param key the property key
     * @return the matching property or an empty optional
     */
    @NotNull
    public static Optional<WorldGroupProperty> find(@NotNull final String key) {
        return Optional.ofNullable(WorldGroupProperty.BY_KEY.get(WorldGroupProperty.normalize(key)));
    }

    /**
     * Finds the world group property associated with the specified
     * command argument.
     *
     * <p>The argument must begin with two hyphens.
     * The lookup is case-insensitive.</p>
     *
     * @param argument the command argument
     * @return the matching property or an empty optional
     */
    @NotNull
    public static Optional<WorldGroupProperty> findByArgument(@NotNull final String argument) {
        if (!argument.startsWith("--")) {
            return Optional.empty();
        }
        return WorldGroupProperty.find(argument.substring(2));
    }

    /**
     * Tests whether the specified key identifies a known world group property.
     *
     * @param key the property key to validate
     * @return {@code true} if the key identifies a known property
     */
    public static boolean isValidKey(@NotNull final String key) {
        return WorldGroupProperty.find(key).isPresent();
    }

    /**
     * Tests whether the specified command argument identifies
     * a known world group property.
     *
     * @param argument the command argument to validate
     * @return {@code true} if the argument identifies a known property
     */
    public static boolean isValidArgument(@NotNull final String argument) {
        return WorldGroupProperty.findByArgument(argument).isPresent();
    }

    @NotNull
    private static String normalize(@NotNull final String key) {
        return key.trim().toLowerCase(Locale.ROOT);
    }

}