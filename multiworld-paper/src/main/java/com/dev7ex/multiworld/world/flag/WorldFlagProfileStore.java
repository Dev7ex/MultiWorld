package com.dev7ex.multiworld.world.flag;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.flag.profile.WorldFlagProfile;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;

/**
 * Loads immutable JSON profile templates. The administrator owns the JSON file.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
final class WorldFlagProfileStore {

    private static final String FILE_NAME = "flag-profiles.json";

    private final MultiWorldApi multiWorldApi;
    private volatile Map<String, WorldFlagProfile> profiles = Map.of();

    WorldFlagProfileStore(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
    }

    void reload() {
        final Path file = this.multiWorldApi.getDataFolder().toPath().resolve(FILE_NAME);
        try {
            Files.createDirectories(file.getParent());
            if (!Files.exists(file)) {
                try (final InputStream resource = this.multiWorldApi.getResource(FILE_NAME)) {
                    if (resource == null) {
                        throw new IOException("Missing profile resource");
                    }
                    Files.copy(resource, file);
                }
            }
            final Map<String, WorldFlagProfile> loaded = new LinkedHashMap<>();
            try (final var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(entry -> {
                    final WorldFlagProfile profile = new WorldFlagProfile(entry.getKey(),
                            WorldFlagJsonCodec.read(entry.getValue().getAsJsonObject().get("flags")));
                    loaded.put(profile.name(), profile);
                });
            }
            this.profiles = Map.copyOf(loaded);
        } catch (final IOException | RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot load flag profiles; previous profiles retained", exception);
        }
    }

    @NotNull
    List<String> getNames() {
        return this.profiles.keySet().stream().sorted().toList();
    }

    @NotNull
    Optional<WorldFlagProfile> find(@NotNull final String name) {
        return Optional.ofNullable(this.profiles.get(name));
    }

}
