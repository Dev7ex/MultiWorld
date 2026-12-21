package com.dev7ex.multiworld.world.group.repository;

import com.dev7ex.multicommon.api.storage.exception.StorageException;
import com.dev7ex.multicommon.api.storage.provider.StorageProvider;
import com.dev7ex.multicommon.api.storage.provider.StorageProviderKey;
import com.dev7ex.multicommon.api.storage.provider.StorageProviderType;
import com.dev7ex.multicommon.api.storage.provider.json.JsonStorageProvider;
import com.dev7ex.multicommon.api.storage.provider.sql.SqlStorageProvider;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.group.WorldGroupRepository;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.Executor;

/**
 * @author Dev7ex
 * @since 19.12.2026
 */
@RequiredArgsConstructor
public final class WorldGroupRepositoryFactory {

    private final MultiWorldApi multiWorldApi;

    @NotNull
    public WorldGroupRepository create() {
        return this.create(StorageProviderKey.of(StorageProviderType.JSON, "groups"));
    }

    @NotNull
    public WorldGroupRepository create(@NotNull final StorageProviderKey key) {
        final StorageProvider<?> provider = this.multiWorldApi.getStorageProviderRegistry()
                .find(key)
                .orElseThrow(() -> new StorageException("Unknown storage provider: " + key));

        return this.create(provider);
    }

    @NotNull
    public WorldGroupRepository create(@NotNull final StorageProvider<?> provider) {
        if (!provider.isInitialized()) {
            throw new StorageException("Storage provider is not initialized: " + provider.key());
        }

        final Executor executor = this.multiWorldApi.getStorageManager().getExecutor();

        if (provider instanceof final SqlStorageProvider sqlProvider) {
            final SqlWorldGroupRepository repository = new SqlWorldGroupRepository(this.multiWorldApi, sqlProvider, executor);

            repository.initializeSchema();

            return repository;
        }

        if (provider instanceof final JsonStorageProvider jsonProvider) {
            return new JsonWorldGroupRepository(this.multiWorldApi, jsonProvider, executor);
        }

        throw new StorageException("Unsupported group storage provider: " + provider.key());
    }

}