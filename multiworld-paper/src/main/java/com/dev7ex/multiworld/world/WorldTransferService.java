package com.dev7ex.multiworld.world;

import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.util.FileUtil;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldDirectory;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
import com.dev7ex.multiworld.api.world.WorldLinks;
import com.dev7ex.multiworld.api.world.WorldProperty;
import com.dev7ex.multiworld.api.world.WorldType;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.regex.Pattern;

/**
 * Handles offline world transfers without removing the source during import or cloning.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class WorldTransferService {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Set<String> EXCLUDED_FILES = Set.of("uid.dat", "session.lock", "playerdata", "stats", "advancements");

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;

    public WorldTransferService(final MultiWorldPlugin plugin) {
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
    }

    public void cloneWorld(final CommandSender sender, final String sourceName, final String targetName) {
        this.plugin.getScheduler().runGlobal(() -> {
            try {
                final WorldContext source = this.offline(sender, sourceName);
                if (source == null || !this.validName(sender, targetName)) {
                    return;
                }
                final WorldContext target = source.clone();
                target.setKey(this.key(targetName));
                target.setName(targetName);
                target.setDirectoryName(targetName);
                target.setDisplayName(targetName);
                target.setCreatorName(sender.getName());
                target.setRegistrationTimestamp(System.currentTimeMillis());
                target.setLinks(WorldLinks.EMPTY);
                final Path original = this.plugin.getWorldResolver().resolveDirectory(source).toPath().toAbsolutePath().normalize();
                final Path destination = this.target(target);
                if (!this.available(sender, target, destination)) {
                    return;
                }
                if (!this.plugin.getWorldResolver().isDeletable(original.toFile())) {
                    this.invalid(sender, sourceName);
                    return;
                }
                // Refuse to copy a legacy folder into the native dimension layout.
                if (this.plugin.getWorldResolver().isDimensionLayout() && Files.isRegularFile(original.resolve("level.dat"))) {
                    this.invalid(sender, sourceName);
                    return;
                }
                if (!this.plugin.getBackupRegistry().lock(source)) {
                    this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_BUSY);
                    return;
                }
                this.copy(sender, source, target, original, destination, false);
            } catch (final RuntimeException | IOException exception) {
                this.plugin.getLogger().log(Level.WARNING, "World transfer failed", exception);
                this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
            }
        });
    }

    public void importWorld(final CommandSender sender, final String name, final WorldEnvironment environment, final Long seed, final WorldType type) {
        this.plugin.getScheduler().runGlobal(() -> {
            try {
                if (!this.validName(sender, name)) {
                    return;
                }
                final WorldGroup group = this.plugin.getGroupRegistry().getDefaultGroup();
                final long worldSeed = seed == null ? this.plugin.getWorldRegistry().findDefaultWorld().map(WorldContext::getSeed).orElse(0L) : seed;
                final WorldContext context = DefaultWorldContext.builder().setKey(this.key(name)).setName(name).setDisplayName(name)
                        .setColor(NamedTextColor.GRAY).setIcon(Material.GRASS_BLOCK).setCreatorName(sender.getName())
                        .setRegistrationTimestamp(System.currentTimeMillis()).setGroupId(group.getId()).setGroup(group)
                        .setEnvironment(environment).setType(type).setSeed(worldSeed).setGeneratorName("").build();
                final Path legacy = Bukkit.getWorldContainer().toPath().toAbsolutePath().normalize().resolve(name);
                final Path destination = this.target(context);
                if (this.plugin.getWorldRegistry().find(name).isPresent()
                        || this.plugin.getWorldRepository().exists(context)
                        || Bukkit.getWorld(name) != null || Bukkit.getWorld(context.getKey()) != null) {
                    this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_TARGET_EXISTS, Map.of("input", name));
                    return;
                }
                FileUtil.validatePath(destination);
                if (this.plugin.getWorldRegistry().getWorlds().stream().anyMatch(world -> {
                    final Path existing = this.plugin.getWorldResolver().resolveDirectory(world).toPath().toAbsolutePath().normalize();
                    return existing.equals(legacy) || existing.equals(destination);
                })) {
                    this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_TARGET_EXISTS, Map.of("input", name));
                    return;
                }
                // Register an already prepared native dimension or a legacy world in place.
                if (Files.isDirectory(destination, LinkOption.NOFOLLOW_LINKS)
                        && this.plugin.getWorldResolver().isDeletable(destination.toFile())
                        && (this.plugin.getWorldResolver().isDimensionLayout()
                            ? Files.isDirectory(destination.resolve("region"), LinkOption.NOFOLLOW_LINKS)
                            : Files.isRegularFile(destination.resolve("level.dat"), LinkOption.NOFOLLOW_LINKS))) {
                    this.register(sender, context, destination);
                    return;
                }
                // For modern layouts, copy only the selected legacy dimension, leaving the original intact.
                if (!this.plugin.getWorldResolver().isDimensionLayout()
                        || !Files.isRegularFile(legacy.resolve("level.dat"), LinkOption.NOFOLLOW_LINKS)
                        || !this.plugin.getWorldResolver().isDeletable(legacy.toFile())
                        || !this.available(sender, context, destination)) {
                    this.invalid(sender, name);
                    return;
                }
                final Path terrain = switch (environment) {
                    case NORMAL -> legacy;
                    case NETHER -> legacy.resolve("DIM-1");
                    case THE_END -> legacy.resolve("DIM1");
                };
                if (!Files.isDirectory(terrain.resolve("region"), LinkOption.NOFOLLOW_LINKS)) {
                    this.invalid(sender, name);
                    return;
                }
                this.copy(sender, null, context, terrain, destination, true);
            } catch (final RuntimeException | IOException exception) {
                this.plugin.getLogger().log(Level.WARNING, "World transfer failed", exception);
                this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
            }
        });
    }

    public void renameWorld(final CommandSender sender, final String sourceName, final String targetName) {
        this.plugin.getScheduler().runGlobal(() -> {
            try {
                final WorldContext source = this.offline(sender, sourceName);
                if (source == null || !this.validName(sender, targetName)) {
                    return;
                }
                if (this.plugin.getWorldRegistry().find(targetName).isPresent() || Bukkit.getWorld(targetName) != null
                        || this.plugin.getWorldRegistry().getWorlds().stream().anyMatch(world -> world != source
                            && world.getDirectoryName().equalsIgnoreCase(targetName))) {
                    this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_TARGET_EXISTS, Map.of("input", targetName));
                    return;
                }
                // Keep both the namespaced key and the physical legacy folder stable.
                final String folder = source.getDirectoryName();
                this.plugin.getWorldRepository().update(source, WorldProperty.DIRECTORY_NAME, folder);
                source.setDirectoryName(folder);
                this.plugin.getWorldRepository().update(source, WorldProperty.NAME, targetName);
                source.setName(targetName);
                if (source.getDisplayName().equalsIgnoreCase(sourceName)) {
                    this.plugin.getWorldRepository().update(source, WorldProperty.DISPLAY_NAME, targetName);
                    source.setDisplayName(targetName);
                }
                this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_RENAMED,
                        Map.of("world_name", sourceName, "input", targetName));
            } catch (final RuntimeException exception) {
                this.plugin.getLogger().log(Level.WARNING, "World transfer failed", exception);
                this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
            }
        });
    }

    private WorldContext offline(final CommandSender sender, final String name) {
        final WorldContext context = this.plugin.getWorldRegistry().find(name).orElse(null);
        if (context == null) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_EXISTS, Map.of("world_name", name));
        } else if (this.plugin.getWorldRegistry().findDefaultWorld().map(world -> world.getKey().equals(context.getKey())).orElse(true)) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_PROTECTED);
        } else if (context.isLoaded()) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_UNLOAD_FIRST, Map.of("world_name", name));
        } else if (this.plugin.getBackupRegistry().isLocked(context)) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_BUSY);
        } else {
            return context;
        }
        return null;
    }

    private void copy(final CommandSender sender, final WorldContext locked, final WorldContext target,
                      final Path source, final Path destination, final boolean terrainOnly) {
        try {
            this.plugin.getScheduler().runAsync(() -> {
                Path stage = null;
                try {
                    FileUtil.validatePath(source);
                    FileUtil.validatePath(destination);
                    Files.createDirectories(destination.getParent());
                    stage = Files.createTempDirectory(destination.getParent(), ".multiworld-copy-");
                    if (terrainOnly) {
                        for (final String folder : new String[]{"region", "entities", "poi"}) {
                            final Path from = source.resolve(folder);
                            if (Files.notExists(from, LinkOption.NOFOLLOW_LINKS)) {
                                continue;
                            }
                            final Path to = Files.createDirectory(stage.resolve(folder));
                            FileUtil.copyDirectory(from, to, WorldTransferService.EXCLUDED_FILES);
                        }
                    } else {
                        FileUtil.copyDirectory(source, stage, WorldTransferService.EXCLUDED_FILES);
                    }
                    final Path completed = stage;
                    this.plugin.getScheduler().runGlobal(() -> {
                        try {
                            if (!this.available(sender, target, destination)) {
                                return;
                            }
                            if (locked != null && locked.isLoaded()) {
                                this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_BUSY);
                                return;
                            }
                            FileUtil.validatePath(destination);
                            Files.move(completed, destination);
                            this.register(sender, target, destination);
                        } catch (final IOException | RuntimeException exception) {
                            this.plugin.getLogger().log(Level.WARNING, "World transfer failed", exception);
                            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
                        } finally {
                            this.cleanup(completed);
                            if (locked != null) {
                                this.plugin.getBackupRegistry().unlock(locked);
                            }
                        }
                    });
                } catch (final IOException | RuntimeException exception) {
                    if (stage != null) {
                        this.cleanup(stage);
                    }
                    this.plugin.getScheduler().runGlobal(() -> {
                        if (locked != null) {
                            this.plugin.getBackupRegistry().unlock(locked);
                        }
                        this.plugin.getLogger().log(Level.WARNING, "World transfer failed", exception);
                        this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
                    });
                }
            });
        } catch (final RuntimeException exception) {
            if (locked != null) {
                this.plugin.getBackupRegistry().unlock(locked);
            }
            throw exception;
        }
    }

    private void cleanup(final Path stage) {
        // Only a directory created by this operation may be removed.
        try {
            if (Files.exists(stage, LinkOption.NOFOLLOW_LINKS)) {
                FileUtil.deleteDirectory(stage);
            }
        } catch (final IOException exception) {
            this.plugin.getLogger().warning("A temporary world copy could not be removed: " + stage.getFileName());
        }
    }

    private void register(final CommandSender sender, final WorldContext context, final Path path) {
        context.setDirectory(new WorldDirectory(path.toFile()));
        this.plugin.getWorldRepository().insert(context);
        this.plugin.getWorldRegistry().register(context);
        new DefaultWorldDimensionPack(this.plugin).synchronize();
        this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_TRANSFER_REGISTERED, Map.of("world_name", context.getName()));
    }

    private Path target(final WorldContext context) throws IOException {
        if (this.plugin.getWorldResolver() instanceof final DefaultWorldResolver resolver && resolver.isDimensionLayout()) {
            final Path level = resolver.getLevelDirectory();
            if (level == null) {
                throw new IOException("Cannot resolve server level");
            }
            return level.toAbsolutePath().normalize().resolve("dimensions").resolve(context.getKey().getNamespace()).resolve(context.getKey().getKey());
        }
        return Bukkit.getWorldContainer().toPath().toAbsolutePath().normalize().resolve(context.getName());
    }

    private NamespacedKey key(final String name) {
        return new NamespacedKey(this.plugin, name.toLowerCase(Locale.ROOT));
    }

    private boolean available(final CommandSender sender, final WorldContext context, final Path directory) {
        if (this.plugin.getWorldRegistry().find(context.getName()).isPresent()
                || this.plugin.getWorldRegistry().find(context.getKey()).isPresent()
                || this.plugin.getWorldRegistry().getWorlds().stream().anyMatch(world -> world.getDirectoryName().equalsIgnoreCase(context.getName()))
                || this.plugin.getWorldRepository().exists(context) || Bukkit.getWorld(context.getName()) != null
                || Bukkit.getWorld(context.getKey()) != null || Files.exists(directory, LinkOption.NOFOLLOW_LINKS)) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_TARGET_EXISTS, Map.of("input", context.getName()));
            return false;
        }
        return true;
    }

    private boolean validName(final CommandSender sender, final String name) {
        if (WorldTransferService.NAME.matcher(name).matches()) {
            return true;
        }
        this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_INVALID_NAME, Map.of("input", name));
        return false;
    }

    private void invalid(final CommandSender sender, final String name) {
        this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_TRANSFER_INVALID, Map.of("input", name));
    }
}
