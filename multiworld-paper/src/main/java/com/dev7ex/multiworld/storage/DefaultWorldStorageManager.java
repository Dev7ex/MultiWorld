package com.dev7ex.multiworld.storage;

import com.dev7ex.multicommon.api.storage.exception.StorageException;
import com.dev7ex.multicommon.api.storage.provider.StorageProvider;
import com.dev7ex.multicommon.api.storage.provider.StorageProviderKey;
import com.dev7ex.multicommon.api.storage.provider.StorageProviderState;
import com.dev7ex.multicommon.api.storage.provider.StorageProviderType;
import com.dev7ex.multicommon.api.storage.provider.json.JsonStorageConfiguration;
import com.dev7ex.multicommon.api.storage.provider.sql.SqlStorageConfiguration;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.storage.WorldStorageManager;
import com.dev7ex.multiworld.api.storage.WorldStorageProviderRegistry;
import com.dev7ex.multiworld.storage.provider.sql.DefaultSqlStorageProvider;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * @author Dev7ex
 * @since 16.12.2026
 */
@RequiredArgsConstructor
public final class DefaultWorldStorageManager implements WorldStorageManager {

    private final MultiWorldApi multiWorldApi;

    @Getter(AccessLevel.PUBLIC)
    private final WorldStorageProviderRegistry providerRegistry = new DefaultWorldStorageProviderRegistry();

    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "MultiWorld-Storage");
        thread.setDaemon(true);
        return thread;
    });

    @Override
    public synchronized void initialize() {
        if (this.executor.isShutdown()) {
            throw new StorageException("Storage manager has already been shut down");
        }

        if (this.providerRegistry.getProviders().isEmpty()) {
            this.registerProviders();
        }

        final List<StorageProvider<?>> initializedProviders = new ArrayList<>();

        try {
            for (final StorageProvider<?> provider : this.providerRegistry.getProviders()) {
                if (provider.isInitialized()) {
                    continue;
                }

                initializedProviders.add(provider);

                provider.initialize();
            }

        } catch (final RuntimeException exception) {
            Collections.reverse(initializedProviders);

            for (final StorageProvider<?> provider : initializedProviders) {
                try {
                    provider.shutdown();

                } catch (final RuntimeException shutdownException) {
                    exception.addSuppressed(shutdownException);
                }
            }

            throw new StorageException("Failed to initialize storage manager", exception);
        }
    }

    @Override
    public synchronized void initialize(@NotNull final StorageProviderKey key) {
        if (this.executor.isShutdown()) {
            throw new StorageException("Storage manager has already been shut down");
        }

        final StorageProvider<?> provider = this.resolveProvider(key);

        if (provider.isInitialized()) {
            return;
        }

        try {
            provider.initialize();

        } catch (final RuntimeException exception) {
            try {
                provider.shutdown();

            } catch (final RuntimeException shutdownException) {
                exception.addSuppressed(shutdownException);
            }

            throw new StorageException("Failed to initialize storage provider: " + key, exception);
        }
    }

    @Override
    public synchronized void shutdown() {
        boolean interrupted = Thread.interrupted();

        try {
            this.shutdownExecutor();

            final List<StorageProvider<?>> providers = new ArrayList<>(this.providerRegistry.getProviders());

            Collections.reverse(providers);

            final StorageException failure = new StorageException("Failed to shut down storage providers");

            for (final StorageProvider<?> provider : providers) {
                interrupted |= Thread.interrupted();

                try {
                    this.shutdownProvider(provider);

                } catch (final RuntimeException exception) {
                    failure.addSuppressed(exception);
                }
            }

            if (failure.getSuppressed().length != 0) {
                throw failure;
            }

        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public synchronized void shutdown(@NotNull final StorageProviderKey key) {
        this.shutdownProvider(this.resolveProvider(key));
    }

    private void shutdownProvider(@NotNull final StorageProvider<?> provider) {
        if ((provider.state() == StorageProviderState.UNINITIALIZED)
                || (provider.state() == StorageProviderState.SHUTDOWN)) {
            return;
        }

        provider.shutdown();
    }

    private void registerProviders() {
        this.registerSqliteProvider("users", "user.db");
        this.registerSqliteProvider("groups", "group.db");

        this.registerJsonProvider("users", this.multiWorldApi.getUserDirectory().toPath());
        this.registerJsonProvider("groups", this.multiWorldApi.getDataFolder().toPath());
    }

    private void registerSqliteProvider(@NotNull final String name, @NotNull final String fileName) {
        final StorageProviderKey key = StorageProviderKey.of(StorageProviderType.SQLITE, name);
        final File databaseFile = new File(this.multiWorldApi.getDatabaseDirectory(), fileName);

        this.providerRegistry.register(new DefaultSqlStorageProvider(
                SqlStorageConfiguration.builder()
                        .key(key)
                        .jdbcUrl("jdbc:sqlite:" + databaseFile.getAbsolutePath())
                        .minimumIdle(1)
                        .maximumPoolSize(1)
                        .build()
        ));
    }

    private void registerJsonProvider(@NotNull final String name, @NotNull final Path directory) {
        final StorageProviderKey key = StorageProviderKey.of(StorageProviderType.JSON, name);

        this.providerRegistry.register(new com.dev7ex.multiworld.storage.provider.json.DefaultJsonStorageProvider(
                JsonStorageConfiguration.builder()
                        .key(key)
                        .directory(directory)
                        .prettyPrinting(true)
                        .atomicWrites(true)
                        .build()
        ));
    }

    private void shutdownExecutor() {
        this.executor.shutdown();

        if (this.awaitTermination(10L)) {
            return;
        }

        this.executor.shutdownNow();

        if (!this.awaitTermination(5L)) {
            throw new StorageException("Storage executor did not terminate");
        }
    }

    private boolean awaitTermination(final long seconds) {
        final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        boolean interrupted = false;

        try {
            while (!this.executor.isTerminated()) {
                final long remaining = deadline - System.nanoTime();

                if (remaining <= 0L) {
                    return false;
                }

                try {
                    return this.executor.awaitTermination(remaining, TimeUnit.NANOSECONDS);

                } catch (final InterruptedException exception) {
                    interrupted = true;
                }
            }

            return true;

        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @NotNull
    private StorageProvider<?> resolveProvider(@NotNull final StorageProviderKey key) {
        return this.providerRegistry.find(key)
                .orElseThrow(() -> new StorageException("Unknown storage provider: " + key));
    }

    @Override
    @NotNull
    public Executor getExecutor() {
        return this.executor;
    }

}