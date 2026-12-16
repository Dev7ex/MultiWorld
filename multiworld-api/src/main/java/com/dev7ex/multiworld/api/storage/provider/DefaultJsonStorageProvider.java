package com.dev7ex.multiworld.storage.provider.json;

import com.dev7ex.multicommon.api.storage.exception.StorageException;
import com.dev7ex.multicommon.api.storage.provider.StorageProviderState;
import com.dev7ex.multicommon.api.storage.provider.json.JsonStorageConfiguration;
import com.dev7ex.multicommon.api.storage.provider.json.JsonStorageProvider;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * @author Dev7ex
 * @since 16.12.2026
 */
@RequiredArgsConstructor
public final class DefaultJsonStorageProvider implements JsonStorageProvider {

    @NonNull
    @Getter(AccessLevel.PUBLIC)
    @Accessors(fluent = true)
    private final JsonStorageConfiguration configuration;

    @Getter(AccessLevel.PUBLIC)
    @Accessors(fluent = true)
    private volatile StorageProviderState state = StorageProviderState.UNINITIALIZED;

    @Override
    public synchronized void initialize() {
        if (this.isInitialized()) {
            return;
        }

        this.state = StorageProviderState.INITIALIZING;

        try {
            final Path directory = this.configuration.directory();

            Files.createDirectories(directory);

            if (!Files.isDirectory(directory)) {
                throw new IOException("Storage path is not a directory: " + directory);
            }

            if (!Files.isWritable(directory)) {
                throw new IOException("Storage directory is not writable: " + directory);
            }

            this.state = StorageProviderState.INITIALIZED;

        } catch (final IOException | RuntimeException exception) {
            this.state = StorageProviderState.FAILED;

            throw new StorageException("Failed to initialize JSON storage provider: " + this.key(), exception);
        }
    }

    @Override
    public synchronized void shutdown() {
        if (this.state == StorageProviderState.SHUTDOWN) {
            return;
        }

        this.state = StorageProviderState.SHUTTING_DOWN;
        this.state = StorageProviderState.SHUTDOWN;
    }

}