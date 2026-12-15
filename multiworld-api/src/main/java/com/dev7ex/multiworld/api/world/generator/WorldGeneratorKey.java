package com.dev7ex.multiworld.api.world.generator;

import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Accessors(fluent = true)
@EqualsAndHashCode
public final class WorldGeneratorKey {

    private static final Pattern NAMESPACE_PATTERN = Pattern.compile("[^:\\s]+");
    private static final Pattern KEY_PATTERN = Pattern.compile("[^\\s]+");
    private static final Pattern QUALIFIED_KEY_PATTERN = Pattern.compile("(?<namespace>[^:\\s]+):(?<key>[^\\s]+)");

    private final String namespace;
    private final String key;

    @Builder
    private WorldGeneratorKey(@NotNull final String namespace, @NotNull final String key) {
        this.namespace = Objects.requireNonNull(namespace, "namespace");
        this.key = Objects.requireNonNull(key, "key");

        if (!NAMESPACE_PATTERN.matcher(namespace).matches()) {
            throw new IllegalArgumentException("Invalid generator namespace: " + namespace);
        }

        if (!KEY_PATTERN.matcher(key).matches()) {
            throw new IllegalArgumentException("Invalid generator key: " + key);
        }
    }

    @NotNull
    public static Optional<WorldGeneratorKey> tryCreate(@NotNull final String value) {
        final Matcher matcher = QUALIFIED_KEY_PATTERN.matcher(value);

        if (!matcher.matches()) {
            return Optional.empty();
        }

        return Optional.of(WorldGeneratorKey.builder()
                .namespace(matcher.group("namespace"))
                .key(matcher.group("key"))
                .build());
    }

    @Override
    @NotNull
    public String toString() {
        return this.namespace + ":" + this.key;
    }

    public static class WorldGeneratorKeyBuilder {

        @NotNull
        public WorldGeneratorKeyBuilder namespace(@NotNull final String namespace) {
            this.namespace = namespace;
            return this;
        }

        @NotNull
        public WorldGeneratorKeyBuilder namespace(@NotNull final Plugin plugin) {
            return this.namespace(plugin.getName());
        }

    }

}