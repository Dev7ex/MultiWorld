package com.dev7ex.multiworld.user.repository;

import com.dev7ex.multicommon.api.storage.exception.StorageException;
import com.dev7ex.multicommon.api.storage.provider.StorageProvider;
import com.dev7ex.multicommon.api.storage.provider.StorageProviderKey;
import com.dev7ex.multicommon.api.storage.provider.StorageProviderType;
import com.dev7ex.multicommon.api.storage.provider.json.JsonStorageProvider;
import com.dev7ex.multicommon.api.storage.provider.sql.SqlStorageProvider;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.user.WorldUserRepository;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.Executor;

/**
 * @author Dev7ex
 * @since 16.12.2026
 */
@RequiredArgsConstructor
public final class WorldUserRepositoryFactory {

    private final MultiWorldApi multiWorldApi;

    @NotNull
    public WorldUserRepository create() {
        return this.create(StorageProviderKey.of(StorageProviderType.SQLITE, "users"));
    }

    @NotNull
    public WorldUserRepository create(@NotNull final StorageProviderKey key) {
        final StorageProvider<?> provider = this.multiWorldApi.getStorageProviderRegistry()
                .find(key)
                .orElseThrow(() -> new StorageException("Unknown storage provider: " + key));

        return this.create(provider);
    }

    @NotNull
    public WorldUserRepository create(@NotNull final StorageProvider<?> provider) {
        if (!provider.isInitialized()) {
            throw new StorageException("Storage provider is not initialized: " + provider.key());
        }

        final Executor executor = this.multiWorldApi.getStorageManager().getExecutor();

        if (provider instanceof final SqlStorageProvider sqlProvider) {
            final SqlWorldUserRepository repository = new SqlWorldUserRepository(this.multiWorldApi, sqlProvider, executor);

            repository.initializeSchema();

            return repository;
        }

        if (provider instanceof final JsonStorageProvider jsonProvider) {
            return new JsonWorldUserRepository(this.multiWorldApi, jsonProvider, executor);
        }

        throw new StorageException("Unsupported user storage provider: " + provider.key());
    }

}