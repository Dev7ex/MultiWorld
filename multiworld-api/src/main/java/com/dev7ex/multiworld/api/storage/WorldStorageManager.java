package com.dev7ex.multiworld.api.storage;

import com.dev7ex.multicommon.api.storage.StorageManager;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.Executor;

/**
 * @author Dev7ex
 * @since 16.12.2026
 */
public interface WorldStorageManager extends StorageManager {

    @NotNull
    Executor getExecutor();

    @Override
    @NotNull
    WorldStorageProviderRegistry getProviderRegistry();

}