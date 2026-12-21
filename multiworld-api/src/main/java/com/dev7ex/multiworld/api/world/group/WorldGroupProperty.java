package com.dev7ex.multiworld.api.world.group;

import lombok.AccessLevel;
import lombok.Getter;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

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
 * type and an accessor for retrieving its corresponding value.</p>
 *
 * @author Dev7ex
 * @since 09.07.2025
 */
@Getter(AccessLevel.PUBLIC)
public enum WorldGroupProperty {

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

    @Getter(AccessLevel.NONE)
    private final Function<WorldGroup, ?> accessor;

    WorldGroupProperty(@NotNull final String key,
                       @NotNull final Class<?> type,
                       @NotNull final Function<WorldGroup, ?> accessor) {
        this.key = key;
        this.type = type;
        this.accessor = accessor;
    }

    /**
     * Tests whether the specified value is compatible with the expected
     * type of this property.
     *
     * @param value the value to validate
     * @return {@code true} if the value is type-compatible
     */
    public boolean isValidType(@NotNull final Object value) {
        return this.type.isInstance(value);
    }

    /**
     * Retrieves the value associated with this property from the
     * specified world group.
     *
     * @param group the world group from which to retrieve the value
     * @return the corresponding property value
     */
    @NotNull
    public Object read(@NotNull final WorldGroup group) {
        return this.accessor.apply(group);
    }

    /**
     * Finds the world group property associated with the specified key.
     *
     * <p>The lookup is case-insensitive.</p>
     *
     * @param key the property key
     * @return the matching property or an empty optional if no property exists
     */
    @NotNull
    public static Optional<WorldGroupProperty> find(@NotNull final String key) {
        return Optional.ofNullable(WorldGroupProperty.BY_KEY.get(WorldGroupProperty.normalize(key)));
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

    @NotNull
    private static String normalize(@NotNull final String key) {
        return key.trim().toLowerCase(Locale.ROOT);
    }

}