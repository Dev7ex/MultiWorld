package com.dev7ex.multiworld.user.inventory;

import com.dev7ex.multiworld.api.user.inventory.WorldUserInventory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryFactory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryScope;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

/**
 * Stores the inventories of one user per file.
 *
 * @author Dev7ex
 * @since 26.12.2026
 */
@RequiredArgsConstructor
final class JsonWorldUserInventoryStorage {

    private static final String FILE_EXTENSION = ".json";
    private static final String TEMPORARY_EXTENSION = ".tmp";
    private static final String ACTIVE = "active";
    private static final String INVENTORIES = "inventories";
    private static final String CONTENTS = "contents";
    private static final String ENDER_CHEST = "ender-chest";
    private static final Gson GSON = new Gson();

    private final File directory;
    private final WorldUserInventoryFactory inventoryFactory;

    @NotNull
    Snapshot read(@NotNull final UUID uniqueId) throws IOException {
        final File file = this.getFile(uniqueId);

        if (!file.isFile()) {
            return new Snapshot(null, Map.of());
        }

        try (final Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            final JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            final Map<WorldUserInventoryScope, WorldUserInventory> inventories = new HashMap<>();
            final JsonObject stored = root.has(JsonWorldUserInventoryStorage.INVENTORIES)
                    ? root.getAsJsonObject(JsonWorldUserInventoryStorage.INVENTORIES)
                    : new JsonObject();

            for (final Map.Entry<String, JsonElement> entry : stored.entrySet()) {
                final WorldUserInventoryScope scope = WorldUserInventoryScope.fromString(entry.getKey());

                if (scope == null) {
                    continue;
                }
                final JsonObject inventory = entry.getValue().getAsJsonObject();

                inventories.put(scope, this.inventoryFactory.create(uniqueId, scope,
                        this.decode(inventory.get(JsonWorldUserInventoryStorage.CONTENTS)),
                        this.decode(inventory.get(JsonWorldUserInventoryStorage.ENDER_CHEST))));
            }
            final WorldUserInventoryScope activeScope = root.has(JsonWorldUserInventoryStorage.ACTIVE)
                    ? WorldUserInventoryScope.fromString(root.get(JsonWorldUserInventoryStorage.ACTIVE).getAsString())
                    : null;

            return new Snapshot(activeScope, inventories);

        } catch (final RuntimeException exception) {
            throw new IOException(String.format("Invalid inventory file %s", file.getName()), exception);
        }
    }

    void write(@NotNull final UUID uniqueId, @Nullable final WorldUserInventoryScope activeScope,
               @NotNull final Collection<WorldUserInventory> inventories) throws IOException {
        final JsonObject root = new JsonObject();
        final JsonObject stored = new JsonObject();

        if (activeScope != null) {
            root.addProperty(JsonWorldUserInventoryStorage.ACTIVE, activeScope.asString());
        }

        for (final WorldUserInventory inventory : inventories) {
            final JsonObject entry = new JsonObject();

            entry.addProperty(JsonWorldUserInventoryStorage.CONTENTS, this.encode(inventory.getContents()));
            entry.addProperty(JsonWorldUserInventoryStorage.ENDER_CHEST, this.encode(inventory.getEnderChestContents()));
            stored.add(inventory.getScope().asString(), entry);
        }
        root.add(JsonWorldUserInventoryStorage.INVENTORIES, stored);

        Files.createDirectories(this.directory.toPath());

        final Path path = this.getFile(uniqueId).toPath();
        final Path temporaryPath = path.resolveSibling(path.getFileName() + JsonWorldUserInventoryStorage.TEMPORARY_EXTENSION);

        try {
            Files.writeString(temporaryPath, JsonWorldUserInventoryStorage.GSON.toJson(root), StandardCharsets.UTF_8);

            try {
                Files.move(temporaryPath, path, StandardCopyOption.ATOMIC_MOVE);

            } catch (final AtomicMoveNotSupportedException exception) {
                Files.move(temporaryPath, path, StandardCopyOption.REPLACE_EXISTING);
            }

        } finally {
            Files.deleteIfExists(temporaryPath);
        }
    }

    @NotNull
    private String encode(@NotNull final ItemStack[] items) {
        final ItemStack[] normalized = Arrays.stream(items)
                .map(item -> (item == null) ? new ItemStack(Material.AIR) : item)
                .toArray(ItemStack[]::new);

        return Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(normalized));
    }

    @NotNull
    private ItemStack[] decode(@Nullable final JsonElement element) {
        if ((element == null) || (element.isJsonNull())) {
            return new ItemStack[0];
        }
        return ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(element.getAsString()));
    }

    @NotNull
    private File getFile(@NotNull final UUID uniqueId) {
        return new File(this.directory, uniqueId + JsonWorldUserInventoryStorage.FILE_EXTENSION);
    }

    @Getter(AccessLevel.PACKAGE)
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    static final class Snapshot {

        @Nullable
        private final WorldUserInventoryScope activeScope;

        private final Map<WorldUserInventoryScope, WorldUserInventory> inventories;

    }

}
