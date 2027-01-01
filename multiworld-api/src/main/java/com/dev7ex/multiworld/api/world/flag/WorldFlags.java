package com.dev7ex.multiworld.api.world.flag;

import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Immutable per-world overrides. Values are encoded by their registered flag.
 * Unrecognized keys are retained across saves so extensions can be reinstalled.
 */
public record WorldFlags(Map<NamespacedKey, String> values) {

    private static final String VERSION = "v2:";
    public static final WorldFlags EMPTY = new WorldFlags(Map.of());

    public WorldFlags {
        values = Map.copyOf(values);
    }

    @NotNull
    public <T> Optional<T> find(@NotNull final WorldFlag<T> flag) {
        return Optional.ofNullable(this.values.get(flag.getKey())).map(flag::deserialize);
    }

    public <T> T getOrDefault(@NotNull final WorldFlag<T> flag) {
        return this.find(flag).orElseGet(flag::getDefaultValue);
    }

    public boolean contains(@NotNull final WorldFlag<?> flag) {
        return this.values.containsKey(flag.getKey());
    }

    @NotNull
    public <T> WorldFlags with(@NotNull final WorldFlag<T> flag, @NotNull final T value) {
        final Map<NamespacedKey, String> copy = new HashMap<>(this.values);
        copy.put(flag.getKey(), flag.serialize(value));
        return new WorldFlags(copy);
    }

    @NotNull
    public WorldFlags without(@NotNull final WorldFlag<?> flag) {
        if (!this.contains(flag)) return this;
        final Map<NamespacedKey, String> copy = new HashMap<>(this.values);
        copy.remove(flag.getKey());
        return new WorldFlags(copy);
    }

    /** Versioned, delimiter-safe storage format; no lowercasing of string values. */
    @NotNull
    public String encode() {
        if (this.values.isEmpty()) return "";
        return VERSION + this.values.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8))
                .sorted().collect(Collectors.joining(","));
    }

    /** Also accepts prior v1 entries such as pvp=false,difficulty=hard. */
    @NotNull
    public static WorldFlags decode(final String encoded) {
        if (encoded == null || encoded.isBlank()) return EMPTY;
        final boolean modern = encoded.startsWith(VERSION);
        final String body = modern ? encoded.substring(VERSION.length()) : encoded;
        if (body.isEmpty()) return EMPTY;
        final Map<NamespacedKey, String> result = new HashMap<>();
        for (final String entry : body.split(",", -1)) {
            final String[] pair = entry.split("=", 2);
            if (pair.length != 2) throw new IllegalArgumentException("Invalid flag entry");
            final String keyText = !modern && !pair[0].contains(":")
                    ? "multiworld:" + pair[0].replace('_', '-') : pair[0];
            final NamespacedKey key = NamespacedKey.fromString(keyText);
            if (key == null) throw new IllegalArgumentException("Invalid flag key: " + keyText);
            final String value = modern ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : pair[1];
            if (result.putIfAbsent(key, value) != null) throw new IllegalArgumentException("Duplicate flag: " + key);
        }
        return new WorldFlags(result);
    }
}
