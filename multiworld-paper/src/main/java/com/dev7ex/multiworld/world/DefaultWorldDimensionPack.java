package com.dev7ex.multiworld.world;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.util.FileUtil;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldResolver;
import com.dev7ex.multiworld.api.world.WorldType;
import com.google.gson.*;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.*;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * @author MGG
 * @since 01.12.2026
 */
public class DefaultWorldDimensionPack {

    private static final String DATAPACKS_DIRECTORY = "datapacks";
    private static final String PACK_DIRECTORY = "multiworld";
    private static final String PACK_DESCRIPTION = "Managed by MultiWorld";
    private static final String PACK_METADATA_FILE = "pack.mcmeta";
    private static final String DATA_DIRECTORY = "data";
    private static final String DIMENSION_DIRECTORY = "dimension";
    private static final String DIMENSIONS_DIRECTORY = "dimensions";
    private static final String JSON_EXTENSION = ".json";
    private static final String VERSION_FILE = "version.json";
    private static final Set<NamespacedKey> VANILLA_KEYS = Set.of(
            NamespacedKey.minecraft("overworld"),
            NamespacedKey.minecraft("the_nether"),
            NamespacedKey.minecraft("the_end"));
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Object LOCK = new Object();

    private final MultiWorldApi multiWorldApi;

    public DefaultWorldDimensionPack(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
    }

    public void synchronize() {
        final WorldResolver resolver = this.multiWorldApi.getWorldResolver();

        if ((!this.multiWorldApi.getScheduler().isRegionized()) || (!resolver.isDimensionLayout())) {
            return;
        }

        synchronized (DefaultWorldDimensionPack.LOCK) {
            if (CanvasWorldUnloader.isCanvas(this.multiWorldApi.getScheduler())) {
                this.remove(resolver);
                return;
            }
            this.write(resolver);
        }
    }

    private void remove(@NotNull final WorldResolver resolver) {
        try {
            if (!(resolver instanceof final DefaultWorldResolver defaultWorldResolver)) {
                return;
            }
            final Path levelDirectory = defaultWorldResolver.getLevelDirectory();

            if (levelDirectory == null) {
                return;
            }
            final Path datapacksDirectory = levelDirectory.resolve(DefaultWorldDimensionPack.DATAPACKS_DIRECTORY).toAbsolutePath().normalize();
            final Path packDirectory = datapacksDirectory.resolve(DefaultWorldDimensionPack.PACK_DIRECTORY);
            final Path metadataFile = packDirectory.resolve(DefaultWorldDimensionPack.PACK_METADATA_FILE);

            if ((Files.isSymbolicLink(datapacksDirectory)) || (Files.isSymbolicLink(packDirectory)) || (!Files.isDirectory(packDirectory))
                    || (!Files.isRegularFile(metadataFile, LinkOption.NOFOLLOW_LINKS)) || (!this.isManagedPack(packDirectory, metadataFile))) {
                return;
            }
            final Path dataDirectory = packDirectory.resolve(DefaultWorldDimensionPack.DATA_DIRECTORY);
            final Set<Path> managedFiles = new HashSet<>();
            final List<Path> directories = new ArrayList<>();

            for (final WorldContext context : this.multiWorldApi.getWorldRegistry().getWorlds()) {
                if (!DefaultWorldDimensionPack.VANILLA_KEYS.contains(context.getKey())) {
                    managedFiles.add(dataDirectory.resolve(context.getKey().getNamespace()).resolve(DefaultWorldDimensionPack.DIMENSION_DIRECTORY)
                            .resolve(context.getKey().getKey() + DefaultWorldDimensionPack.JSON_EXTENSION).normalize());
                }
            }

            if (Files.isDirectory(dataDirectory, LinkOption.NOFOLLOW_LINKS)) {
                try (final Stream<Path> namespaces = Files.list(dataDirectory)) {
                    for (final Path namespaceDirectory : namespaces.filter(path -> Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)).toList()) {
                        final Path dimensionDirectory = namespaceDirectory.resolve(DefaultWorldDimensionPack.DIMENSION_DIRECTORY);

                        if (Files.isDirectory(dimensionDirectory, LinkOption.NOFOLLOW_LINKS)) {
                            this.deleteManagedDimensions(dimensionDirectory, managedFiles);
                            directories.add(dimensionDirectory);
                        }
                        directories.add(namespaceDirectory);
                    }
                }
                directories.add(dataDirectory);
            }

            for (final Path directory : directories) {
                this.deleteIfEmpty(directory);
            }

            try (final Stream<Path> children = Files.list(packDirectory)) {
                if (!children.allMatch(metadataFile::equals)) {
                    this.multiWorldApi.getLogger().warning(String.format("Kept the dimension data pack %s because it contains files that don't belong to registered Worlds", packDirectory));
                    return;
                }
            }
            Files.delete(metadataFile);
            Files.delete(packDirectory);
            this.multiWorldApi.getLogger().info(String.format("Removed the dimension data pack %s, Canvas loads Worlds while running", packDirectory));

        } catch (final IOException | RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, "Can't remove the dimension data pack", exception);
        }
    }

    private void deleteManagedDimensions(@NotNull final Path dimensionDirectory, @NotNull final Set<Path> managedFiles) throws IOException {
        try (final Stream<Path> dimensions = Files.list(dimensionDirectory)) {
            for (final Path dimension : dimensions.filter(path -> path.getFileName().toString().endsWith(DefaultWorldDimensionPack.JSON_EXTENSION)).toList()) {
                if ((!Files.isRegularFile(dimension, LinkOption.NOFOLLOW_LINKS)) || (!managedFiles.contains(dimension.normalize()))) {
                    this.multiWorldApi.getLogger().warning(String.format("Keeping %s: it doesn't belong to a registered World", dimension));
                    continue;
                }
                Files.delete(dimension);
            }
        }
    }

    private void deleteIfEmpty(@NotNull final Path directory) throws IOException {
        try (final Stream<Path> children = Files.list(directory)) {
            if (children.findAny().isPresent()) {
                return;
            }
        }
        Files.delete(directory);
    }

    private void write(@NotNull final WorldResolver resolver) {
        try {
            if (!(resolver instanceof final DefaultWorldResolver defaultWorldResolver)) {
                return;
            }
            final Path levelDirectory = defaultWorldResolver.getLevelDirectory();

            if (levelDirectory == null) {
                return;
            }
            final Path datapacksDirectory = levelDirectory.resolve(DefaultWorldDimensionPack.DATAPACKS_DIRECTORY).toAbsolutePath().normalize();
            final Path packDirectory = datapacksDirectory.resolve(DefaultWorldDimensionPack.PACK_DIRECTORY);
            final Path metadataFile = packDirectory.resolve(DefaultWorldDimensionPack.PACK_METADATA_FILE);

            if (!this.isManagedPack(packDirectory, metadataFile)) {
                this.multiWorldApi.getLogger().warning(String.format("The data pack %s isn't managed by MultiWorld, skipping the dimension data pack", packDirectory));
                return;
            }
            final Map<Path, String> dimensions = this.collectDimensions(resolver, levelDirectory, datapacksDirectory, packDirectory);

            if ((dimensions.isEmpty()) && (!Files.exists(packDirectory))) {
                return;
            }
            final JsonArray packFormat = this.findPackFormat();
            boolean changed = false;

            if (packFormat == null) {
                this.multiWorldApi.getLogger().warning("Can't read the data pack format of the server, only removing stale dimensions from the dimension data pack");

            } else {
                changed = this.writeFile(metadataFile, DefaultWorldDimensionPack.GSON.toJson(this.createMetadata(packFormat)));

                for (final Map.Entry<Path, String> entry : dimensions.entrySet()) {
                    changed |= this.writeFile(entry.getKey(), entry.getValue());
                }
            }
            changed |= this.deleteStaleDimensions(packDirectory, dimensions.keySet());

            if (!changed) {
                return;
            }
            this.multiWorldApi.getLogger().info(String.format("Dimension data pack updated ([%d] world(s)), restart the server to load them", dimensions.size()));
            this.multiWorldApi.getLogger().info("Per-world seeds aren't applied to data pack Worlds, they use the seed of the main World");

        } catch (final IOException | RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, "Can't update the dimension data pack", exception);
        }
    }

    @NotNull
    private Map<Path, String> collectDimensions(@NotNull final WorldResolver resolver, @NotNull final Path levelDirectory,
                                                @NotNull final Path datapacksDirectory, @NotNull final Path packDirectory) throws IOException {
        final Set<NamespacedKey> declaredKeys = this.findDeclaredKeys(datapacksDirectory, packDirectory);
        final Map<Path, String> dimensions = new LinkedHashMap<>();

        for (final WorldContext context : this.multiWorldApi.getWorldRegistry().getWorlds()) {
            final NamespacedKey key = context.getKey();

            if (DefaultWorldDimensionPack.VANILLA_KEYS.contains(key)) {
                continue;
            }

            if (DefaultWorldManager.isKnownGenerator(context.getGeneratorName())) {
                this.multiWorldApi.getLogger().warning(String.format("Skipping World %s in the dimension data pack: it uses the generator %s", context.getName(), context.getGeneratorName()));
                continue;
            }
            final Path file = packDirectory.resolve(DefaultWorldDimensionPack.DATA_DIRECTORY)
                    .resolve(key.getNamespace())
                    .resolve(DefaultWorldDimensionPack.DIMENSION_DIRECTORY)
                    .resolve(key.getKey() + DefaultWorldDimensionPack.JSON_EXTENSION);
            final Path normalizedFile = file.normalize();

            if ((!normalizedFile.startsWith(packDirectory)) || (!normalizedFile.equals(file))) {
                this.multiWorldApi.getLogger().warning(String.format("Skipping World %s: its key escapes the data pack", context.getName()));
                continue;
            }
            final File directory = resolver.resolveDirectory(context);
            final Path dimensionDirectory = levelDirectory.resolve(DefaultWorldDimensionPack.DIMENSIONS_DIRECTORY)
                    .resolve(key.getNamespace())
                    .resolve(key.getKey());

            if (!directory.isDirectory()) {
                this.multiWorldApi.getLogger().warning(String.format("Skipping World %s in the dimension data pack: its directory %s doesn't exist", context.getName(), directory));
                continue;
            }

            if (!directory.toPath().toAbsolutePath().normalize().equals(dimensionDirectory.toAbsolutePath().normalize())) {
                this.multiWorldApi.getLogger().warning(String.format("Skipping World %s in the dimension data pack: its directory %s isn't in the dimensions layout", context.getName(), directory));
                continue;
            }

            if (declaredKeys.contains(key)) {
                this.multiWorldApi.getLogger().warning(String.format("Skipping World %s in the dimension data pack: %s is already declared by another data pack", context.getName(), key));
                continue;
            }
            dimensions.put(normalizedFile, DefaultWorldDimensionPack.GSON.toJson(this.createDimension(context)));
        }
        return dimensions;
    }

    @NotNull
    private Set<NamespacedKey> findDeclaredKeys(@NotNull final Path datapacksDirectory, @NotNull final Path packDirectory) throws IOException {
        final Set<NamespacedKey> declaredKeys = new HashSet<>();

        if (!Files.isDirectory(datapacksDirectory)) {
            return declaredKeys;
        }

        try (final Stream<Path> packs = Files.list(datapacksDirectory)) {
            for (final Path pack : packs.toList()) {
                if ((!Files.isDirectory(pack)) || (pack.equals(packDirectory))) {
                    continue;
                }
                final Path dataDirectory = pack.resolve(DefaultWorldDimensionPack.DATA_DIRECTORY);

                if (!Files.isDirectory(dataDirectory)) {
                    continue;
                }

                try (final Stream<Path> namespaces = Files.list(dataDirectory)) {
                    for (final Path namespace : namespaces.toList()) {
                        final Path dimensionDirectory = namespace.resolve(DefaultWorldDimensionPack.DIMENSION_DIRECTORY);

                        for (final Path file : this.findDimensionFiles(dimensionDirectory)) {
                            final String path = dimensionDirectory.relativize(file).toString().replace(File.separatorChar, '/');
                            final NamespacedKey key = NamespacedKey.fromString(namespace.getFileName() + ":"
                                    + path.substring(0, path.length() - DefaultWorldDimensionPack.JSON_EXTENSION.length()));

                            if (key != null) {
                                declaredKeys.add(key);
                            }
                        }
                    }
                }
            }
        }
        return declaredKeys;
    }

    private boolean deleteStaleDimensions(@NotNull final Path packDirectory, @NotNull final Set<Path> dimensionFiles) throws IOException {
        final Path dataDirectory = packDirectory.resolve(DefaultWorldDimensionPack.DATA_DIRECTORY);

        if (!Files.isDirectory(dataDirectory)) {
            return false;
        }
        boolean changed = false;

        try (final Stream<Path> namespaces = Files.list(dataDirectory)) {
            for (final Path namespace : namespaces.toList()) {
                for (final Path file : this.findDimensionFiles(namespace.resolve(DefaultWorldDimensionPack.DIMENSION_DIRECTORY))) {
                    if (dimensionFiles.contains(file)) {
                        continue;
                    }
                    Files.delete(file);
                    changed = true;
                }
            }
        }

        try (final Stream<Path> paths = Files.walk(dataDirectory)) {
            for (final Path directory : paths.filter(Files::isDirectory).sorted(Comparator.reverseOrder()).toList()) {
                if (directory.equals(dataDirectory)) {
                    continue;
                }

                try (final Stream<Path> children = Files.list(directory)) {
                    if (children.findAny().isEmpty()) {
                        Files.delete(directory);
                    }
                }
            }
        }
        return changed;
    }

    @NotNull
    private List<Path> findDimensionFiles(@NotNull final Path dimensionDirectory) throws IOException {
        if (!Files.isDirectory(dimensionDirectory)) {
            return List.of();
        }

        try (final Stream<Path> paths = Files.walk(dimensionDirectory)) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(DefaultWorldDimensionPack.JSON_EXTENSION))
                    .toList();
        }
    }

    private boolean writeFile(@NotNull final Path file, @NotNull final String content) throws IOException {
        final byte[] bytes = content.getBytes(StandardCharsets.UTF_8);

        if ((Files.isRegularFile(file)) && (Arrays.equals(Files.readAllBytes(file), bytes))) {
            return false;
        }
        Files.createDirectories(file.getParent());
        final Path temporaryFile = file.resolveSibling(file.getFileName() + ".tmp");

        try {
            Files.write(temporaryFile, bytes);
            FileUtil.moveFile(temporaryFile.toFile(), file.toFile());

        } finally {
            Files.deleteIfExists(temporaryFile);
        }
        return true;
    }

    private boolean isManagedPack(@NotNull final Path packDirectory, @NotNull final Path metadataFile) throws IOException {
        if (!Files.exists(packDirectory)) {
            return true;
        }

        if (!Files.exists(metadataFile)) {
            try (final Stream<Path> children = Files.list(packDirectory)) {
                return children.findAny().isEmpty();
            }
        }

        try {
            final JsonElement root = JsonParser.parseString(Files.readString(metadataFile, StandardCharsets.UTF_8));

            if ((!root.isJsonObject()) || (!root.getAsJsonObject().has("pack")) || (!root.getAsJsonObject().get("pack").isJsonObject())) {
                return false;
            }
            final JsonElement description = root.getAsJsonObject().getAsJsonObject("pack").get("description");

            return (description != null) && (description.isJsonPrimitive())
                    && (DefaultWorldDimensionPack.PACK_DESCRIPTION.equals(description.getAsString()));

        } catch (final JsonParseException exception) {
            return false;
        }
    }

    @Nullable
    private JsonArray findPackFormat() {
        try (final InputStream inputStream = Bukkit.getServer().getClass().getClassLoader().getResourceAsStream(DefaultWorldDimensionPack.VERSION_FILE)) {
            if (inputStream == null) {
                return null;
            }
            final JsonElement root = JsonParser.parseReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));

            if ((!root.isJsonObject()) || (!root.getAsJsonObject().has("pack_version")) || (!root.getAsJsonObject().get("pack_version").isJsonObject())) {
                return null;
            }
            final JsonObject packVersion = root.getAsJsonObject().getAsJsonObject("pack_version");
            final JsonElement major = packVersion.get("data_major");
            final JsonElement minor = packVersion.get("data_minor");

            if ((major == null) || (minor == null) || (!major.isJsonPrimitive()) || (!minor.isJsonPrimitive())
                    || (!major.getAsJsonPrimitive().isNumber()) || (!minor.getAsJsonPrimitive().isNumber())) {
                return null;
            }
            final JsonArray packFormat = new JsonArray();
            packFormat.add(major.getAsInt());
            packFormat.add(minor.getAsInt());
            return packFormat;

        } catch (final IOException | RuntimeException exception) {
            return null;
        }
    }

    @NotNull
    private JsonObject createMetadata(@NotNull final JsonArray packFormat) {
        final JsonObject pack = new JsonObject();
        pack.addProperty("description", DefaultWorldDimensionPack.PACK_DESCRIPTION);
        pack.add("min_format", packFormat.deepCopy());
        pack.add("max_format", packFormat.deepCopy());

        final JsonObject metadata = new JsonObject();
        metadata.add("pack", pack);
        return metadata;
    }

    @NotNull
    private JsonObject createDimension(@NotNull final WorldContext context) {
        final JsonObject dimension = new JsonObject();
        dimension.addProperty("type", switch (context.getEnvironment()) {
            case NETHER -> "minecraft:the_nether";
            case THE_END -> "minecraft:the_end";
            default -> "minecraft:overworld";
        });
        dimension.add("generator", (context.getType() == WorldType.FLAT) ? this.createFlatGenerator() : this.createNoiseGenerator(context));
        return dimension;
    }

    @NotNull
    private JsonObject createNoiseGenerator(@NotNull final WorldContext context) {
        final JsonObject biomeSource = new JsonObject();
        final JsonObject generator = new JsonObject();
        generator.addProperty("type", "minecraft:noise");

        switch (context.getEnvironment()) {
            case NETHER -> {
                generator.addProperty("settings", "minecraft:nether");
                biomeSource.addProperty("type", "minecraft:multi_noise");
                biomeSource.addProperty("preset", "minecraft:nether");
            }
            case THE_END -> {
                generator.addProperty("settings", "minecraft:end");
                biomeSource.addProperty("type", "minecraft:the_end");
            }
            default -> {
                generator.addProperty("settings", switch (context.getType()) {
                    case LARGE_BIOMES -> "minecraft:large_biomes";
                    case AMPLIFIED -> "minecraft:amplified";
                    default -> "minecraft:overworld";
                });
                biomeSource.addProperty("type", "minecraft:multi_noise");
                biomeSource.addProperty("preset", "minecraft:overworld");
            }
        }
        generator.add("biome_source", biomeSource);
        return generator;
    }

    @NotNull
    private JsonObject createFlatGenerator() {
        final JsonArray layers = new JsonArray();
        layers.add(this.createLayer("minecraft:bedrock", 1));
        layers.add(this.createLayer("minecraft:dirt", 2));
        layers.add(this.createLayer("minecraft:grass_block", 1));

        final JsonObject settings = new JsonObject();
        settings.addProperty("biome", "minecraft:plains");
        settings.addProperty("features", false);
        settings.addProperty("lakes", false);
        settings.add("structure_overrides", new JsonArray());
        settings.add("layers", layers);

        final JsonObject generator = new JsonObject();
        generator.addProperty("type", "minecraft:flat");
        generator.add("settings", settings);
        return generator;
    }

    @NotNull
    private JsonObject createLayer(@NotNull final String block, final int height) {
        final JsonObject layer = new JsonObject();
        layer.addProperty("block", block);
        layer.addProperty("height", height);
        return layer;
    }

}
