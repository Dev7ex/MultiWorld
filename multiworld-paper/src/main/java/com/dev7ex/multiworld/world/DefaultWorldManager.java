package com.dev7ex.multiworld.world;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.event.world.WorldCreateEvent;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.util.BukkitUtil;
import com.dev7ex.multiworld.api.world.*;
import com.dev7ex.multiworld.api.world.WorldType;
import com.dev7ex.multiworld.api.world.backup.WorldBackupRegistry;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.result.WorldLifecycleResult;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.util.TriState;
import org.apache.commons.io.FileUtils;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DefaultWorldManager implements WorldManager {

    private static final String UNKNOWN_GENERATOR = "Unknown";
    private static final String LEVEL_FILE = "level.dat";
    private static final String PREVIOUS_SUFFIX = "previous";
    private static final String DIMENSIONS_DIRECTORY = "dimensions";
    private static final Pattern WORLD_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");
    private static final String UNKNOWN_CREATOR = "Unknown";
    private static final String SPAWN_CHUNK_RADIUS_RULE = "spawnChunkRadius";
    private static final long TELEPORT_TIMEOUT_SECONDS = 30L;
    private static final Pattern LEFTOVER_PATTERN = Pattern.compile("^(.+)\\.(previous|restoring|deleted|deleting)-(\\d{13})$");
    private static final Set<NamespacedKey> PROTECTED_WORLD_KEYS = Set.of(
            NamespacedKey.minecraft("overworld"),
            NamespacedKey.minecraft("the_nether"),
            NamespacedKey.minecraft("the_end"));

    private final MultiWorldApi multiWorldApi;
    private final Set<NamespacedKey> unloadingWorlds = ConcurrentHashMap.newKeySet();
    private volatile boolean runtimeUnsupported = false;

    public DefaultWorldManager(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
    }

    @Override
    public @Nullable WorldContext create(@NotNull final Audience audience, @NotNull final WorldCreator worldCreator) {
        BukkitUtil.checkPrimaryThread();

        if ((this.isCanvas()) && (!this.multiWorldApi.getScheduler().isGlobalThread())) {
            this.multiWorldApi.getScheduler().runTask(() -> {
                try {
                    this.create(audience, worldCreator);

                } catch (final RuntimeException exception) {
                    this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't create World %s", worldCreator.name()), exception);
                    this.sendMessage(audience, WorldLocalizationEntry.COMMAND_WORLD_CREATE_FAILED, worldCreator.name());
                }
            });
            return null;
        }
        final String worldName = worldCreator.name();
        final boolean dimensionPack = this.isDimensionPackCreate(worldCreator);

        if ((this.runtimeUnsupported) && (!dimensionPack)) {
            this.multiWorldApi.getLogger().warning(String.format("Can't create World %s: the server doesn't support creating Worlds while running", worldName));
            this.sendMessage(audience, WorldLocalizationEntry.MESSAGE_WORLD_RUNTIME_UNSUPPORTED, worldName);
            return null;
        }

        if (!DefaultWorldManager.WORLD_NAME_PATTERN.matcher(worldName).matches()) {
            this.sendMessage(audience, WorldLocalizationEntry.MESSAGE_WORLD_NAME_INVALID, worldName);
            return null;
        }

        if ((this.unloadingWorlds.contains(worldCreator.key())) || (Bukkit.getWorld(worldCreator.key()) != null) || (Bukkit.getWorld(worldName) != null)
                || (this.multiWorldApi.getWorldRegistry().find(worldCreator.key()).isPresent())
                || (this.multiWorldApi.getWorldRegistry().find(worldName).isPresent())) {
            this.sendMessage(audience, WorldLocalizationEntry.MESSAGE_WORLD_ALREADY_EXISTS, worldName);
            return null;
        }
        final WorldGroup defaultGroup = this.multiWorldApi.getGroupRegistry().getDefaultGroup();
        final WorldContext context = DefaultWorldContext.builder()
                .setKey(worldCreator.key())
                .setName(worldName)
                .setDisplayName(worldName)
                .setColor(NamedTextColor.GRAY)
                .setIcon(Material.GRASS_BLOCK)
                .setCreatorName(audience.get(Identity.NAME).orElse(DefaultWorldManager.UNKNOWN_CREATOR))
                .setRegistrationTimestamp(System.currentTimeMillis())
                .setGroupId(defaultGroup.getId())
                .setGroup(defaultGroup)
                .setEnvironment(WorldEnvironment.ofBukkit(worldCreator.environment()))
                .setType(WorldType.ofBukkit(worldCreator.type()))
                .setSeed(worldCreator.seed())
                .build();

        if ((worldCreator instanceof final WorldBuilder worldBuilder) && (worldBuilder.getGeneratorName() != null)) {
            context.setGeneratorName(worldBuilder.getGeneratorName());
        }
        final File directory = this.multiWorldApi.getWorldResolver().resolveDirectory(context);

        if (directory.exists()) {
            this.sendMessage(audience, WorldLocalizationEntry.MESSAGE_WORLD_DIRECTORY_EXISTS, worldName);
            return null;
        }
        this.sendMessage(audience, WorldLocalizationEntry.COMMAND_WORLD_CREATE_STARTING, worldName);

        final WorldCreateEvent event = new WorldCreateEvent(context, audience);
        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            if (event.isNotifyOnCancel()) {
                this.sendMessage(audience, WorldLocalizationEntry.COMMAND_WORLD_CREATE_CANCELLED, worldName);
            }
            return null;
        }

        if (dimensionPack) {
            return this.createInDimensionPack(audience, context, directory);
        }
        World world = null;
        final GameRule<?> spawnChunkRadius = GameRule.getByName(DefaultWorldManager.SPAWN_CHUNK_RADIUS_RULE);
        final boolean deferSpawnChunks = (spawnChunkRadius != null) && (this.isSpawnLoadingUnset(worldCreator));

        try {
            if (deferSpawnChunks) {
                worldCreator.keepSpawnLoaded(TriState.FALSE);
            }
            world = worldCreator.createWorld();

            if (world == null) {
                throw new IllegalStateException("The server returned no World");
            }

            if (deferSpawnChunks) {
                this.restoreGameRule(world, spawnChunkRadius);
            }
            context.setKey(world.getKey());
            context.setName(world.getName());
            context.setEnvironment(WorldEnvironment.ofBukkit(world.getEnvironment()));
            context.setSeed(world.getSeed());
            context.setDirectory(new WorldDirectory(world.getWorldFolder()));

            if (this.multiWorldApi.getWorldRepository().exists(context)) {
                this.multiWorldApi.getWorldRepository().delete(context);
            }
            this.multiWorldApi.getWorldRepository().insert(context);
            this.multiWorldApi.getWorldRegistry().register(context);

        } catch (final RuntimeException | LinkageError exception) {
            if (this.isRuntimeUnsupported(world, exception)) {
                this.multiWorldApi.getLogger().warning(String.format("Can't create World %s: the server doesn't support creating Worlds while running", worldName));
                this.sendMessage(audience, WorldLocalizationEntry.MESSAGE_WORLD_RUNTIME_UNSUPPORTED, worldName);

            } else {
                this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't create World %s", worldName), exception);
                this.sendMessage(audience, WorldLocalizationEntry.COMMAND_WORLD_CREATE_FAILED, worldName);
            }

            try {
                this.rollbackCreate(context, world, directory);

            } catch (final RuntimeException rollbackException) {
                this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't roll back the failed World %s", worldName), rollbackException);
            }
            return null;

        } finally {
            if (deferSpawnChunks) {
                worldCreator.keepSpawnLoaded(TriState.NOT_SET);
            }
        }
        this.sendMessage(audience, WorldLocalizationEntry.COMMAND_WORLD_CREATE_FINISHING, worldName);
        return context;
    }

    private boolean isSpawnLoadingUnset(@NotNull final WorldCreator worldCreator) {
        try {
            return worldCreator.keepSpawnLoaded() == TriState.NOT_SET;

        } catch (final LinkageError error) {
            return false;
        }
    }

    private <T> void restoreGameRule(@NotNull final World world, @NotNull final GameRule<T> gameRule) {
        final T defaultValue = world.getGameRuleDefault(gameRule);

        if (defaultValue != null) {
            world.setGameRule(gameRule, defaultValue);
        }
    }

    @Override
    public @NotNull WorldLifecycleResult load(@NotNull final Audience audience, @NotNull final NamespacedKey key) {
        return this.loadWorld(audience, key, false);
    }

    @Override
    public void load(@NotNull final Audience audience, @NotNull final NamespacedKey key, @NotNull final Consumer<WorldLifecycleResult> callback) {
        this.loadWorld(audience, key, false, callback);
    }

    public void loadDuringBackup(@NotNull final Audience audience, @NotNull final NamespacedKey key, @NotNull final Consumer<WorldLifecycleResult> callback) {
        this.loadWorld(audience, key, true, callback);
    }

    @NotNull
    private WorldLifecycleResult loadWorld(@NotNull final Audience audience, @NotNull final NamespacedKey key, final boolean ignoreBackupLock) {
        BukkitUtil.checkPrimaryThread();

        if (this.unloadingWorlds.contains(key)) {
            this.multiWorldApi.getLogger().warning(String.format("Can't load World %s: the World is being unloaded", key));
            return WorldLifecycleResult.FAILED;
        }

        if (Bukkit.getWorld(key) != null) {
            return WorldLifecycleResult.ALREADY_LOADED;
        }

        if (this.runtimeUnsupported) {
            this.multiWorldApi.getLogger().warning(String.format("Can't load World %s: the server doesn't support loading Worlds while running", key));
            return WorldLifecycleResult.UNSUPPORTED;
        }
        final Optional<WorldContext> optionalContext = this.multiWorldApi.getWorldRegistry().find(key);

        if (optionalContext.isEmpty()) {
            this.multiWorldApi.getLogger().warning(String.format("Can't load World %s: not registered", key));
            return WorldLifecycleResult.FAILED;
        }
        final WorldContext context = optionalContext.get();

        if ((!ignoreBackupLock) && (this.multiWorldApi.getBackupRegistry().isLocked(context))) {
            this.multiWorldApi.getLogger().warning(String.format("Can't load World %s: a backup operation is running", context.getName()));
            return WorldLifecycleResult.FAILED;
        }

        final File directory = this.multiWorldApi.getWorldResolver().resolveDirectory(context);

        if (!directory.isDirectory()) {
            this.multiWorldApi.getLogger().warning(String.format("Can't load World %s: directory not found", context.getName()));
            return WorldLifecycleResult.FAILED;
        }

        if ((this.isCanvas()) && (!this.multiWorldApi.getScheduler().isGlobalThread())) {
            this.multiWorldApi.getLogger().warning(String.format("Can't load World %s: Worlds can only be loaded on the global region thread", context.getName()));
            return WorldLifecycleResult.FAILED;
        }

        if ((!this.multiWorldApi.getWorldResolver().isDimensionLayout()) && (!new File(directory, DefaultWorldManager.LEVEL_FILE).isFile())) {
            this.multiWorldApi.getLogger().warning(String.format("Can't load World %s: %s not found", context.getName(), DefaultWorldManager.LEVEL_FILE));
            return WorldLifecycleResult.FAILED;
        }

        try {
            final WorldBuilder worldBuilder = (this.multiWorldApi.getWorldResolver().isDimensionLayout() ? new WorldBuilder(key) : new WorldBuilder(context.getDirectoryName(), key))
                    .environment(context.getEnvironment())
                    .type(context.getType())
                    .seed(context.getSeed());

            if (!this.applyGenerator(context, worldBuilder)) {
                return WorldLifecycleResult.FAILED;
            }
            final World world = worldBuilder.createWorld();

            if (world == null) {
                this.multiWorldApi.getLogger().warning(String.format("Can't load World %s", context.getName()));
                return WorldLifecycleResult.FAILED;
            }
            context.setDirectory(new WorldDirectory(world.getWorldFolder()));
            if (!this.multiWorldApi.getScheduler().isRegionized()) {
                try {
                    context.getFlags().apply(world);
                } catch (final RuntimeException exception) {
                    this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot apply flags for " + key, exception);
                }
            }
            return WorldLifecycleResult.SUCCESS;

        } catch (final RuntimeException | LinkageError exception) {
            if (this.isRuntimeUnsupported(null, exception)) {
                this.multiWorldApi.getLogger().warning(String.format("Can't load World %s: the server doesn't support loading Worlds while running", context.getName()));
                return WorldLifecycleResult.UNSUPPORTED;
            }
            this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't load World %s", context.getName()), exception);
            return WorldLifecycleResult.FAILED;
        }
    }

    private void loadWorld(@NotNull final Audience audience, @NotNull final NamespacedKey key, final boolean ignoreBackupLock,
                           @NotNull final Consumer<WorldLifecycleResult> callback) {
        final Consumer<WorldLifecycleResult> resultCallback = DefaultWorldManager.once(callback);
        this.runGlobal(key, resultCallback, () -> resultCallback.accept(this.loadWorld(audience, key, ignoreBackupLock)));
    }

    @Override
    public @NotNull WorldLifecycleResult unload(@NotNull final Audience audience, @NotNull final NamespacedKey key, final boolean save) {
        return this.unloadWorld(audience, key, save, false);
    }

    @Override
    public void unload(@NotNull final Audience audience, @NotNull final NamespacedKey key, final boolean save, @NotNull final Consumer<WorldLifecycleResult> callback) {
        this.unloadWorld(audience, key, save, false, callback);
    }

    public void unloadDuringBackup(@NotNull final Audience audience, @NotNull final NamespacedKey key, final boolean save, @NotNull final Consumer<WorldLifecycleResult> callback) {
        this.unloadWorld(audience, key, save, true, callback);
    }

    @NotNull
    private WorldLifecycleResult unloadWorld(@NotNull final Audience audience, @NotNull final NamespacedKey key, final boolean save, final boolean ignoreBackupLock) {
        BukkitUtil.checkPrimaryThread();

        final World world = Bukkit.getWorld(key);

        if (world == null) {
            return WorldLifecycleResult.NOT_LOADED;
        }

        if (this.isCanvas()) {
            this.multiWorldApi.getLogger().warning(String.format("Can't unload World %s: Canvas only supports unloading Worlds asynchronously", world.getName()));
            return WorldLifecycleResult.UNSUPPORTED;
        }

        if (this.multiWorldApi.getScheduler().isRegionized()) {
            this.multiWorldApi.getLogger().warning(String.format("Can't unload World %s: Folia doesn't support unloading Worlds while running", world.getName()));
            return WorldLifecycleResult.UNSUPPORTED;
        }
        final World defaultWorld = Bukkit.getWorlds().get(0);

        if ((world.equals(defaultWorld)) || (DefaultWorldManager.PROTECTED_WORLD_KEYS.contains(world.getKey()))) {
            return WorldLifecycleResult.UNSUPPORTED;
        }
        final Optional<WorldContext> context = this.multiWorldApi.getWorldRegistry().find(key);

        if ((!ignoreBackupLock) && (context.isPresent()) && (this.multiWorldApi.getBackupRegistry().isLocked(context.get()))) {
            this.multiWorldApi.getLogger().warning(String.format("Can't unload World %s: a backup operation is running", world.getName()));
            return WorldLifecycleResult.FAILED;
        }
        final Location spawnLocation = defaultWorld.getSpawnLocation();

        for (final Player player : world.getPlayers()) {
            if (!player.teleport(spawnLocation, PlayerTeleportEvent.TeleportCause.PLUGIN)) {
                this.multiWorldApi.getLogger().warning(String.format("Can't unload World %s: %s could not be teleported", world.getName(), player.getName()));
                return WorldLifecycleResult.FAILED;
            }
        }

        if (!Bukkit.unloadWorld(world, save)) {
            this.multiWorldApi.getLogger().warning(String.format("Can't unload World %s", world.getName()));
            return WorldLifecycleResult.FAILED;
        }
        return WorldLifecycleResult.SUCCESS;
    }

    private void unloadWorld(@NotNull final Audience audience, @NotNull final NamespacedKey key, final boolean save, final boolean ignoreBackupLock,
                             @NotNull final Consumer<WorldLifecycleResult> callback) {
        final Consumer<WorldLifecycleResult> resultCallback = DefaultWorldManager.once(callback);

        this.runGlobal(key, resultCallback, () -> {
            if (!this.isCanvas()) {
                resultCallback.accept(this.unloadWorld(audience, key, save, ignoreBackupLock));
                return;
            }
            this.unloadOnCanvas(key, save, ignoreBackupLock, resultCallback);
        });
    }

    public void cleanup() {
        this.cleanup(() -> {});
    }

    void cleanup(@NotNull final Runnable completion) {
        BukkitUtil.checkPrimaryThread();

        final Path container = this.normalize(Bukkit.getWorldContainer());
        final Path level = (this.multiWorldApi.getWorldResolver() instanceof final DefaultWorldResolver resolver) ? resolver.getLevelDirectory() : null;
        final Set<Path> registeredDirectories = new HashSet<>();
        final Set<Path> busy = new HashSet<>();
        final Set<Path> directories = new HashSet<>();
        final List<WorldContext> locked = new ArrayList<>();
        final WorldBackupRegistry backupRegistry = this.multiWorldApi.getBackupRegistry();
        final long started = System.currentTimeMillis();
        directories.add(container);

        for (final World world : Bukkit.getWorlds()) {
            busy.add(this.normalize(world.getWorldFolder()));
        }

        try {
            for (final WorldContext context : this.multiWorldApi.getWorldRegistry().getWorlds()) {
                final Path worldDirectory = this.normalize(context.getDirectory());

                if (worldDirectory.getParent() != null) {
                    directories.add(worldDirectory.getParent());
                }

                final Path legacy = container.resolve(context.getDirectoryName()).normalize();

                if (!backupRegistry.lock(context)) {
                    busy.add(worldDirectory);
                    busy.add(legacy);
                    continue;
                }
                locked.add(context);

                if (Bukkit.getWorld(context.getKey()) == null) {
                    registeredDirectories.add(worldDirectory);
                    registeredDirectories.add(legacy);
                } else {
                    busy.add(worldDirectory);
                    busy.add(legacy);
                }
            }

            this.multiWorldApi.getScheduler().runTaskAsynchronously(() -> {
                try {
                    this.recoverDirectories(registeredDirectories, directories, busy, level, started);

                } catch (final RuntimeException exception) {
                    this.multiWorldApi.getLogger().log(Level.SEVERE, "Cannot recover interrupted World operations", exception);

                } finally {
                    try {
                        this.multiWorldApi.getScheduler().runTask(() -> {
                            locked.forEach(backupRegistry::unlock);
                            completion.run();
                        });

                    } catch (final RuntimeException exception) {
                        locked.forEach(backupRegistry::unlock);
                        this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot resume World loading", exception);
                    }
                }
            });

        } catch (final RuntimeException exception) {
            locked.forEach(backupRegistry::unlock);
            throw exception;
        }
    }

    private void recoverDirectories(@NotNull final Set<Path> registeredDirectories, @NotNull final Set<Path> directories,
                                    @NotNull final Set<Path> busy, @Nullable final Path level, final long started) {
        final Path dimensions = level == null ? null : level.toAbsolutePath().normalize().resolve(DefaultWorldManager.DIMENSIONS_DIRECTORY);

        if ((dimensions != null) && (Files.isDirectory(dimensions, LinkOption.NOFOLLOW_LINKS))) {
            final File[] namespaces = dimensions.toFile().listFiles(file -> Files.isDirectory(file.toPath(), LinkOption.NOFOLLOW_LINKS));

            if (namespaces != null) {
                Arrays.stream(namespaces).map(this::normalize).forEach(directories::add);
            }
        }
        final Set<Path> protectedDirectories = new HashSet<>();

        try {
            for (final Path path : registeredDirectories) {
                this.protectDirectory(path, protectedDirectories);
            }
            for (final Path path : busy) {
                this.protectDirectory(path, protectedDirectories);
            }
        } catch (final IOException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot verify registered World directories, skipping recovery", exception);
            return;
        }

        for (final Path directory : directories) {
            if (!this.isRecoveryDirectory(directory, dimensions)) {
                continue;
            }
            final File[] files = directory.toFile().listFiles(file -> Files.isDirectory(file.toPath(), LinkOption.NOFOLLOW_LINKS));

            if (files == null) {
                continue;
            }
            Arrays.sort(files, Comparator.comparing((final File file) -> file.getName().contains(".deleting-"))
                    .thenComparing(File::getName).reversed());

            for (final File file : files) {
                final Matcher matcher = DefaultWorldManager.LEFTOVER_PATTERN.matcher(file.getName());

                if ((!matcher.matches()) || (protectedDirectories.contains(file.toPath()))
                        || (Long.parseLong(matcher.group(3)) >= started)) {
                    continue;
                }
                try {
                    if (protectedDirectories.contains(file.toPath().toRealPath())) {
                        continue;
                    }
                } catch (final IOException exception) {
                    this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot verify World directory " + file, exception);
                    continue;
                }
                final File worldDirectory = directory.resolve(matcher.group(1)).toFile();

                if (busy.contains(this.normalize(worldDirectory))) {
                    continue;
                }

                if (matcher.group(2).equals("deleting")) {
                    if ((!registeredDirectories.contains(this.normalize(worldDirectory))) || (worldDirectory.exists())) {
                        this.multiWorldApi.getLogger().warning(String.format("Keeping unconfirmed World deletion directory %s", file));
                        continue;
                    }

                    try {
                        Files.move(file.toPath(), worldDirectory.toPath());
                        this.multiWorldApi.getLogger().warning(String.format("Recovered World %s after an interrupted deletion", worldDirectory));

                    } catch (final IOException exception) {
                        this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Cannot recover World directory %s from %s", worldDirectory, file), exception);
                    }
                    continue;
                }

                if ((matcher.group(2).equals(DefaultWorldManager.PREVIOUS_SUFFIX)) && (!worldDirectory.exists())) {
                    if (!registeredDirectories.contains(this.normalize(worldDirectory))) {
                        this.multiWorldApi.getLogger().warning(String.format("Found %s from an interrupted restore of an unknown World, leaving it untouched", file));
                        continue;
                    }

                    try {
                        Files.move(file.toPath(), worldDirectory.toPath());
                        this.multiWorldApi.getLogger().warning(String.format("Recovered World directory %s from an interrupted restore", worldDirectory));

                    } catch (final IOException exception) {
                        this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't recover World directory %s from %s", worldDirectory, file), exception);
                    }
                    continue;
                }
                this.multiWorldApi.getLogger().warning(String.format("Keeping unconfirmed World operation directory %s", file));
            }
        }
    }

    private void protectDirectory(@NotNull final Path directory, @NotNull final Set<Path> protectedDirectories) throws IOException {
        for (Path path = directory; path != null; path = path.getParent()) {
            protectedDirectories.add(path);

            if (!Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) {
                for (Path real = path.toRealPath(); real != null; real = real.getParent()) {
                    protectedDirectories.add(real);
                }
                break;
            }
        }
    }

    private boolean isRecoveryDirectory(@NotNull final Path directory, @Nullable final Path dimensions) {
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            return false;
        }
        if ((dimensions != null) && (directory.startsWith(dimensions))) {
            for (Path parent = directory.getParent(); (parent != null) && (parent.startsWith(dimensions)); parent = parent.getParent()) {
                if (Files.isSymbolicLink(parent)) {
                    return false;
                }
            }
        }
        return true;
    }

    private void unloadOnCanvas(@NotNull final NamespacedKey key, final boolean save, final boolean ignoreBackupLock, @NotNull final Consumer<WorldLifecycleResult> callback) {
        final World world = Bukkit.getWorld(key);

        if (world == null) {
            callback.accept(WorldLifecycleResult.NOT_LOADED);
            return;
        }
        final World defaultWorld = Bukkit.getWorlds().get(0);

        if ((world.equals(defaultWorld)) || (DefaultWorldManager.PROTECTED_WORLD_KEYS.contains(world.getKey()))) {
            callback.accept(WorldLifecycleResult.UNSUPPORTED);
            return;
        }
        final Optional<WorldContext> context = this.multiWorldApi.getWorldRegistry().find(key);
        final WorldBackupRegistry backupRegistry = this.multiWorldApi.getBackupRegistry();
        final boolean acquireLock = (!ignoreBackupLock) && context.isPresent();

        if (!this.unloadingWorlds.add(key)) {
            callback.accept(WorldLifecycleResult.FAILED);
            return;
        }

        if ((acquireLock) && (!backupRegistry.lock(context.get()))) {
            this.unloadingWorlds.remove(key);
            callback.accept(WorldLifecycleResult.FAILED);
            return;
        }
        final Consumer<WorldLifecycleResult> finishCallback = DefaultWorldManager.once(result -> {
            this.unloadingWorlds.remove(key);

            if (acquireLock) {
                backupRegistry.unlock(context.get());
            }
            callback.accept(result);
        });

        try {
            final Location spawnLocation = defaultWorld.getSpawnLocation();
            final List<CompletableFuture<Boolean>> teleports = world.getPlayers().stream()
                    .map(player -> this.evacuate(player, world, spawnLocation))
                    .toList();

            CompletableFuture.allOf(teleports.toArray(CompletableFuture[]::new)).whenComplete((ignored, throwable) ->
                    this.runGlobal(key, finishCallback, () -> this.completeUnloadOnCanvas(key, world, save, throwable, finishCallback)));

        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't unload World %s", world.getName()), exception);
            finishCallback.accept(WorldLifecycleResult.FAILED);
        }
    }

    @NotNull
    private CompletableFuture<Boolean> evacuate(@NotNull final Player player, @NotNull final World source, @NotNull final Location spawn) {
        final CompletableFuture<Boolean> result = new CompletableFuture<>();
        final Runnable retired = () -> result.complete(false);
        final String sourceName = source.getName();

        try {
            result.orTimeout(DefaultWorldManager.TELEPORT_TIMEOUT_SECONDS, TimeUnit.SECONDS).whenComplete((ignored, failure) -> {
                if (failure instanceof TimeoutException) {
                    this.multiWorldApi.getLogger().warning(String.format("Teleport from World %s timed out after %d seconds, unload aborted", sourceName, DefaultWorldManager.TELEPORT_TIMEOUT_SECONDS));
                }
            });

            if (player.getScheduler().run(this.multiWorldApi, task -> {
                if (result.isDone()) {
                    return;
                }

                try {
                    if ((player.getWorld() != source) || (result.isDone())) {
                        result.complete(false);
                        return;
                    }
                    player.teleportAsync(spawn.clone(), PlayerTeleportEvent.TeleportCause.PLUGIN).whenComplete((success, failure) -> {
                        if (failure != null) {
                            result.completeExceptionally(failure);
                        } else {
                            result.complete(success);
                        }
                    });

                } catch (final RuntimeException exception) {
                    result.completeExceptionally(exception);
                }
            }, retired) == null) {
                retired.run();
            }

        } catch (final RuntimeException exception) {
            result.completeExceptionally(exception);
        }
        return result;
    }

    private void completeUnloadOnCanvas(@NotNull final NamespacedKey key, @NotNull final World source, final boolean save,
                                        @Nullable final Throwable throwable,
                                        @NotNull final Consumer<WorldLifecycleResult> callback) {
        if (throwable != null) {
            this.multiWorldApi.getLogger().warning(String.format("Can't unload World %s: the players couldn't be teleported in time", key));
            callback.accept(WorldLifecycleResult.FAILED);
            return;
        }
        final World world = Bukkit.getWorld(key);

        if (world == null) {
            callback.accept(WorldLifecycleResult.NOT_LOADED);
            return;
        }

        if (world != source) {
            callback.accept(WorldLifecycleResult.FAILED);
            return;
        }

        if (!world.getPlayers().isEmpty()) {
            this.multiWorldApi.getLogger().warning(String.format("Can't unload World %s: players are still in the World", world.getName()));
            callback.accept(WorldLifecycleResult.FAILED);
            return;
        }
        CanvasWorldUnloader.unload(this.multiWorldApi.getLogger(), this.multiWorldApi.getScheduler(), world, save, result -> this.runGlobal(key, callback, () -> callback.accept(result)));
    }

    private void runGlobal(@NotNull final NamespacedKey key, @NotNull final Consumer<WorldLifecycleResult> callback, @NotNull final Runnable task) {
        try {
            this.multiWorldApi.getScheduler().runGlobal(() -> {
                try {
                    task.run();

                } catch (final RuntimeException exception) {
                    this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't finish the operation on World %s", key), exception);
                    callback.accept(WorldLifecycleResult.FAILED);
                }
            });

        } catch (final IllegalPluginAccessException exception) {
            this.multiWorldApi.getLogger().warning(String.format("Can't finish the operation on World %s: the plugin is disabled", key));
            callback.accept(WorldLifecycleResult.FAILED);
        }
    }

    @NotNull
    private static Consumer<WorldLifecycleResult> once(@NotNull final Consumer<WorldLifecycleResult> callback) {
        final AtomicBoolean completed = new AtomicBoolean(false);

        return result -> {
            if (completed.compareAndSet(false, true)) {
                callback.accept(result);
            }
        };
    }

    private boolean isCanvas() {
        return CanvasWorldUnloader.isCanvas(this.multiWorldApi.getScheduler());
    }

    private boolean isDimensionPackCreate(@NotNull final WorldCreator worldCreator) {
        if ((!this.multiWorldApi.getScheduler().isRegionized()) || (this.isCanvas()) || (!this.multiWorldApi.getWorldResolver().isDimensionLayout())) {
            return false;
        }
        return (worldCreator instanceof final WorldBuilder worldBuilder) && (!DefaultWorldManager.isKnownGenerator(worldBuilder.getGeneratorName()));
    }

    @Nullable
    private WorldContext createInDimensionPack(@NotNull final Audience audience, @NotNull final WorldContext context, @NotNull final File directory) {
        final String worldName = context.getName();
        boolean inserted = false;

        try {
            Files.createDirectories(directory.toPath());

            final List<World> worlds = Bukkit.getWorlds();

            if (!worlds.isEmpty()) {
                context.setSeed(worlds.get(0).getSeed());
            }
            context.setDirectory(new WorldDirectory(directory));
            this.multiWorldApi.getWorldRepository().insert(context);
            inserted = true;
            this.multiWorldApi.getWorldRegistry().register(context);

        } catch (final IOException | RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't register World %s", worldName), exception);
            this.sendMessage(audience, WorldLocalizationEntry.COMMAND_WORLD_CREATE_FAILED, worldName);

            try {
                this.multiWorldApi.getWorldRegistry().unregister(context);

                if (inserted) {
                    this.multiWorldApi.getWorldRepository().delete(context);
                }
                Files.deleteIfExists(directory.toPath());

            } catch (final IOException | RuntimeException rollbackException) {
                this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't remove the registration of World %s", worldName), rollbackException);
            }
            return null;
        }
        this.multiWorldApi.getScheduler().runTaskAsynchronously(() -> new DefaultWorldDimensionPack(this.multiWorldApi).synchronize());
        this.sendMessage(audience, WorldLocalizationEntry.MESSAGE_WORLD_RESTART_REQUIRED, worldName);
        return context;
    }

    private boolean isRuntimeUnsupported(@Nullable final World createdWorld, @NotNull final Throwable exception) {
        if ((createdWorld != null) || (!(exception instanceof UnsupportedOperationException)) || (!this.multiWorldApi.getScheduler().isRegionized())) {
            return false;
        }
        this.runtimeUnsupported = true;
        return true;
    }

    private void rollbackCreate(@NotNull final WorldContext context, @Nullable final World createdWorld, @NotNull final File directory) {
        try {
            this.multiWorldApi.getWorldRegistry().unregister(context);

            if (this.multiWorldApi.getWorldRepository().exists(context)) {
                this.multiWorldApi.getWorldRepository().delete(context);
            }

        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't remove the registration of World %s", context.getName()), exception);
        }
        final World world = (createdWorld != null) ? createdWorld : Bukkit.getWorld(context.getKey());
        final File worldDirectory = (world != null) ? world.getWorldFolder() : directory;

        if (this.isCanvas()) {
            final NamespacedKey key = context.getKey();

            if (!this.unloadingWorlds.add(key)) {
                return;
            }

            if (!this.multiWorldApi.getBackupRegistry().lock(context)) {
                this.unloadingWorlds.remove(key);
                return;
            }
            final Runnable release = () -> {
                this.multiWorldApi.getBackupRegistry().unlock(context);
                this.unloadingWorlds.remove(key);
            };
            final Consumer<WorldLifecycleResult> cleanup = result -> this.runGlobal(key, ignored -> release.run(), () -> {
                if ((result != WorldLifecycleResult.SUCCESS) || (Bukkit.getWorld(key) != null)
                        || (!(this.multiWorldApi.getWorldResolver() instanceof final DefaultWorldResolver resolver))) {
                    release.run();
                    this.multiWorldApi.getLogger().severe(String.format("Cannot remove the failed World %s, its directory is kept", context.getName()));
                    return;
                }
                final BooleanSupplier safe = resolver.prepareDeletion(worldDirectory);
                this.multiWorldApi.getScheduler().runTaskAsynchronously(() -> {
                    try {
                        if ((safe.getAsBoolean()) && (!Files.isSymbolicLink(worldDirectory.toPath()))) {
                            this.removeFailedDirectory(context, worldDirectory);
                        } else {
                            this.multiWorldApi.getLogger().warning(String.format("Keeping unsafe World directory %s", worldDirectory));
                        }
                    } finally {
                        release.run();
                    }
                });
            });

            if (world == null) {
                cleanup.accept(WorldLifecycleResult.SUCCESS);
            } else {
                CanvasWorldUnloader.unload(this.multiWorldApi.getLogger(), this.multiWorldApi.getScheduler(), world, false, cleanup);
            }
            return;
        }

        if ((world != null) && (!Bukkit.unloadWorld(world, false))) {
            this.multiWorldApi.getLogger().severe(String.format("Can't unload the failed World %s, its directory is kept", context.getName()));
            return;
        }
        if (this.multiWorldApi.getWorldResolver().isDeletable(worldDirectory)) {
            this.removeFailedDirectory(context, worldDirectory);
        }
    }

    private void removeFailedDirectory(@NotNull final WorldContext context, @NotNull final File worldDirectory) {
        if (!worldDirectory.exists()) {
            return;
        }
        final File trashDirectory = new File(worldDirectory.getAbsoluteFile().getParentFile(), String.format("%s.deleted-%d", worldDirectory.getName(), System.currentTimeMillis()));

        try {
            Files.move(worldDirectory.toPath(), trashDirectory.toPath());

        } catch (final IOException exception) {
            this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't remove the directory of the failed World %s", context.getName()), exception);
            return;
        }
        this.multiWorldApi.getScheduler().runTaskAsynchronously(() -> {
            try {
                FileUtils.deleteDirectory(trashDirectory);

            } catch (final IOException exception) {
                this.multiWorldApi.getLogger().log(Level.WARNING, String.format("Can't remove the directory of the failed World %s", context.getName()), exception);
            }
        });
    }

    private void sendMessage(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry, @NotNull final String worldName) {
        audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, entry)
                .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(worldName))
                .replaceText(builder -> builder.matchLiteral("%world_colored_display_name%").replacement(worldName)));
    }

    @NotNull
    private Path normalize(@NotNull final File file) {
        return file.toPath().toAbsolutePath().normalize();
    }

    private boolean applyGenerator(@NotNull final WorldContext context, @NotNull final WorldBuilder worldBuilder) {
        final String generatorName = context.getGeneratorName();

        if (!DefaultWorldManager.isKnownGenerator(generatorName)) {
            return true;
        }

        final Optional<WorldGeneratorKey> generatorKey = WorldGeneratorKey.tryCreate(generatorName);

        if (generatorKey.isPresent()) {
            this.multiWorldApi.getGeneratorResolver().resolve(generatorKey.get(), worldBuilder.name())
                    .ifPresent(generator -> worldBuilder.generator(generatorName, generator));
        } else {
            worldBuilder.generator(generatorName);
        }

        if (worldBuilder.generator() != null) {
            return true;
        }

        this.multiWorldApi.getLogger().warning(String.format("Cannot resolve generator %s for World %s", generatorName, context.getName()));
        return false;
    }

    static boolean isKnownGenerator(@Nullable final String generatorName) {
        return (generatorName != null) && (!generatorName.isBlank()) && (!generatorName.equals(DefaultWorldManager.UNKNOWN_GENERATOR));
    }

}
