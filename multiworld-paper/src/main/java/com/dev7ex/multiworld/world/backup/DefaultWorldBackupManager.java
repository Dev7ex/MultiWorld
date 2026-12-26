package com.dev7ex.multiworld.world.backup;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.event.world.backup.WorldBackupRestoreEvent;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.util.ZipUtil;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldDirectory;
import com.dev7ex.multiworld.api.world.WorldManager;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.api.world.WorldResolver;
import com.dev7ex.multiworld.api.world.backup.WorldBackup;
import com.dev7ex.multiworld.api.world.backup.WorldBackupManager;
import com.dev7ex.multiworld.api.world.backup.WorldBackupRegistry;
import com.dev7ex.multiworld.api.world.result.WorldLifecycleResult;
import com.dev7ex.multiworld.world.CanvasWorldUnloader;
import com.dev7ex.multiworld.world.DefaultWorldManager;
import com.dev7ex.multiworld.world.DefaultWorldRegistry;
import com.dev7ex.multiworld.world.DefaultWorldResolver;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.apache.commons.io.FileUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * @author Dev7ex
 * @since 19.06.2025
 */
public class DefaultWorldBackupManager implements WorldBackupManager {

    private static final String LEVEL_FILE = "level.dat";

    private final MultiWorldApi multiWorldApi;
    private final Set<NamespacedKey> activeRestores = ConcurrentHashMap.newKeySet();

    public DefaultWorldBackupManager(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
    }

    @Override
    public @NotNull CompletableFuture<Void> restore(@NotNull final Audience audience, @NotNull final WorldContext worldContext, @NotNull final WorldBackup backup) {
        final CompletableFuture<Void> future = new CompletableFuture<>();

        this.multiWorldApi.getScheduler().runTask(() -> {
            try {
                final NamespacedKey key = worldContext.getKey();

                if (!this.activeRestores.add(key)) {
                    audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.MESSAGE_WORLD_BACKUP_IN_PROGRESS)
                            .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(worldContext.getName())));
                    future.completeExceptionally(new IllegalStateException("Restore already in progress for World " + key));
                    return;
                }
                future.whenComplete((ignored, failure) -> this.activeRestores.remove(key));
                this.startRestore(audience, worldContext, backup, new RestoreSession(worldContext, future));

            } catch (final RuntimeException exception) {
                this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't restore Backup %s for World %s", backup.getName(), worldContext.getName()), exception);
                future.completeExceptionally(exception);
            }
        });
        return future.copy();
    }

    private void startRestore(@NotNull final Audience audience, @NotNull final WorldContext worldContext, @NotNull final WorldBackup backup,
                              @NotNull final RestoreSession session) {
        final WorldBackupRegistry backupRegistry = session.backups;

        if (backupRegistry.isLocked(worldContext)) {
            audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.MESSAGE_WORLD_BACKUP_IN_PROGRESS)
                    .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(worldContext.getName())));
            session.future.complete(null);
            return;
        }

        if ((this.multiWorldApi.getScheduler().isRegionized()) && (!CanvasWorldUnloader.isCanvas(this.multiWorldApi.getScheduler()))
                && (Bukkit.getWorld(worldContext.getKey()) != null)) {
            audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.MESSAGE_WORLD_RUNTIME_UNSUPPORTED)
                    .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(worldContext.getName())));
            session.future.complete(null);
            return;
        }
        audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.COMMAND_WORLD_BACKUP_RESTORE_STARTING)
                .replaceText(builder -> builder.match("%world_backup_name%").replacement(backup.getFormattedName(this.multiWorldApi.getLocalizationManager().resolveDateTimeFormatter(audience))))
                .replaceText(builder -> builder.match("%world_name%").replacement(worldContext.getDisplayName())));

        final WorldBackupRestoreEvent event = new WorldBackupRestoreEvent(worldContext, audience, backup);
        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            if (event.isNotifyOnCancel()) {
                audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.COMMAND_WORLD_BACKUP_RESTORE_CANCELLED)
                        .replaceText(builder -> builder.match("%world_name%").replacement(worldContext.getName())));
            }
            session.future.complete(null);
            return;
        }
        if (!session.isCurrent()) {
            this.finishRestore(audience, worldContext, backup, session.changed(), false, session);
            return;
        }
        final File backupFile = backup.getPath().toFile();

        if (!backupFile.isFile()) {
            this.completeRestore(audience, worldContext, backup, false, new IllegalStateException(String.format("Backup file not found: %s", backupFile)), false, session);
            return;
        }
        final WorldResolver resolver = this.multiWorldApi.getWorldResolver();
        final File worldDirectory = resolver.resolveDirectory(worldContext);

        if (resolver.isLevelDirectory(worldDirectory)) {
            audience.sendMessage(Component.text("The main world contains all dimensions on this server version and can't be restored", NamedTextColor.RED));
            session.future.complete(null);
            return;
        }
        worldContext.setDirectory(new WorldDirectory(worldDirectory));

        final boolean loaded = Bukkit.getWorld(worldContext.getKey()) != null;
        final WorldManager manager = this.multiWorldApi.getWorldManager();

        if ((loaded) && (!(manager instanceof DefaultWorldManager))) {
            this.runCustomOperation(manager, audience, worldContext, backup, false, session, result -> {
                if (result != WorldLifecycleResult.SUCCESS) {
                    this.finishRestore(audience, worldContext, backup, new IllegalStateException("Cannot unload World " + worldContext.getName()), true, session);
                    return;
                }
                this.replaceWorld(audience, worldContext, backup, backupFile, worldDirectory, true, session);
            });
            return;
        }

        if (!session.acquire()) {
            this.completeRestore(audience, worldContext, backup, false, new IllegalStateException(String.format("World %s is locked by another backup operation", worldContext.getName())), false, session);
            return;
        }
        try {
            if (!loaded) {
                this.replaceWorld(audience, worldContext, backup, backupFile, worldDirectory, false, session);
                return;
            }
            final Consumer<WorldLifecycleResult> unloaded = result -> {
                if (result != WorldLifecycleResult.SUCCESS) {
                    this.completeRestore(audience, worldContext, backup, false, new IllegalStateException(String.format("World %s could not be unloaded", worldContext.getName())), true, session);
                    return;
                }
                this.replaceWorld(audience, worldContext, backup, backupFile, worldDirectory, true, session);
            };
            ((DefaultWorldManager) manager).unloadDuringBackup(audience, worldContext.getKey(), true, unloaded);

        } catch (final RuntimeException exception) {
            this.completeRestore(audience, worldContext, backup, false, exception, true, session);
        }
    }

    @NotNull
    private BooleanSupplier prepareDeletion(@NotNull final File directory) {
        final WorldResolver resolver = this.multiWorldApi.getWorldResolver();

        if (resolver.getClass() == DefaultWorldResolver.class) {
            return ((DefaultWorldResolver) resolver).prepareDeletion(directory);
        }
        final boolean deletable = resolver.isDeletable(directory);
        return () -> deletable;
    }

    private void replaceWorld(@NotNull final Audience audience, @NotNull final WorldContext worldContext, @NotNull final WorldBackup backup,
                              @NotNull final File backupFile, @NotNull final File worldDirectory, final boolean loaded, @NotNull final RestoreSession session) {
        try {
            if (!session.isCurrent()) {
                this.finishRestore(audience, worldContext, backup, session.changed(), true, session);
                return;
            }
            if (Bukkit.getWorld(worldContext.getKey()) != null) {
                this.completeRestore(audience, worldContext, backup, false, new IllegalStateException(String.format("World %s was loaded during the restore", worldContext.getName())), true, session);
                return;
            }

            final BooleanSupplier safe = this.prepareDeletion(worldDirectory);
            this.multiWorldApi.getScheduler().runTaskAsynchronously(() -> {
                try {
                    if ((!safe.getAsBoolean()) || (Files.isSymbolicLink(worldDirectory.toPath()))) {
                        throw new IOException("Unsafe World directory " + worldDirectory);
                    }
                    final File previous = this.replaceDirectory(backupFile, worldDirectory, session);
                    this.multiWorldApi.getScheduler().runTask(() -> {
                        if (!session.isCurrent()) {
                            this.finishRestore(audience, worldContext, backup, session.changed(), true, session);
                            return;
                        }
                        if ((!loaded) || (previous == null)) {
                            this.discardPrevious(previous, session);
                            this.completeRestore(audience, worldContext, backup, loaded, null, true, session);
                            return;
                        }
                        this.verifyRestore(audience, worldContext, backup, worldDirectory, previous, session);
                    });

                } catch (final IOException | RuntimeException exception) {
                    try {
                        this.multiWorldApi.getScheduler().runTask(() -> this.completeRestore(audience, worldContext, backup, loaded, exception, true, session));
                    } catch (final IllegalPluginAccessException disabled) {
                        session.release();
                        session.future.completeExceptionally(disabled);
                    }
                }
            });

        } catch (final RuntimeException exception) {
            this.completeRestore(audience, worldContext, backup, loaded, exception, true, session);
        }
    }

    private void runCustomOperation(@NotNull final WorldManager manager, @NotNull final Audience audience, @NotNull final WorldContext context,
                                    @NotNull final WorldBackup backup, final boolean load, @NotNull final RestoreSession session,
                                    @NotNull final Consumer<WorldLifecycleResult> callback) {
        final CompletableFuture<WorldLifecycleResult> operation = new CompletableFuture<>();

        operation.whenComplete((result, failure) -> {
            try {
                this.multiWorldApi.getScheduler().runGlobal(() -> {
                    if (!session.acquire()) {
                        this.finishRestore(audience, context, backup, new IllegalStateException("World changed or locked during restore: " + context.getName()), false, session);
                        return;
                    }

                    if (failure != null) {
                        this.multiWorldApi.getLogger().log(Level.WARNING, "World operation failed during restore of " + context.getName(), failure);
                    }
                    callback.accept((result != null) ? result : WorldLifecycleResult.FAILED);
                });

            } catch (final RuntimeException exception) {
                session.future.completeExceptionally(exception);
            }
        });

        try {
            if (load) {
                session.release();
                manager.load(audience, context.getKey(), operation::complete);
            } else {
                manager.unload(audience, context.getKey(), true, operation::complete);
            }
        } catch (final RuntimeException exception) {
            operation.completeExceptionally(exception);
        }
    }

    private void loadDuringBackup(@NotNull final WorldManager manager, @NotNull final Audience audience, @NotNull final WorldContext context,
                                  @NotNull final WorldBackup backup, @NotNull final RestoreSession session,
                                  @NotNull final Consumer<WorldLifecycleResult> callback) {
        if (manager instanceof final DefaultWorldManager defaultManager) {
            defaultManager.loadDuringBackup(audience, context.getKey(), callback);
        } else {
            this.runCustomOperation(manager, audience, context, backup, true, session, callback);
        }
    }

    private void verifyRestore(@NotNull final Audience audience, @NotNull final WorldContext context, @NotNull final WorldBackup backup,
                               @NotNull final File directory, @NotNull final File previous, @NotNull final RestoreSession session) {
        final WorldManager manager = this.multiWorldApi.getWorldManager();
        this.loadDuringBackup(manager, audience, context, backup, session, result -> {
            if (!session.isCurrent()) {
                this.finishRestore(audience, context, backup, session.changed(), true, session);
                return;
            }
            if (result == WorldLifecycleResult.SUCCESS) {
                this.discardPrevious(previous, session);
                this.finishRestore(audience, context, backup, null, true, session);
                return;
            }
            final IllegalStateException failure = new IllegalStateException(String.format("Cannot load restored World %s: %s", context.getName(), result));

            if (!(manager instanceof DefaultWorldManager)) {
                this.multiWorldApi.getLogger().warning(String.format("Keeping previous World directory %s after the custom World manager released the restore lock", previous));
                this.finishRestore(audience, context, backup, failure, true, session);
                return;
            }

            if (Bukkit.getWorld(context.getKey()) != null) {
                this.finishRestore(audience, context, backup, failure, true, session);
                return;
            }

            try {
                final BooleanSupplier safe = this.prepareDeletion(directory);
                this.multiWorldApi.getScheduler().runTaskAsynchronously(() -> {
                    final File failed = new File(directory.getParentFile(), directory.getName() + ".restoring-" + System.currentTimeMillis());
                    boolean reverted = false;

                    try {
                        if ((!safe.getAsBoolean()) || (Files.isSymbolicLink(directory.toPath())) || (Files.isSymbolicLink(previous.toPath()))) {
                            throw new IOException("Unsafe World directory " + directory);
                        }
                        if (!session.isCurrent()) {
                            throw session.changed();
                        }
                        Files.move(directory.toPath(), failed.toPath());
                        Files.move(previous.toPath(), directory.toPath());
                        reverted = true;
                        FileUtils.deleteQuietly(failed);

                    } catch (final IOException | RuntimeException exception) {
                        failure.addSuppressed(exception);
                    }
                    final boolean reload = reverted;

                    try {
                        this.multiWorldApi.getScheduler().runTask(() -> this.completeRestore(audience, context, backup, reload, failure, true, session));

                    } catch (final IllegalPluginAccessException exception) {
                        session.release();
                        session.future.completeExceptionally(failure);
                    }
                });

            } catch (final RuntimeException exception) {
                failure.addSuppressed(exception);
                this.finishRestore(audience, context, backup, failure, true, session);
            }
        });
    }

    private void discardPrevious(@Nullable final File previous, @NotNull final RestoreSession session) {
        if (previous == null) {
            return;
        }

        try {
            this.multiWorldApi.getScheduler().runTaskAsynchronously(() -> {
                if ((!session.isCurrent()) || (!FileUtils.deleteQuietly(previous))) {
                    this.multiWorldApi.getLogger().warning(String.format("Cannot remove previous World directory %s", previous));
                }
            });
        } catch (final IllegalPluginAccessException exception) {
            this.multiWorldApi.getLogger().warning(String.format("Keeping previous World directory %s", previous));
        }
    }

    private void completeRestore(@NotNull final Audience audience, @NotNull final WorldContext worldContext, @NotNull final WorldBackup backup,
                                 final boolean reload, @Nullable final Throwable restoreFailure, final boolean locked, @NotNull final RestoreSession session) {
        if (!session.isCurrent()) {
            this.finishRestore(audience, worldContext, backup, session.changed(), locked, session);
            return;
        }
        if (!reload) {
            this.finishRestore(audience, worldContext, backup, restoreFailure, locked, session);
            return;
        }

        try {
            final Consumer<WorldLifecycleResult> callback = result -> {
                if (!session.isCurrent()) {
                    this.finishRestore(audience, worldContext, backup, session.changed(), locked, session);
                    return;
                }
                final boolean loaded = (result == WorldLifecycleResult.SUCCESS) || (result == WorldLifecycleResult.ALREADY_LOADED);
                final Throwable failure = ((loaded) || (restoreFailure != null)) ? restoreFailure
                        : new IllegalStateException(String.format("World %s could not be loaded after the restore: %s", worldContext.getName(), result));
                this.finishRestore(audience, worldContext, backup, failure, locked, session);
            };
            this.loadDuringBackup(this.multiWorldApi.getWorldManager(), audience, worldContext, backup, session, callback);

        } catch (final RuntimeException exception) {
            this.finishRestore(audience, worldContext, backup, (restoreFailure != null) ? restoreFailure : exception, locked, session);
        }
    }

    private void finishRestore(@NotNull final Audience audience, @NotNull final WorldContext worldContext, @NotNull final WorldBackup backup,
                               @Nullable final Throwable failure, final boolean locked, @NotNull final RestoreSession session) {
        if (locked) {
            session.release();
        }

        try {
            if (failure != null) {
                this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't restore Backup %s for World %s", backup.getName(), worldContext.getName()), failure);
                audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.COMMAND_WORLD_BACKUP_RESTORE_FAILED)
                        .replaceText(builder -> builder.match("%world_backup_name%").replacement(backup.getFormattedName(this.multiWorldApi.getLocalizationManager().resolveDateTimeFormatter(audience))))
                        .replaceText(builder -> builder.match("%world_name%").replacement(worldContext.getDisplayName())));
                session.future.completeExceptionally(failure);
                return;
            }
            final World world = Bukkit.getWorld(worldContext.getKey());

            if ((world != null) && (audience instanceof final Player player)) {
                final Location spawn = world.getSpawnLocation();
                this.multiWorldApi.getScheduler().runOnEntity(player, () -> {
                    if (Bukkit.getWorld(worldContext.getKey()) == world) {
                        player.teleportAsync(spawn, PlayerTeleportEvent.TeleportCause.PLUGIN);
                    }
                });
            }

            audience.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(audience, WorldLocalizationEntry.COMMAND_WORLD_BACKUP_RESTORE_FINISHING)
                    .replaceText(builder -> builder.match("%world_backup_name%").replacement(backup.getFormattedName(this.multiWorldApi.getLocalizationManager().resolveDateTimeFormatter(audience))))
                    .replaceText(builder -> builder.match("%world_name%").replacement(worldContext.getDisplayName())));
            session.future.complete(null);

        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Can't restore Backup %s for World %s", backup.getName(), worldContext.getName()), exception);
            session.future.completeExceptionally(exception);
        }
    }

    @Nullable
    private File replaceDirectory(@NotNull final File backupFile, @NotNull final File worldDirectory, @NotNull final RestoreSession session) throws IOException {
        final long timestamp = System.currentTimeMillis();
        final File parentDirectory = worldDirectory.getAbsoluteFile().getParentFile();
        final File stagingDirectory = new File(parentDirectory, String.format("%s.restoring-%d", worldDirectory.getName(), timestamp));
        final File previousDirectory = new File(parentDirectory, String.format("%s.previous-%d", worldDirectory.getName(), timestamp));

        try {
            ZipUtil.unzipWorld(backupFile, stagingDirectory);

            if ((!this.multiWorldApi.getWorldResolver().isDimensionLayout()) && (!new File(stagingDirectory, DefaultWorldBackupManager.LEVEL_FILE).isFile())) {
                throw new IOException(String.format("Backup %s does not contain %s", backupFile, DefaultWorldBackupManager.LEVEL_FILE));
            }

            if (!session.isCurrent()) {
                throw session.changed();
            }
            if (Files.isSymbolicLink(worldDirectory.toPath())) {
                throw new IOException("Unsafe World directory " + worldDirectory);
            }
            final boolean existing = worldDirectory.exists();

            if (existing) {
                Files.move(worldDirectory.toPath(), previousDirectory.toPath());
            }

            try {
                Files.move(stagingDirectory.toPath(), worldDirectory.toPath());

            } catch (final IOException exception) {
                if (existing) {
                    Files.move(previousDirectory.toPath(), worldDirectory.toPath());
                }
                throw exception;
            }
            return existing ? previousDirectory : null;

        } finally {
            if (stagingDirectory.exists()) {
                FileUtils.deleteQuietly(stagingDirectory);
            }
        }
    }

    private class RestoreSession {

        private final WorldContext context;
        private final CompletableFuture<Void> future;
        private final WorldRegistry worlds = DefaultWorldBackupManager.this.multiWorldApi.getWorldRegistry();
        private final WorldBackupRegistry backups = DefaultWorldBackupManager.this.multiWorldApi.getBackupRegistry();

        private RestoreSession(@NotNull final WorldContext context, @NotNull final CompletableFuture<Void> future) {
            this.context = context;
            this.future = future;
        }

        private boolean isCurrent() {
            return (this.worlds == DefaultWorldBackupManager.this.multiWorldApi.getWorldRegistry())
                    && (this.backups == DefaultWorldBackupManager.this.multiWorldApi.getBackupRegistry())
                    && (this.worlds.find(this.context.getKey()).orElse(null) == this.context);
        }

        private boolean acquire() {
            if ((!this.isCurrent()) || (!this.backups.lock(this.context))) {
                return false;
            }
            if ((this.worlds instanceof final DefaultWorldRegistry registry) && (!registry.reserve(this.context))) {
                this.backups.unlock(this.context);
                return false;
            }
            return true;
        }

        private void release() {
            if (this.worlds instanceof final DefaultWorldRegistry registry) {
                registry.release(this.context);
            }
            this.backups.unlock(this.context);
        }

        @NotNull
        private IllegalStateException changed() {
            return new IllegalStateException("World changed during restore: " + this.context.getName());
        }

    }

}
