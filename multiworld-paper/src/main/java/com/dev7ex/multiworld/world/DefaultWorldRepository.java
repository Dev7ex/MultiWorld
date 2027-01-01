
package com.dev7ex.multiworld.world;

import com.dev7ex.multicommon.api.configuration.*;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.util.FileUtil;
import com.dev7ex.multiworld.api.util.ParserUtil;
import com.dev7ex.multiworld.api.world.*;
import org.apache.commons.io.FileUtils;
import org.bukkit.NamespacedKey;
import org.bukkit.Material;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * @author Dev7ex
 * @since 13.04.2025
 */
@ConfigurationProperties(fileName = "world.json", provider = JsonConfiguration.class)
public final class DefaultWorldRepository extends Configuration implements WorldRepository {

    private static final String THREAD_NAME = "MultiWorld-WorldStorage";
    private static final long SHUTDOWN_TIMEOUT_SECONDS = 10;

    private final MultiWorldApi multiWorldApi;
    private final ExecutorService executor;
    private final AtomicReference<FileConfiguration> pendingSnapshot = new AtomicReference<>();
    private boolean backupPending;

    public DefaultWorldRepository(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
        this.multiWorldApi = multiWorldApi;
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            final Thread thread = new Thread(runnable, DefaultWorldRepository.THREAD_NAME);
            thread.setDaemon(true);
            return thread;
        });
    }


    @Override
    public synchronized void saveFile() {
        this.ensureOpen();
        this.pendingSnapshot.set(this.snapshot(super.getFileConfiguration()));
        this.executor.execute(this::flush);
    }

    private void ensureAvailable(@NotNull final NamespacedKey key) {
        this.ensureOpen();

        if (this.multiWorldApi.getWorldRegistry() instanceof final DefaultWorldRegistry registry) {
            registry.ensureAvailable(key);
        }
    }

    private void ensureOpen() {
        if (this.executor.isShutdown()) {
            throw new IllegalStateException("World storage is shutting down");
        }
    }

    @NotNull
    private FileConfiguration snapshot(@NotNull final FileConfiguration configuration) {
        final FileConfiguration copy = new FileConfiguration();
        configuration.self.forEach((key, value) -> copy.self.put(key, (value instanceof final FileConfiguration nested) ? this.snapshot(nested) : value));
        return copy;
    }

    public boolean isTerminated() {
        return this.executor.isTerminated();
    }

    public void shutdown() {
        synchronized (this) {
            if (this.executor.isShutdown()) {
                return;
            }
            this.executor.execute(this::flush);
            this.executor.shutdown();
        }

        try {
            if (!this.executor.awaitTermination(DefaultWorldRepository.SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                this.multiWorldApi.getLogger().warning("World storage didn't finish writing in time, some world data may not be saved");
            }

        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private void flush() {
        final FileConfiguration snapshot = this.pendingSnapshot.getAndSet(null);

        if ((snapshot != null) && (!this.writeSnapshot(snapshot))) {
            this.pendingSnapshot.compareAndSet(null, snapshot);
        }
    }

    private boolean writeSnapshot(@NotNull final FileConfiguration snapshot) {
        final File file = super.getConfigurationFile();
        final File temporaryFile = new File(file.getParentFile(), file.getName() + ".tmp");

        try {
            if (this.backupPending) {
                final File backup = this.createBackup();

                this.multiWorldApi.getLogger().log(Level.INFO, "Created backup {0} before saving {1}", new Object[]{backup.getName(), file.getName()});
                this.backupPending = false;
            }
            ConfigurationProvider.getProvider(super.getProvider()).save(snapshot, temporaryFile);
            FileUtil.moveFile(temporaryFile, file);

            return true;

        } catch (final IOException | RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.SEVERE, "Can't save file " + file.getName(), exception);
            return false;

        } finally {
            try {
                Files.deleteIfExists(temporaryFile.toPath());

            } catch (final IOException | RuntimeException exception) {
                this.multiWorldApi.getLogger().log(
                        Level.WARNING,
                        exception,
                        () -> "Could not delete temporary file " + temporaryFile.getName()
                );
            }
        }
    }


    synchronized void delete(@NotNull final NamespacedKey worldKey, @NotNull final File directory, @NotNull final BooleanSupplier safe,
                             @NotNull final BiConsumer<Boolean, Boolean> callback) {
        this.ensureOpen();
        this.executor.execute(() -> {
            final File trash = new File(directory.getAbsoluteFile().getParentFile(), String.format("%s.deleting-%d", directory.getName(), System.currentTimeMillis()));
            boolean moved = false;
            boolean committed = false;

            try {
                if ((!safe.getAsBoolean()) || (Files.isSymbolicLink(directory.toPath()))) {
                    throw new IOException("Unsafe World directory " + directory);
                }

                if (directory.exists()) {
                    Files.move(directory.toPath(), trash.toPath());
                    moved = true;
                }
                committed = this.commitDeletion(worldKey);

                if ((committed) && (moved)) {
                    this.removeCommittedDirectory(trash);
                }

            } catch (final IOException | RuntimeException exception) {
                this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Cannot delete World %s", worldKey), exception);
            }
            final boolean recoverable = (committed) || (!moved) || (this.restoreDirectory(directory, trash));
            callback.accept(committed, recoverable);
        });
    }

    private boolean commitDeletion(@NotNull final NamespacedKey worldKey) {
        final String path = this.path(worldKey);
        final FileConfiguration snapshot;

        synchronized (this) {
            snapshot = this.snapshot(super.getFileConfiguration());
        }
        snapshot.set(path, null);

        if (!this.writeSnapshot(snapshot)) {
            return false;
        }

        synchronized (this) {
            super.getFileConfiguration().set(path, null);
            final FileConfiguration pending = this.pendingSnapshot.get();

            if (pending != null) {
                pending.set(path, null);
            }
        }
        return true;
    }

    private boolean restoreDirectory(@NotNull final File directory, @NotNull final File trash) {
        try {
            Files.move(trash.toPath(), directory.toPath());
            return true;

        } catch (final IOException | RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.SEVERE, String.format("Cannot restore World directory %s from %s", directory, trash), exception);
            return false;
        }
    }

    private void removeCommittedDirectory(@NotNull final File directory) {
        if (!directory.exists()) {
            return;
        }
        final File trash = new File(directory.getParentFile(), directory.getName().replaceFirst("[.]deleting-([0-9]{13})$", ".deleted-$1"));

        try {
            Files.move(directory.toPath(), trash.toPath());

        } catch (final IOException | RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, String.format("Cannot move deleted World directory %s", directory), exception);
            return;
        }

        if (!this.multiWorldApi.isEnabled()) {
            return;
        }

        try {
            this.multiWorldApi.getScheduler().runTaskAsynchronously(() -> {
                try {
                    FileUtils.deleteDirectory(trash);

                } catch (final IOException | RuntimeException exception) {
                    this.multiWorldApi.getLogger().log(Level.WARNING, String.format("Cannot remove deleted World directory %s", trash), exception);
                }
            });

        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, String.format("Keeping deleted World directory %s for startup cleanup", trash), exception);
        }
    }

    @Override
    public synchronized void insert(@NotNull final WorldContext context) {
        Objects.requireNonNull(context, "context");

        this.ensureAvailable(context.getKey());
        if (this.exists(context)) {
            throw new IllegalStateException("World already exists: " + context.getKey());
        }
        this.write(context);
        this.saveFile();
    }

    @Override
    public void delete(@NotNull final WorldContext context) {
        this.delete(Objects.requireNonNull(context, "context").getKey());
    }

    @Override
    public synchronized void delete(@NotNull final NamespacedKey worldKey) {
        Objects.requireNonNull(worldKey, "worldKey");

        this.ensureAvailable(worldKey);
        super.getFileConfiguration().set(this.path(worldKey), null);
        this.saveFile();
    }

    @Override
    public boolean exists(@NotNull final WorldContext context) {
        return this.exists(Objects.requireNonNull(context, "context").getKey());
    }

    @Override
    public synchronized boolean exists(@NotNull final NamespacedKey worldKey) {
        return super.getFileConfiguration().contains(this.path(Objects.requireNonNull(worldKey, "worldKey")));
    }

    @Override
    public synchronized void deleteAll() {
        this.ensureOpen();

        if ((this.multiWorldApi.getWorldRegistry() instanceof final DefaultWorldRegistry registry) && (registry.hasReservations())) {
            throw new IllegalStateException("World operation in progress");
        }

        for (final String key : super.getFileConfiguration().getKeys()) {
            super.getFileConfiguration().set(key, null);
        }
        this.saveFile();
    }

    @Override
    public synchronized void update(@NotNull final WorldContext context, @NotNull final WorldProperty property, @NotNull final Object value) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(property, "property");
        Objects.requireNonNull(value, "value");

        this.ensureAvailable(context.getKey());
        if (!this.exists(context)) {
            throw new IllegalStateException("World does not exist: " + context.getKey());
        }
        if (!property.getType().isInstance(value)) {
            throw new IllegalArgumentException("Invalid value type for " + property.getKey());
        }
        final Object storedValue = value instanceof WorldAccessPolicy policy ? policy.encode()
                : value instanceof com.dev7ex.multiworld.api.world.flag.WorldFlags flags ? com.dev7ex.multiworld.world.flag.WorldFlagJsonCodec.toConfiguration(flags)
                : value instanceof WorldLinks links ? links.encode()
                : value instanceof TextColor color ? color.asHexString()
                : value instanceof Material material ? material.name()
                : value instanceof Enum<?> enumValue ? enumValue.name() : value;
        super.getFileConfiguration().set(this.path(context.getKey()) + "." + property.getKey(), storedValue);
        this.saveFile();
    }

    @Override
    @NotNull
    public synchronized Optional<WorldContext> find(@NotNull final NamespacedKey worldKey) {
        Objects.requireNonNull(worldKey, "worldKey");

        if (!this.exists(worldKey)) {
            return Optional.empty();
        }

        final String path = this.path(worldKey) + ".";
        final FileConfiguration configuration = super.getFileConfiguration();

        try {
            return Optional.of(DefaultWorldContext.builder()
                    .setKey(worldKey)
                    .setName(configuration.getString(path + WorldProperty.NAME.getKey(), worldKey.getKey()))
                    .setDirectoryName(configuration.getString(path + WorldProperty.DIRECTORY_NAME.getKey(), configuration.getString(path + WorldProperty.NAME.getKey(), worldKey.getKey())))
                    .setDisplayName(configuration.getString(path + WorldProperty.DISPLAY_NAME.getKey(), worldKey.getKey()))
                    .setDescription(configuration.getString(path + WorldProperty.DESCRIPTION.getKey(), ""))
                    .setAccessPolicy(this.readAccessPolicy(configuration.getString(path + WorldProperty.ACCESS_POLICY.getKey(), ""), worldKey))
                    .setFlags(this.readFlags(configuration.get(path + WorldProperty.FLAGS.getKey()), worldKey))
                    .setLinks(this.readLinks(configuration.getString(path + WorldProperty.LINKS.getKey(), ""), worldKey))
                    .setColor(ParserUtil.parseTextColor(configuration.getString(path + WorldProperty.COLOR.getKey())))
                    .setIcon(ParserUtil.parseMaterial(configuration.getString(path + WorldProperty.ICON.getKey())))
                    .setCreatorName(configuration.getString(path + WorldProperty.CREATOR_NAME.getKey(), "Unknown"))
                    .setRegistrationTimestamp(configuration.getLong(path + WorldProperty.REGISTRATION_TIMESTAMP.getKey(), System.currentTimeMillis()))
                    .setGroupId(configuration.getInt(path + WorldProperty.GROUP_ID.getKey(), 0))
                    .setEnvironment(WorldEnvironment.valueOf(configuration.getString(path + WorldProperty.ENVIRONMENT.getKey(), "NORMAL")))
                    .setType(WorldType.valueOf(configuration.getString(path + WorldProperty.TYPE.getKey(), "NORMAL")))
                    .setSeed(configuration.getLong(path + WorldProperty.SEED.getKey(), 0))
                    .setGeneratorName(configuration.getString(path + WorldProperty.GENERATOR_NAME.getKey(), "Unknown"))
                    .build());
        } catch (final RuntimeException exception) {
            return Optional.empty();
        }
    }

    @Override
    @NotNull
    public synchronized Map<NamespacedKey, WorldContext> findAll() {
        return super.getFileConfiguration().getKeys().stream()
                .map(NamespacedKey::fromString)
                .filter(Objects::nonNull)
                .flatMap(key -> this.find(key)
                        .map(context -> Map.entry(key, context))
                        .stream())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    public void cleanup() {

    }

    private @NotNull File createBackup() throws IOException {
        final File file = super.getConfigurationFile();
        final File backupFile = new File(file.getParentFile(), String.format("%s.%d.bak", file.getName(), System.currentTimeMillis()));

        Files.copy(file.toPath(), backupFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return backupFile;
    }

    private com.dev7ex.multiworld.api.world.flag.WorldFlags readFlags(final Object value, final NamespacedKey key) {
        try {
            return com.dev7ex.multiworld.world.flag.WorldFlagJsonCodec.read(value);
        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, "Invalid flags for " + key, exception);
            return com.dev7ex.multiworld.api.world.flag.WorldFlags.EMPTY;
        }
    }

    private WorldLinks readLinks(final String value, final NamespacedKey key) {
        try {
            return WorldLinks.decode(value);
        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, "Invalid portal links for " + key, exception);
            return WorldLinks.EMPTY;
        }
    }

    private WorldAccessPolicy readAccessPolicy(final String value, final NamespacedKey key) {
        try {
            return WorldAccessPolicy.decode(value);
        } catch (final IllegalArgumentException exception) {
            // Corrupt policy must never silently open a restricted world.
            this.multiWorldApi.getLogger().log(Level.SEVERE, "Invalid access policy for " + key + "; restricting entry", exception);
            return WorldAccessPolicy.OPEN.withEnabled(true, true);
        }
    }

    private void write(@NotNull final WorldContext context) {
        final String path = this.path(context.getKey()) + ".";
        final FileConfiguration configuration = super.getFileConfiguration();

        configuration.set(path + WorldProperty.NAME.getKey(), context.getName());
        configuration.set(path + WorldProperty.DIRECTORY_NAME.getKey(), context.getDirectoryName());
        configuration.set(path + WorldProperty.DISPLAY_NAME.getKey(), context.getDisplayName());
        configuration.set(path + WorldProperty.DESCRIPTION.getKey(), context.getDescription());
        configuration.set(path + WorldProperty.ACCESS_POLICY.getKey(), context.getAccessPolicy().encode());
        configuration.set(path + WorldProperty.FLAGS.getKey(), com.dev7ex.multiworld.world.flag.WorldFlagJsonCodec.toConfiguration(context.getFlags()));
        configuration.set(path + WorldProperty.LINKS.getKey(), context.getLinks().encode());
        configuration.set(path + WorldProperty.COLOR.getKey(), context.getColor().asHexString());
        configuration.set(path + WorldProperty.ICON.getKey(), context.getIcon().toString());
        configuration.set(path + WorldProperty.CREATOR_NAME.getKey(), context.getCreatorName());
        configuration.set(path + WorldProperty.REGISTRATION_TIMESTAMP.getKey(), context.getRegistrationTimestamp());
        configuration.set(path + WorldProperty.GROUP_ID.getKey(), context.getGroupId());
        configuration.set(path + WorldProperty.ENVIRONMENT.getKey(), context.getEnvironment().toString());
        configuration.set(path + WorldProperty.GENERATOR_NAME.getKey(), context.getGeneratorName());
        configuration.set(path + WorldProperty.SEED.getKey(), context.getSeed());
        configuration.set(path + WorldProperty.TYPE.getKey(), context.getType().toString());
    }

    @NotNull
    private String path(@NotNull final NamespacedKey worldKey) {
        return worldKey.asString();
    }
}
