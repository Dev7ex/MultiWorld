package com.dev7ex.multiworld.world.flag;

import com.dev7ex.multicommon.api.configuration.FileConfiguration;
import com.dev7ex.multiworld.api.world.flag.WorldFlags;
import com.dev7ex.multiworld.api.world.flag.BuiltinWorldFlags;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maps flag overrides to JSON objects without treating dots in namespaced keys as paths.
 * Legacy scalar storage is accepted for migration.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public final class WorldFlagJsonCodec {

    private WorldFlagJsonCodec() {
    }

    @NotNull
    public static FileConfiguration toConfiguration(@NotNull final WorldFlags flags) {
        final FileConfiguration configuration = new FileConfiguration();
        flags.values().forEach((key, value) -> configuration.self.put(key.toString(), encode(key, value)));
        return configuration;
    }

    @NotNull
    public static JsonObject toJson(@NotNull final WorldFlags flags) {
        final JsonObject object = new JsonObject();
        flags.values().forEach((key, value) -> {
            final Object encoded = encode(key, value);
            if (encoded instanceof final Boolean bool) {
                object.addProperty(key.toString(), bool);
            } else if (encoded instanceof final Number number) {
                object.addProperty(key.toString(), number);
            } else {
                object.addProperty(key.toString(), value);
            }
        });
        return object;
    }

    @NotNull
    public static WorldFlags read(@Nullable final Object value) {
        if (value == null) {
            return WorldFlags.EMPTY;
        }
        if (value instanceof final String encoded) {
            return WorldFlags.decode(encoded);
        }
        if (value instanceof final JsonElement json) {
            if (json.isJsonNull()) {
                return WorldFlags.EMPTY;
            }
            if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
                return WorldFlags.decode(json.getAsString());
            }
            final Map<NamespacedKey, String> values = new LinkedHashMap<>();
            json.getAsJsonObject().entrySet().forEach(entry -> put(values, entry.getKey(), entry.getValue()));
            return new WorldFlags(values);
        }
        final Map<?, ?> entries;
        if (value instanceof final FileConfiguration configuration) {
            entries = configuration.self;
        } else if (value instanceof final Map<?, ?> map) {
            entries = map;
        } else {
            throw new IllegalArgumentException("Expected a JSON flag object");
        }
        final Map<NamespacedKey, String> values = new LinkedHashMap<>();
        entries.forEach((key, raw) -> put(values, String.valueOf(key), raw));
        return new WorldFlags(values);
    }

    public static void validateBuiltins(@NotNull final WorldFlags flags) {
        for (final WorldFlag<?> flag : BuiltinWorldFlags.values()) {
            flags.find(flag);
        }
    }

    private static void put(@NotNull final Map<NamespacedKey, String> values,
                            @NotNull final String key, @Nullable final Object raw) {
        final NamespacedKey flagKey = NamespacedKey.fromString(key);
        if (flagKey == null || raw == null) {
            throw new IllegalArgumentException("Invalid flag entry: " + key);
        }
        final String value;
        if (raw instanceof final JsonPrimitive primitive) {
            value = primitive.getAsString();
        } else if (raw instanceof String || raw instanceof Number || raw instanceof Boolean) {
            value = raw instanceof final Number number
                    ? new java.math.BigDecimal(number.toString()).stripTrailingZeros().toPlainString() : String.valueOf(raw);
        } else {
            throw new IllegalArgumentException("Expected a scalar flag value: " + key);
        }
        values.put(flagKey, value);
    }

    @NotNull
    private static Object encode(@NotNull final NamespacedKey key, @NotNull final String value) {
        // Built-in scalars stay readable; extension codecs retain their exact strings.
        final WorldFlag<?> flag = BuiltinWorldFlags.values().stream()
                .filter(candidate -> candidate.getKey().equals(key)).findFirst().orElse(null);
        if (flag != null) {
            try {
                final Object parsed = flag.deserialize(value);
                if (parsed instanceof Boolean || parsed instanceof Number) {
                    return parsed;
                }
            } catch (final IllegalArgumentException exception) {
                // Preserve invalid values so an administrator can repair them.
            }
        }
        return value;
    }

}
