package com.dev7ex.multiworld.api.world;

import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;

/** Immutable, directional portal destinations, stored by target environment. */
public record WorldLinks(@NotNull Map<WorldEnvironment, NamespacedKey> destinations) {

    public static final WorldLinks EMPTY = new WorldLinks(Map.of());

    public WorldLinks {
        destinations = Map.copyOf(destinations);
    }

    public Optional<NamespacedKey> find(@NotNull final WorldEnvironment environment) {
        return Optional.ofNullable(this.destinations.get(environment));
    }

    public WorldLinks with(@NotNull final WorldEnvironment environment, @Nullable final NamespacedKey target) {
        final Map<WorldEnvironment, NamespacedKey> copy = new EnumMap<>(WorldEnvironment.class);
        copy.putAll(this.destinations);
        if (target == null) copy.remove(environment);
        else copy.put(environment, target);
        return new WorldLinks(copy);
    }

    public String encode() {
        final StringJoiner result = new StringJoiner(";");
        for (final WorldEnvironment environment : WorldEnvironment.values()) {
            this.find(environment).ifPresent(key -> result.add(environment.name() + "=" + key.asString()));
        }
        return result.toString();
    }

    public static WorldLinks decode(@NotNull final String value) {
        if (value.isBlank()) return EMPTY;
        final Map<WorldEnvironment, NamespacedKey> links = new EnumMap<>(WorldEnvironment.class);
        for (final String entry : value.split(";")) {
            final String[] parts = entry.split("=", 2);
            if (parts.length != 2) throw new IllegalArgumentException("Invalid world link");
            final WorldEnvironment environment = WorldEnvironment.valueOf(parts[0]);
            final NamespacedKey key = Objects.requireNonNull(NamespacedKey.fromString(parts[1]), "Invalid world key");
            if (links.putIfAbsent(environment, key) != null) throw new IllegalArgumentException("Duplicate world link");
        }
        return new WorldLinks(links);
    }

    /** Vanilla nether/end portals connect the overworld to another environment or back. */
    public static boolean supports(final WorldEnvironment source, final WorldEnvironment destination) {
        return source != destination && (source == WorldEnvironment.NORMAL || destination == WorldEnvironment.NORMAL);
    }
}
