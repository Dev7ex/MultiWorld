package com.dev7ex.multiworld.world;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.event.world.WorldDeleteEvent;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.world.*;
import com.dev7ex.multiworld.api.world.WorldType;
import com.dev7ex.multiworld.api.world.backup.WorldBackupRegistry;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.result.WorldDeletionResult;
import com.dev7ex.multiworld.api.world.result.WorldLifecycleResult;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.text.format.NamedTextColor;
import org.apache.commons.io.FileUtils;
import org.bukkit.*;
import org.bukkit.generator.ChunkGenerator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * @author Dev7ex
 * @since 16.10.2025
 */
public class DefaultWorldFactory implements WorldFactory {

    private final MultiWorldApi multiWorldApi;
    private final WorldRepository repository;

    public DefaultWorldFactory(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
        this.repository = multiWorldApi.getWorldRepository();
    }

    @Override
    public @Nullable WorldContext create(@NotNull final Audience audience, @NotNull final NamespacedKey worldKey) {
        return this.create(audience, new WorldBuilder(worldKey)
                .seed(ThreadLocalRandom.current().nextLong())
        );
    }

    @Override
    public @Nullable WorldContext create(@NotNull final Audience audience, @NotNull final String worldName) {
        final World world = Bukkit.getWorld(worldName);

        if (world != null) {
            return this.create(audience, world);
        }
        return this.create(audience, new WorldBuilder(this.createWorldKey(worldName))
                .seed(ThreadLocalRandom.current().nextLong())
        );
    }

    @Override
    public @Nullable WorldContext create(@NotNull final Audience audience, @NotNull final WorldContext context) {
        final WorldBuilder worldBuilder = new WorldBuilder(context.getKey())
                .environment(context.getEnvironment())
                .type(context.getType())
                .seed(context.getSeed());

        final String generatorName = context.getGeneratorName();

        if (DefaultWorldManager.isKnownGenerator(generatorName)) {
            final Optional<WorldGeneratorKey> generatorKey = WorldGeneratorKey.tryCreate(generatorName);

            if (generatorKey.isPresent()) {
                final Optional<ChunkGenerator> generator = this.multiWorldApi.getGeneratorResolver()
                        .resolve(generatorKey.get(), worldBuilder.name());

                if (generator.isPresent()) {
                    worldBuilder.generator(generatorName, generator.get());
                }
            } else {
                worldBuilder.generator(generatorName);
            }

            if (worldBuilder.generator() == null) {
                audience.sendMessage(this.multiWorldApi.getLocalizationManager()
                        .resolveComponent(audience, WorldLocalizationEntry.COMMAND_WORLD_CREATE_INVALID_GENERATOR)
                        .replaceText(builder -> builder.matchLiteral("%generator%").replacement(generatorName)));
                return null;
            }
        }
        return this.create(audience, worldBuilder);
    }

    @Override
    public @Nullable WorldContext create(@NotNull final Audience audience, @NotNull final WorldCreator worldCreator) {
        return this.multiWorldApi.getWorldManager().create(audience, worldCreator);
    }

    @Override
    public @NotNull WorldDeletionResult delete(@NotNull final Audience audience, @NotNull final WorldContext context) {
        final AtomicReference<WorldDeletionResult> deletionResult = new AtomicReference<>();

        this.delete(audience, context, deletionResult::set);
        final WorldDeletionResult result = deletionResult.get();
        return (result != null) ? result : WorldDeletionResult.PENDING;
    }

    @Override
    public void delete(@NotNull final Audience audience, @NotNull final WorldContext context, @NotNull final Consumer<WorldDeletionResult> callback) {
        if ((CanvasWorldUnloader.isCanvas(this.multiWorldApi.getScheduler())) && (!this.multiWorldApi.getScheduler().isGlobalThread())) {
            this.multiWorldApi.getScheduler().runTask(() -> this.delete(audience, context, callback));
            return;
        }
        audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.COMMAND_WORLD_DELETE_STARTING)
                .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(context.getName())));

        final WorldDeleteEvent event = new WorldDeleteEvent(context, audience);
        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            if (event.isNotifyOnCancel()) {
                audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.COMMAND_WORLD_DELETE_CANCELLED)
                        .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(context.getName())));
            }
            callback.accept(WorldDeletionResult.CANCELLED);
            return;
        }

        if (this.multiWorldApi.getBackupRegistry().isLocked(context)) {
            audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.MESSAGE_WORLD_BACKUP_IN_PROGRESS)
                    .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(context.getName())));
            callback.accept(WorldDeletionResult.CANCELLED);
            return;
        }

        final World world = Bukkit.getWorld(context.getKey());
        final boolean loaded = world != null;

        if (!CanvasWorldUnloader.isCanvas(this.multiWorldApi.getScheduler())) {
            if ((loaded) && (this.multiWorldApi.getWorldManager().unload(audience, context.getKey(), true) != WorldLifecycleResult.SUCCESS)) {
                this.sendDeleteFailed(audience, context);
                callback.accept(WorldDeletionResult.UNLOAD_FAILED);
                return;
            }
            callback.accept(this.deleteUnloaded(audience, context, loaded));
            return;
        }

        if (!(this.multiWorldApi.getWorldRepository() instanceof final DefaultWorldRepository repository)) {
            this.multiWorldApi.getLogger().warning("Cannot delete a World on Canvas: the custom World repository cannot confirm a durable deletion");
            this.sendDeleteFailed(audience, context);
            callback.accept(WorldDeletionResult.DELETE_FAILED);
            return;
        }

        final WorldBackupRegistry backups = this.multiWorldApi.getBackupRegistry();

        if (!(this.multiWorldApi.getWorldManager() instanceof final DefaultWorldManager manager)
                || !(this.multiWorldApi.getWorldResolver() instanceof final DefaultWorldResolver resolver)
                || !(this.multiWorldApi.getWorldRegistry() instanceof final DefaultWorldRegistry registry)
                || (registry.find(context.getKey()).orElse(null) != context)
                || (!backups.lock(context))) {
            this.sendDeleteFailed(audience, context);
            callback.accept(WorldDeletionResult.CANCELLED);
            return;
        }
        if (!registry.reserve(context)) {
            backups.unlock(context);
            this.sendDeleteFailed(audience, context);
            callback.accept(WorldDeletionResult.CANCELLED);
            return;
        }
        final BiConsumer<WorldDeletionResult, Boolean> finish = (result, recoverable) -> {
            registry.release(context);
            backups.unlock(context);

            if ((!this.multiWorldApi.isEnabled()) || (this.multiWorldApi.getBackupRegistry() != backups)) {
                return;
            }

            if (result != WorldDeletionResult.SUCCESS) {
                this.sendDeleteFailed(audience, context);

                if ((loaded) && (recoverable) && (result == WorldDeletionResult.DELETE_FAILED)) {
                    this.reloadAfterFailedDelete(audience, context);
                }
            }
            callback.accept(result);
        };
        final File directory = loaded ? world.getWorldFolder() : context.getDirectory();

        if (!loaded) {
            this.moveOnCanvas(audience, context, resolver, repository, directory, finish, backups, registry);
            return;
        }
        manager.unloadDuringBackup(audience, context.getKey(), true, result -> {
            if (!this.isCurrent(repository, registry, context)) {
                finish.accept(WorldDeletionResult.DELETE_FAILED, false);
                return;
            }

            if (result != WorldLifecycleResult.SUCCESS) {
                finish.accept(WorldDeletionResult.UNLOAD_FAILED, false);
                return;
            }
            this.moveOnCanvas(audience, context, resolver, repository, directory, finish, backups, registry);
        });
    }

    private void moveOnCanvas(@NotNull final Audience audience, @NotNull final WorldContext context, @NotNull final DefaultWorldResolver resolver,
                              @NotNull final DefaultWorldRepository repository, @NotNull final File directory,
                              @NotNull final BiConsumer<WorldDeletionResult, Boolean> finish, @NotNull final WorldBackupRegistry backups,
                              @NotNull final DefaultWorldRegistry registry) {
        try {
            if (Bukkit.getWorld(context.getKey()) != null) {
                finish.accept(WorldDeletionResult.DELETE_FAILED, true);
                return;
            }
            final NamespacedKey worldKey = context.getKey();
            repository.delete(worldKey, directory, resolver.prepareDeletion(directory), (success, recoverable) -> {
                final Runnable completion = () -> {
                    if (!this.isCurrent(repository, registry, context)) {
                        finish.accept(WorldDeletionResult.DELETE_FAILED, false);
                        return;
                    }

                    try {
                        if (success) {
                            registry.unregisterReserved(context);
                            this.finishDelete(audience, context);
                        }
                    } finally {
                        finish.accept(success ? WorldDeletionResult.SUCCESS : WorldDeletionResult.DELETE_FAILED, recoverable);
                    }
                };

                if (!this.multiWorldApi.isEnabled()) {
                    registry.release(context);
                    backups.unlock(context);
                    return;
                }

                try {
                    this.multiWorldApi.getScheduler().runTask(completion);

                } catch (final RuntimeException exception) {
                    try {
                        this.multiWorldApi.getScheduler().runGlobalLater(1L, completion);

                    } catch (final RuntimeException retryException) {
                        registry.release(context);
                        backups.unlock(context);
                        exception.addSuppressed(retryException);
                        this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Cannot complete deletion of World %s", context.getName()), exception);
                    }
                }
            });

        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Cannot start deletion of World %s", context.getName()), exception);
            finish.accept(WorldDeletionResult.DELETE_FAILED, true);
        }
    }

    private boolean isCurrent(@NotNull final DefaultWorldRepository repository, @NotNull final DefaultWorldRegistry registry, @NotNull final WorldContext context) {
        return (this.multiWorldApi.isEnabled()) && (this.multiWorldApi.getWorldRepository() == repository)
                && (this.multiWorldApi.getWorldRegistry() == registry) && (registry.find(context.getKey()).orElse(null) == context);
    }

    @NotNull
    private WorldDeletionResult deleteUnloaded(@NotNull final Audience audience, @NotNull final WorldContext context, final boolean loaded) {
        final WorldResolver resolver = this.multiWorldApi.getWorldResolver();
        final File directory = resolver.resolveDirectory(context);

        if ((loaded) && (Bukkit.getWorld(context.getKey()) != null)) {
            this.multiWorldApi.getLogger().warning(String.format("Can't delete World %s: the World was loaded again", context.getName()));
            this.sendDeleteFailed(audience, context);
            return WorldDeletionResult.DELETE_FAILED;
        }

        if ((loaded) && (this.multiWorldApi.getBackupRegistry().isLocked(context))) {
            audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.MESSAGE_WORLD_BACKUP_IN_PROGRESS)
                    .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(context.getName())));
            this.reloadAfterFailedDelete(audience, context);
            return WorldDeletionResult.CANCELLED;
        }

        if (!resolver.isDeletable(directory)) {
            this.multiWorldApi.getLogger().severe(String.format("Refusing to delete World %s: unsafe directory %s", context.getName(), directory));
            this.restoreAfterFailedDelete(audience, context, loaded);
            return WorldDeletionResult.DELETE_FAILED;
        }
        final File trashDirectory = new File(directory.getAbsoluteFile().getParentFile(), String.format("%s.deleted-%d", directory.getName(), System.currentTimeMillis()));

        if (directory.exists()) {
            try {
                Files.move(directory.toPath(), trashDirectory.toPath());

            } catch (final IOException exception) {
                this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't delete World %s", context.getName()), exception);
                this.restoreAfterFailedDelete(audience, context, loaded);
                return WorldDeletionResult.DELETE_FAILED;
            }
        }
        this.repository.delete(context);
        this.multiWorldApi.getWorldRegistry().unregister(context);
        this.finishDelete(audience, context);
        this.multiWorldApi.getScheduler().runTaskAsynchronously(() -> {
            try {
                FileUtils.deleteDirectory(trashDirectory);

            } catch (final IOException exception) {
                this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Cannot remove deleted World directory %s", trashDirectory), exception);
            }
        });
        return WorldDeletionResult.SUCCESS;
    }

    private void finishDelete(@NotNull final Audience audience, @NotNull final WorldContext context) {
        this.multiWorldApi.getScheduler().runTaskAsynchronously(() -> new DefaultWorldDimensionPack(this.multiWorldApi).synchronize());

        audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.COMMAND_WORLD_DELETE_FINISHING)
                .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(context.getName())));
    }

    @NotNull
    private NamespacedKey createWorldKey(@NotNull final String worldName) {
        return new NamespacedKey(this.multiWorldApi, worldName.toLowerCase(Locale.ROOT)
                .replace(' ', '_'));
    }

    @NotNull
    private WorldContext create(@NotNull final Audience audience, @NotNull final World world) {
        final WorldContext worldContext = DefaultWorldContext.builder()
                .setKey(world.getKey())
                .setName(world.getName())
                .setDisplayName(world.getName())
                .setColor(NamedTextColor.GRAY)
                .setIcon(Material.GRASS_BLOCK)
                .setCreatorName(audience.get(Identity.NAME).orElse("Unknown"))
                .setRegistrationTimestamp(System.currentTimeMillis())
                .setGroupId(this.multiWorldApi.getGroupRegistry().getDefaultGroup().getId())
                .setGroup(this.multiWorldApi.getGroupRegistry().getDefaultGroup())
                .setEnvironment(WorldEnvironment.ofBukkit(world.getEnvironment()))
                .setType(WorldType.ofBukkit(world.getWorldType()))
                .setSeed(world.getSeed())
                .setDirectory(new WorldDirectory(world.getWorldFolder()))
                .build();

        return this.register(worldContext);
    }

    @NotNull
    private WorldContext register(@NotNull final WorldContext context) {
        final Optional<WorldContext> registeredContext = this.multiWorldApi.getWorldRegistry().find(context.getKey());

        if (registeredContext.isPresent()) {
            return registeredContext.get();
        }

        if (this.repository.exists(context)) {
            this.repository.delete(context);
        }
        this.repository.insert(context);
        this.multiWorldApi.getWorldRegistry().register(context);
        return context;
    }

    private void restoreAfterFailedDelete(@NotNull final Audience audience, @NotNull final WorldContext context, final boolean loaded) {
        if (loaded) {
            this.reloadAfterFailedDelete(audience, context);
        }
        this.sendDeleteFailed(audience, context);
    }

    private void reloadAfterFailedDelete(@NotNull final Audience audience, @NotNull final WorldContext context) {
        this.multiWorldApi.getWorldManager().load(audience, context.getKey(), result -> {
            if ((result == WorldLifecycleResult.SUCCESS) || (result == WorldLifecycleResult.ALREADY_LOADED)) {
                return;
            }

            if (this.multiWorldApi.getBackupRegistry().isLocked(context)) {
                this.multiWorldApi.getLogger().warning(String.format("World %s stays unloaded after the failed delete: a backup operation is running", context.getName()));
                return;
            }
            this.multiWorldApi.getLogger().warning(String.format("Can't load World %s again after the failed delete: %s", context.getName(), result));
        });
    }

    private void sendDeleteFailed(@NotNull final Audience audience, @NotNull final WorldContext context) {
        audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.COMMAND_WORLD_DELETE_FAILED)
                .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(context.getName())));
    }

}
