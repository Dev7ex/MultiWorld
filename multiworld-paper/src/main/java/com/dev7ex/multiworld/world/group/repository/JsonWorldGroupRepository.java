package com.dev7ex.multiworld.world.group.repository;

import com.dev7ex.multicommon.api.storage.provider.json.JsonStorageProvider;
import com.dev7ex.multicommon.api.storage.repository.RepositoryException;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupFactory;
import com.dev7ex.multiworld.api.world.group.WorldGroupRepository;
import com.google.gson.*;
import com.dev7ex.multiworld.world.flag.WorldFlagJsonCodec;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Predicate;

/**
 * @author Dev7ex
 * @since 19.12.2026
 */
public final class JsonWorldGroupRepository implements WorldGroupRepository {

    private final WorldGroupFactory groupFactory;
    private final JsonStorageProvider storageProvider;
    private final Executor executor;
    private final Gson gson;
    private final Path file;

    private final Object fileLock = new Object();

    public JsonWorldGroupRepository(@NotNull final MultiWorldApi multiWorldApi,
                                    @NotNull final JsonStorageProvider storageProvider,
                                    @NotNull final Executor executor) {
        this.groupFactory = multiWorldApi.getGroupFactory();
        this.storageProvider = storageProvider;
        this.executor = executor;
        this.file = storageProvider.resolve("group.json").toAbsolutePath();

        final GsonBuilder gsonBuilder = new GsonBuilder()
                .disableHtmlEscaping()
                .serializeNulls();

        if (storageProvider.configuration().prettyPrinting()) {
            gsonBuilder.setPrettyPrinting();
        }

        this.gson = gsonBuilder.create();
    }

    @Override
    @NotNull
    public CompletableFuture<Void> insert(@NotNull final WorldGroup group) {
        final WorldGroupData data = WorldGroupData.from(group);

        return this.execute(() -> {
            final JsonObject root = this.read();
            final String key = String.valueOf(data.id());

            if (root.has(key)) {
                throw new RepositoryException("World group already exists: " + data.id());
            }

            root.add(key, this.serialize(data));

            this.write(root);

            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> delete(final int id) {
        return this.execute(() -> {
            final JsonObject root = this.read();

            if (root.remove(String.valueOf(id)) == null) {
                throw new RepositoryException("Unknown world group: " + id);
            }

            this.write(root);

            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> deleteAll() {
        return this.execute(() -> {
            this.write(new JsonObject());
            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> update(@NotNull final WorldGroup group) {
        final WorldGroupData data = WorldGroupData.from(group);

        return this.execute(() -> {
            final JsonObject root = this.read();
            final String key = String.valueOf(data.id());

            if (!root.has(key)) {
                throw new RepositoryException("Unknown world group: " + data.id());
            }

            root.add(key, this.serialize(data));

            this.write(root);

            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Boolean> exists(final int id) {
        return this.execute(() -> this.read().has(String.valueOf(id)));
    }

    @Override
    @NotNull
    public CompletableFuture<Optional<WorldGroup>> find(final int id) {
        return this.execute(() -> {
            final JsonObject root = this.read();
            final String key = String.valueOf(id);

            if (!root.has(key)) {
                return Optional.empty();
            }
            final WorldGroupData data = this.deserialize(id, root.getAsJsonObject(key));

            return Optional.of(data.toGroup(this.groupFactory));
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Map<Integer, WorldGroup>> findAll() {
        return this.execute(() -> this.readAll(data -> true));
    }

    @Override
    @NotNull
    public CompletableFuture<Map<Integer, WorldGroup>> findAllByParentId(@Nullable final Integer parentId) {
        return this.execute(() -> this.readAll(data -> Objects.equals(data.parentId(), parentId)));
    }

    @NotNull
    private Map<Integer, WorldGroup> readAll(@NotNull final Predicate<WorldGroupData> filter) throws IOException {
        final Map<Integer, WorldGroup> groups = new HashMap<>();

        this.read().entrySet().forEach(entry -> {
            final int id = Integer.parseInt(entry.getKey());
            final WorldGroupData data = this.deserialize(id, entry.getValue().getAsJsonObject());

            if (filter.test(data)) {
                groups.put(id, data.toGroup(this.groupFactory));
            }
        });

        return Map.copyOf(groups);
    }

    @NotNull
    private JsonObject serialize(@NotNull final WorldGroupData data) {
        final JsonObject object = new JsonObject();

        object.addProperty("parent-id", data.parentId());
        object.addProperty("name", data.name());
        object.addProperty("display-name", data.displayName());
        object.addProperty("color", data.color());
        object.addProperty("icon", data.icon());
        object.addProperty("creator-name", data.creatorName());
        object.addProperty("registration-timestamp", data.registrationTimestamp());
        object.add("flags", WorldFlagJsonCodec.toJson(data.flags()));

        return object;
    }

    @NotNull
    private WorldGroupData deserialize(final int id, @NotNull final JsonObject object) {
        final JsonElement parentElement = object.get("parent-id");

        final Integer parentId = ((parentElement == null) || (parentElement.isJsonNull()))
                ? null
                : parentElement.getAsInt();

        final var flags = WorldFlagJsonCodec.read(object.get("flags"));
        WorldFlagJsonCodec.validateBuiltins(flags);
        return new WorldGroupData(
                id,
                parentId,
                object.get("name").getAsString(),
                object.get("display-name").getAsString(),
                object.get("color").getAsString(),
                object.get("icon").getAsString(),
                object.get("creator-name").getAsString(),
                object.get("registration-timestamp").getAsLong(),
                flags
        );
    }

    @NotNull
    private JsonObject read() throws IOException {
        try (final Reader reader = Files.newBufferedReader(this.file, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();

        } catch (final NoSuchFileException exception) {
            return new JsonObject();
        }
    }

    private void write(@NotNull final JsonObject root) throws IOException {
        Files.createDirectories(this.file.getParent());

        if (!this.storageProvider.configuration().atomicWrites()) {
            this.writeFile(this.file, root);
            return;
        }
        final Path temporaryFile = Files.createTempFile(
                this.file.getParent(),
                "group-",
                ".tmp"
        );

        try {
            this.writeFile(temporaryFile, root);

            Files.move(
                    temporaryFile,
                    this.file,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
            );

        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private void writeFile(@NotNull final Path path, @NotNull final JsonObject root) throws IOException {
        try (final Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            this.gson.toJson(root, writer);
        }
    }

    @NotNull
    private <T> CompletableFuture<T> execute(@NotNull final Callable<T> operation) {
        try {
            return CompletableFuture.supplyAsync(() -> {
                synchronized (this.fileLock) {
                    try {
                        return operation.call();

                    } catch (final RepositoryException exception) {
                        throw exception;

                    } catch (final Exception exception) {
                        throw new RepositoryException("World group JSON operation failed", exception);
                    }
                }
            }, this.executor);

        } catch (final RejectedExecutionException exception) {
            return CompletableFuture.failedFuture(
                    new RepositoryException("World group repository executor is unavailable", exception)
            );
        }
    }

}