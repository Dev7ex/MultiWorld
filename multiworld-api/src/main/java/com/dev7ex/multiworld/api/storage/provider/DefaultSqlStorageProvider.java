package com.dev7ex.multiworld.storage.provider.sql;

import com.dev7ex.multicommon.api.storage.exception.StorageException;
import com.dev7ex.multicommon.api.storage.provider.StorageProviderState;
import com.dev7ex.multicommon.api.storage.provider.sql.SqlStorageConfiguration;
import com.dev7ex.multicommon.api.storage.provider.sql.SqlStorageProvider;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.NotNull;

import javax.sql.DataSource;

/**
 * @author Dev7ex
 * @since 16.12.2026
 */
@RequiredArgsConstructor
public final class DefaultSqlStorageProvider implements SqlStorageProvider {

    @NonNull
    @Getter(AccessLevel.PUBLIC)
    @Accessors(fluent = true)
    private final SqlStorageConfiguration configuration;

    @Getter(AccessLevel.PUBLIC)
    @Accessors(fluent = true)
    private volatile StorageProviderState state = StorageProviderState.UNINITIALIZED;

    private volatile HikariDataSource dataSource;

    @Override
    public synchronized void initialize() {
        if (this.isInitialized()) {
            return;
        }

        if (this.dataSource != null) {
            throw new StorageException("SQL storage provider has not been shut down: " + this.key());
        }

        this.state = StorageProviderState.INITIALIZING;

        try {
            this.dataSource = new HikariDataSource(this.createHikariConfiguration());
            this.state = StorageProviderState.INITIALIZED;

        } catch (final RuntimeException exception) {
            this.state = StorageProviderState.FAILED;

            throw new StorageException("Failed to initialize SQL storage provider: " + this.key(), exception);
        }
    }

    @Override
    public synchronized void shutdown() {
        if (this.state == StorageProviderState.SHUTDOWN) {
            return;
        }

        this.state = StorageProviderState.SHUTTING_DOWN;

        try {
            if (this.dataSource != null) {
                this.dataSource.close();
                this.dataSource = null;
            }

            this.state = StorageProviderState.SHUTDOWN;

        } catch (final RuntimeException exception) {
            this.state = StorageProviderState.FAILED;

            throw new StorageException("Failed to shut down SQL storage provider: " + this.key(), exception);
        }
    }

    @Override
    @NotNull
    public DataSource getDataSource() {
        final HikariDataSource dataSource = this.dataSource;

        if ((!this.isInitialized()) || (dataSource == null) || (dataSource.isClosed())) {
            throw new StorageException("SQL storage provider is not initialized: " + this.key());
        }

        return dataSource;
    }

    @NotNull
    private HikariConfig createHikariConfiguration() {
        final HikariConfig configuration = new HikariConfig();

        configuration.setPoolName("MultiWorld-" + this.key().type().key() + "-" + this.key().identifier());
        configuration.setJdbcUrl(this.configuration.jdbcUrl());

        if (this.configuration.username() != null) {
            configuration.setUsername(this.configuration.username());
        }

        if (this.configuration.password() != null) {
            configuration.setPassword(this.configuration.password());
        }

        configuration.setMinimumIdle(this.configuration.minimumIdle());
        configuration.setMaximumPoolSize(this.configuration.maximumPoolSize());
        configuration.setConnectionTimeout(this.configuration.connectionTimeout().toMillis());
        configuration.setIdleTimeout(this.configuration.idleTimeout().toMillis());
        configuration.setMaxLifetime(this.configuration.maximumLifetime().toMillis());

        configuration.setAutoCommit(true);
        configuration.setInitializationFailTimeout(1L);

        if (this.key().type() == com.dev7ex.multicommon.api.storage.provider.StorageProviderType.SQLITE) {
            configuration.setConnectionInitSql("PRAGMA busy_timeout = 5000");
        }

        return configuration;
    }

}