package com.dev7ex.multiworld.api.world.flag;

import org.bukkit.World;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** Immutable, persisted overrides; absent flags leave vanilla settings unchanged. */
public record WorldFlags(Map<WorldFlag, String> values) {

    public static final WorldFlags EMPTY = new WorldFlags(Map.of());

    public WorldFlags {
        values.forEach((flag, value) -> {
            if (!flag.accepts(value)) throw new IllegalArgumentException("Invalid flag: " + flag);
        });
        values = Map.copyOf(values);
    }

    public WorldFlags with(final WorldFlag flag, final String value) {
        final Map<WorldFlag, String> copy = new EnumMap<>(WorldFlag.class);
        copy.putAll(this.values);
        copy.put(flag, value.toLowerCase(Locale.ROOT));
        return new WorldFlags(copy);
    }

    public void apply(final World world) {
        this.values.forEach((flag, value) -> flag.apply(world, value));
    }

    public String encode() {
        return this.values.entrySet().stream().map(entry -> entry.getKey().key() + "=" + entry.getValue())
                .sorted().collect(Collectors.joining(","));
    }

    public static WorldFlags decode(final String encoded) {
        if (encoded == null || encoded.isBlank()) return EMPTY;
        final Map<WorldFlag, String> values = new EnumMap<>(WorldFlag.class);
        for (final String entry : encoded.split(",")) {
            final String[] pair = entry.split("=", 2);
            if (pair.length != 2) throw new IllegalArgumentException("Invalid flag entry");
            final WorldFlag flag = WorldFlag.find(pair[0]).orElseThrow();
            values.put(flag, pair[1]);
        }
        return new WorldFlags(values);
    }
}
