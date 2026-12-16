package com.dev7ex.multiworld.api.world;

import lombok.AccessLevel;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * @author Dev7ex
 * @since 15.05.2025
 */
public enum WorldType {

    NORMAL("Normal", org.bukkit.WorldType.NORMAL),
    FLAT("Flat", org.bukkit.WorldType.FLAT),
    LARGE_BIOMES("Large Biomes", org.bukkit.WorldType.LARGE_BIOMES),
    AMPLIFIED("Amplified", org.bukkit.WorldType.AMPLIFIED);

    private static final List<String> NAMES = Arrays.stream(values())
            .map(Enum::name)
            .toList();

    /** Human-readable name of this world type. */
    @Getter(AccessLevel.PUBLIC)
    private final String displayName;

    /** Corresponding Bukkit world type. */
    private final org.bukkit.WorldType bukkitType;

    WorldType(@NotNull final String displayName, @NotNull final org.bukkit.WorldType bukkitType) {
        this.displayName = displayName;
        this.bukkitType = bukkitType;
    }

    /**
     * @return the corresponding Bukkit world type
     */
    @NotNull
    public org.bukkit.WorldType asBukkit() {
        return bukkitType;
    }

    /**
     * @param bukkitType the Bukkit world type
     * @return the matching world type, or {@link #NORMAL} if there is none
     */
    @NotNull
    public static WorldType ofBukkit(@NotNull final org.bukkit.WorldType bukkitType) {
        return Arrays.stream(values())
                .filter(type -> type.bukkitType == bukkitType)
                .findFirst()
                .orElse(NORMAL);
    }

    /**
     * @param name the constant name, ignoring case
     * @return the matching world type, or an empty optional if there is none
     */
    @NotNull
    public static Optional<WorldType> fromString(@NotNull final String name) {
        return Arrays.stream(values())
                .filter(type -> type.name().equalsIgnoreCase(name))
                .findFirst();
    }

    /**
     * @return an unmodifiable list of all constant names
     */
    @NotNull
    public static List<String> names() {
        return NAMES;
    }

}