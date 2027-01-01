package com.dev7ex.multiworld.user.inventory;

import com.dev7ex.multiworld.api.user.inventory.WorldUserInventory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryFactory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryScope;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryState;
import com.google.gson.JsonArray;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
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

        if (!Files.exists(file.toPath())) {
            return new Snapshot(null, Map.of());
        }

        try (final Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            final JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (root.has("version") && root.get("version").getAsInt() != 2) {
                throw new IOException("Unsupported inventory format: " + file.getName());
            }
            if (root.has("pending")) {
                throw new IOException("Uncommitted inventory transfer in " + file.getName() + "; manual recovery required");
            }
            if (root.has("version") && !root.has(INVENTORIES)) {
                throw new IOException("Missing inventory data");
            }
            final Map<WorldUserInventoryScope, WorldUserInventory> inventories = new HashMap<>();
            final JsonObject stored = root.has(JsonWorldUserInventoryStorage.INVENTORIES)
                    ? root.getAsJsonObject(JsonWorldUserInventoryStorage.INVENTORIES)
                    : new JsonObject();

            for (final Map.Entry<String, JsonElement> entry : stored.entrySet()) {
                final WorldUserInventoryScope scope = WorldUserInventoryScope.fromString(entry.getKey());

                if (scope == null || !scope.asString().equals(entry.getKey()) || inventories.containsKey(scope)) {
                    throw new IOException("Invalid inventory scope: " + entry.getKey());
                }
                final JsonObject inventory = entry.getValue().getAsJsonObject();

                inventories.put(scope, this.inventoryFactory.create(uniqueId, scope,
                        this.decode(inventory.get(JsonWorldUserInventoryStorage.CONTENTS)),
                        this.decode(inventory.get(JsonWorldUserInventoryStorage.ENDER_CHEST)),
                        this.readState(inventory)));
            }
            final WorldUserInventoryScope activeScope = root.has(JsonWorldUserInventoryStorage.ACTIVE)
                    ? WorldUserInventoryScope.fromString(root.get(JsonWorldUserInventoryStorage.ACTIVE).getAsString())
                    : null;

            if (root.has(ACTIVE) && (activeScope == null
                    || !activeScope.asString().equals(root.get(ACTIVE).getAsString()))) {
                throw new IOException("Invalid active inventory scope");
            }
            return new Snapshot(activeScope, inventories);

        } catch (final RuntimeException exception) {
            throw new IOException(String.format("Invalid inventory file %s", file.getName()), exception);
        }
    }

    void write(@NotNull final UUID uniqueId, @Nullable final WorldUserInventoryScope activeScope,
               @Nullable final WorldUserInventoryScope pendingScope,
               @NotNull final Collection<WorldUserInventory> inventories) throws IOException {
        final JsonObject root = new JsonObject();
        final JsonObject stored = new JsonObject();
        root.addProperty("version", 2);
        if (pendingScope != null) {
            root.addProperty("pending", pendingScope.asString());
        }

        if (activeScope != null) {
            root.addProperty(JsonWorldUserInventoryStorage.ACTIVE, activeScope.asString());
        }

        for (final WorldUserInventory inventory : inventories) {
            final JsonObject entry = new JsonObject();

            entry.addProperty(JsonWorldUserInventoryStorage.CONTENTS, this.encode(inventory.getContents()));
            entry.addProperty(JsonWorldUserInventoryStorage.ENDER_CHEST, this.encode(inventory.getEnderChestContents()));
            entry.add("state", this.writeState(inventory.getState()));
            stored.add(inventory.getScope().asString(), entry);
        }
        root.add(JsonWorldUserInventoryStorage.INVENTORIES, stored);

        Files.createDirectories(this.directory.toPath());

        final Path path = this.getFile(uniqueId).toPath();
        final Path temporaryPath = path.resolveSibling(path.getFileName() + JsonWorldUserInventoryStorage.TEMPORARY_EXTENSION);

        try {
            final byte[] bytes = JsonWorldUserInventoryStorage.GSON.toJson(root).getBytes(StandardCharsets.UTF_8);
            try (final java.nio.channels.FileChannel channel = java.nio.channels.FileChannel.open(temporaryPath,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                    java.nio.file.StandardOpenOption.WRITE)) {
                final java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
                channel.force(true);
            }

            try {
                Files.move(temporaryPath, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);

            } catch (final AtomicMoveNotSupportedException exception) {
                throw new IOException("Inventory storage requires atomic file replacement", exception);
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
        if (element == null || element.isJsonNull()) {
            throw new IllegalArgumentException("Missing inventory contents");
        }
        return ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(element.getAsString()));
    }

    @NotNull
    private JsonObject writeState(@NotNull final WorldUserInventoryState state) {
        final JsonObject object = new JsonObject();
        object.addProperty("health", state.health());
        object.addProperty("food-level", state.foodLevel());
        object.addProperty("saturation", state.saturation());
        object.addProperty("exhaustion", state.exhaustion());
        object.addProperty("level", state.level());
        object.addProperty("experience", state.experience());
        object.addProperty("total-experience", state.totalExperience());
        object.addProperty("held-item-slot", state.heldItemSlot());
        object.addProperty("game-mode", state.gameMode().name());
        final JsonArray effects = new JsonArray();
        for (final PotionEffect effect : state.effects()) {
            final JsonObject entry = new JsonObject();
            entry.addProperty("type", effect.getType().getKey().asString());
            entry.addProperty("duration", effect.getDuration());
            entry.addProperty("amplifier", effect.getAmplifier());
            entry.addProperty("ambient", effect.isAmbient());
            entry.addProperty("particles", effect.hasParticles());
            entry.addProperty("icon", effect.hasIcon());
            effects.add(entry);
        }
        object.add("effects", effects);
        return object;
    }

    @NotNull
    private WorldUserInventoryState readState(@NotNull final JsonObject inventory) {
        // Old snapshots only contained items. New state starts with safe defaults.
        if (!inventory.has("state")) {
            return WorldUserInventoryState.empty();
        }
        final JsonObject object = inventory.getAsJsonObject("state");
        final List<PotionEffect> effects = new ArrayList<>();
        for (final JsonElement element : object.getAsJsonArray("effects")) {
            final JsonObject entry = element.getAsJsonObject();
            final NamespacedKey key = NamespacedKey.fromString(entry.get("type").getAsString());
            final PotionEffectType type = key == null ? null : PotionEffectType.getByKey(key);
            if (type == null) {
                throw new IllegalArgumentException("Unknown stored potion effect");
            }
            effects.add(new PotionEffect(type, entry.get("duration").getAsInt(),
                    entry.get("amplifier").getAsInt(), entry.get("ambient").getAsBoolean(),
                    entry.get("particles").getAsBoolean(), entry.get("icon").getAsBoolean()));
        }
        return new WorldUserInventoryState(object.get("health").getAsDouble(),
                object.get("food-level").getAsInt(), object.get("saturation").getAsFloat(),
                object.get("exhaustion").getAsFloat(), object.get("level").getAsInt(),
                object.get("experience").getAsFloat(), object.get("total-experience").getAsInt(),
                object.get("held-item-slot").getAsInt(), GameMode.valueOf(object.get("game-mode").getAsString()), effects);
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
