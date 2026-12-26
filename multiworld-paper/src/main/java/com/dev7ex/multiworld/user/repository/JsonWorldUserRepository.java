package com.dev7ex.multiworld.user.repository;

import com.dev7ex.multicommon.api.storage.provider.json.JsonStorageProvider;
import com.dev7ex.multicommon.api.storage.repository.RepositoryException;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.user.WorldUserLocation;
import com.dev7ex.multiworld.api.user.WorldUserRepository;
import com.dev7ex.multiworld.api.user.WorldUserSkin;
import com.dev7ex.multiworld.user.DefaultWorldUserLocation;
import com.dev7ex.multiworld.user.DefaultWorldUserSkin;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

/**
 * @author Dev7ex
 * @since 16.12.2026
 */
public final class JsonWorldUserRepository implements WorldUserRepository {

    private final MultiWorldApi multiWorldApi;

    @Getter(AccessLevel.PUBLIC)
    private final JsonStorageProvider storageProvider;

    private final Executor executor;
    private final Gson gson;

    public JsonWorldUserRepository(@NotNull final MultiWorldApi multiWorldApi, @NotNull final JsonStorageProvider storageProvider, @NotNull final Executor executor) {
        this.multiWorldApi = multiWorldApi;
        this.storageProvider = storageProvider;
        this.executor = executor;

        final GsonBuilder builder = new GsonBuilder()
                .disableHtmlEscaping()
                .serializeNulls();

        if (storageProvider.configuration().prettyPrinting()) {
            builder.setPrettyPrinting();
        }

        this.gson = builder.create();
    }

    @Override
    @NotNull
    public CompletableFuture<Optional<WorldUser>> find(@NotNull final UUID uniqueId) {
        return this.submit(() -> {
            final Optional<JsonObject> result = this.read(uniqueId);

            if (result.isEmpty()) {
                return Optional.empty();
            }

            final JsonObject data = result.get();

            // Locations may have been saved before the user.
            if (!data.has("name")) {
                if (data.size() == 1 && data.has("locations")) {
                    return Optional.empty();
                }

                throw new RepositoryException("Invalid user data: " + uniqueId);
            }

            final WorldUser user = this.multiWorldApi.getUserFactory().create(
                    uniqueId,
                    data.get("name").getAsString(),
                    data.get("first-login").getAsLong(),
                    data.get("last-login").getAsLong()
            );

            this.loadSkin(user, data);
            this.loadLocations(user, data);

            return Optional.of(user);
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> save(@NotNull final WorldUser user) {
        final UserSnapshot snapshot = this.createSnapshot(user, false);

        return this.submit(() -> {
            this.writeUser(snapshot);

            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> saveLocation(@NotNull final UUID uniqueId, @NotNull final WorldUserLocation location) {
        final String worldKey = location.getWorldKey().toString();
        final JsonObject snapshot = this.createLocationSnapshot(location);

        return this.submit(() -> {
            final JsonObject data = this.read(uniqueId)
                    .orElseGet(JsonObject::new);

            final JsonObject locations = this.getOrCreateLocations(data);

            locations.add(worldKey, snapshot);

            this.write(uniqueId, data);

            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> saveAll(@NotNull final Collection<? extends WorldUser> users) {
        final List<UserSnapshot> snapshots = users.stream()
                .map(user -> this.createSnapshot(user, true))
                .toList();

        return this.submit(() -> {
            RepositoryException failure = null;

            for (final UserSnapshot snapshot : snapshots) {
                try {
                    this.writeUser(snapshot);

                } catch (final RuntimeException exception) {
                    if (failure == null) {
                        failure = new RepositoryException("Failed to save users");
                    }
                    failure.addSuppressed(new RepositoryException("Failed to save user: " + snapshot.uniqueId(), exception));
                }
            }

            if (failure != null) {
                throw failure;
            }

            return null;
        });
    }

    private void loadSkin(@NotNull final WorldUser user, @NotNull final JsonObject data) {
        if (!data.has("skin") || data.get("skin").isJsonNull()) {
            return;
        }

        final JsonObject skin = data.getAsJsonObject("skin");

        final String value = skin.get("value").getAsString();

        final String signature = skin.has("signature") && !skin.get("signature").isJsonNull()
                ? skin.get("signature").getAsString()
                : null;

        user.setSkin(new DefaultWorldUserSkin(value, signature));
    }

    private void loadLocations(@NotNull final WorldUser user, @NotNull final JsonObject data) {
        if (!data.has("locations")) {
            return;
        }

        final JsonObject locations = data.getAsJsonObject("locations");

        locations.entrySet().forEach(entry -> {
            final NamespacedKey worldKey = NamespacedKey.fromString(entry.getKey());

            if (worldKey == null) {
                return;
            }

            final JsonObject location = entry.getValue().getAsJsonObject();

            user.setLastLocation(new DefaultWorldUserLocation(
                    worldKey,
                    location.get("x").getAsDouble(),
                    location.get("y").getAsDouble(),
                    location.get("z").getAsDouble(),
                    location.get("yaw").getAsFloat(),
                    location.get("pitch").getAsFloat()
            ));
        });
    }

    private void writeUser(@NotNull final UserSnapshot snapshot) {
        final JsonObject data = this.read(snapshot.uniqueId())
                .orElseGet(JsonObject::new);

        final JsonObject snapshotData = snapshot.data();

        data.add("name", snapshotData.get("name"));

        if (!data.has("first-login")) {
            data.add("first-login", snapshotData.get("first-login"));
        }

        data.add("last-login", snapshotData.get("last-login"));

        if (snapshotData.has("skin")) {
            data.add("skin", snapshotData.get("skin"));
        }

        if (snapshotData.has("locations")) {
            final JsonObject locations = this.getOrCreateLocations(data);

            snapshotData.getAsJsonObject("locations")
                    .entrySet()
                    .forEach(entry -> locations.add(entry.getKey(), entry.getValue()));
        }

        this.write(snapshot.uniqueId(), data);
    }

    @NotNull
    private UserSnapshot createSnapshot(@NotNull final WorldUser user, final boolean withLocations) {
        final JsonObject data = new JsonObject();

        data.addProperty("name", user.getName());
        data.addProperty("first-login", user.getFirstLogin());
        data.addProperty("last-login", user.getLastLogin());

        final WorldUserSkin skin = user.getSkin();

        if ((skin != null) && (skin.getValue() != null)) {
            final JsonObject skinData = new JsonObject();

            skinData.addProperty("value", skin.getValue());
            skinData.addProperty("signature", skin.getSignature());

            data.add("skin", skinData);
        }

        if (withLocations) {
            final JsonObject locations = new JsonObject();

            user.getLastLocations().values().forEach(location -> {
                locations.add(
                        location.getWorldKey().toString(),
                        this.createLocationSnapshot(location)
                );
            });

            data.add("locations", locations);
        }

        return new UserSnapshot(user.getUniqueId(), data);
    }

    @NotNull
    private JsonObject createLocationSnapshot(@NotNull final WorldUserLocation location) {
        final JsonObject data = new JsonObject();

        data.addProperty("x", location.getX());
        data.addProperty("y", location.getY());
        data.addProperty("z", location.getZ());
        data.addProperty("yaw", location.getYaw());
        data.addProperty("pitch", location.getPitch());

        return data;
    }

    @NotNull
    private JsonObject getOrCreateLocations(@NotNull final JsonObject data) {
        if (data.has("locations")) {
            return data.getAsJsonObject("locations");
        }

        final JsonObject locations = new JsonObject();

        data.add("locations", locations);

        return locations;
    }

    @NotNull
    private Optional<JsonObject> read(@NotNull final UUID uniqueId) {
        final Path path = this.resolvePath(uniqueId);

        try (final Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return Optional.of(JsonParser.parseReader(reader).getAsJsonObject());

        } catch (final NoSuchFileException exception) {
            return Optional.empty();

        } catch (final IOException | RuntimeException exception) {
            throw new RepositoryException("Failed to read user: " + uniqueId, exception);
        }
    }

    private void write(@NotNull final UUID uniqueId, @NotNull final JsonObject data) {
        final Path path = this.resolvePath(uniqueId);

        try {
            if (!this.storageProvider.configuration().atomicWrites()) {
                this.writeFile(path, data);

                return;
            }

            final Path temporaryPath = Files.createTempFile(
                    path.getParent(),
                    uniqueId.toString(),
                    ".tmp"
            );

            try {
                this.writeFile(temporaryPath, data);

                Files.move(
                        temporaryPath,
                        path,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );

            } catch (final IOException | RuntimeException exception) {
                try {
                    Files.deleteIfExists(temporaryPath);

                } catch (final IOException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }

                throw exception;
            }

        } catch (final IOException | RuntimeException exception) {
            throw new RepositoryException("Failed to write user: " + uniqueId, exception);
        }
    }

    private void writeFile(@NotNull final Path path, @NotNull final JsonObject data) throws IOException {
        try (final Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            this.gson.toJson(data, writer);
        }
    }

    @NotNull
    private Path resolvePath(@NotNull final UUID uniqueId) {
        return this.storageProvider.resolve(uniqueId + ".json");
    }

    @NotNull
    private <T> CompletableFuture<T> submit(@NotNull final Callable<T> task) {
        try {
            return CompletableFuture.supplyAsync(() -> {
                try {
                    return task.call();

                } catch (final RepositoryException exception) {
                    throw exception;

                } catch (final Exception exception) {
                    throw new RepositoryException("User storage operation failed", exception);
                }
            }, this.executor);

        } catch (final RejectedExecutionException exception) {
            return CompletableFuture.failedFuture(
                    new RepositoryException("User storage executor is unavailable", exception)
            );
        }
    }

    private record UserSnapshot(UUID uniqueId, JsonObject data) {

    }

}