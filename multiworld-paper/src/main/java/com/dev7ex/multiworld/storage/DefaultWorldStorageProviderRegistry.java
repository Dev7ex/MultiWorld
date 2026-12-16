package com.dev7ex.multiworld.storage;

import com.dev7ex.multicommon.api.storage.exception.StorageException;
import com.dev7ex.multicommon.api.storage.provider.StorageProvider;
import com.dev7ex.multicommon.api.storage.provider.StorageProviderKey;
import com.dev7ex.multicommon.api.storage.provider.StorageProviderState;
import com.dev7ex.multiworld.api.storage.WorldStorageProviderRegistry;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * @author Dev7ex
 * @since 16.12.2026
 */
public final class DefaultWorldStorageProviderRegistry implements WorldStorageProviderRegistry {

    private final Map<StorageProviderKey, StorageProvider<?>> providers = new LinkedHashMap<>();

    @Override
    public synchronized void register(@NotNull final StorageProvider<?> provider) {
        if (this.providers.putIfAbsent(provider.key(), provider) != null) {
            throw new StorageException("Storage provider is already registered: " + provider.key());
        }
    }

    @Override
    public synchronized void unregister(@NotNull final StorageProviderKey key) {
        final StorageProvider<?> provider = this.providers.get(key);

        if (provider == null) {
            return;
        }

        this.validateRemoval(provider);
        this.providers.remove(key);
    }

    @Override
    public synchronized void unregisterAll() {
        this.providers.values().forEach(this::validateRemoval);
        this.providers.clear();
    }

    @Override
    public synchronized boolean isRegistered(@NotNull final StorageProviderKey key) {
        return this.providers.containsKey(key);
    }

    @Override
    @NotNull
    public synchronized Optional<StorageProvider<?>> find(@NotNull final StorageProviderKey key) {
        return Optional.ofNullable(this.providers.get(key));
    }

    @Override
    @NotNull
    public synchronized Collection<StorageProvider<?>> getProviders() {
        return List.copyOf(this.providers.values());
    }

    private void validateRemoval(@NotNull final StorageProvider<?> provider) {
        final StorageProviderState state = provider.state();

        if ((state == StorageProviderState.UNINITIALIZED) || (state == StorageProviderState.SHUTDOWN)) {
            return;
        }

        throw new StorageException("Cannot unregister storage provider in state " + state + ": " + provider.key());
    }

}