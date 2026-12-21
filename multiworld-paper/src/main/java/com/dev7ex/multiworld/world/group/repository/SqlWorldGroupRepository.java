package com.dev7ex.multiworld.world.group.repository;

import com.dev7ex.multicommon.api.storage.provider.sql.SqlStorageProvider;
import com.dev7ex.multicommon.api.storage.repository.RepositoryException;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupFactory;
import com.dev7ex.multiworld.api.world.group.WorldGroupRepository;
import org.jetbrains.annotations.NotNull;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

/**
 * @author Dev7ex
 * @since 19.12.2026
 */
public final class SqlWorldGroupRepository implements WorldGroupRepository {

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS multiworld_groups (
                id INTEGER NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                display_name TEXT NOT NULL,
                color VARCHAR(7) NOT NULL,
                icon VARCHAR(128) NOT NULL,
                creator_name TEXT NOT NULL,
                registration_timestamp BIGINT NOT NULL
            )
            """;

    private static final String INSERT = """
            INSERT INTO multiworld_groups (
                name,
                display_name,
                color,
                icon,
                creator_name,
                registration_timestamp,
                id
            ) VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE multiworld_groups
            SET name = ?,
                display_name = ?,
                color = ?,
                icon = ?,
                creator_name = ?,
                registration_timestamp = ?
            WHERE id = ?
            """;

    private static final String DELETE = """
            DELETE FROM multiworld_groups
            WHERE id = ?
            """;

    private static final String DELETE_ALL = """
            DELETE FROM multiworld_groups
            """;

    private static final String EXISTS = """
            SELECT 1 FROM multiworld_groups
            WHERE id = ?
            """;

    private static final String FIND = """
            SELECT * FROM multiworld_groups
            WHERE id = ?
            """;

    private static final String FIND_ALL = """
            SELECT * FROM multiworld_groups
            """;

    private final WorldGroupFactory groupFactory;
    private final SqlStorageProvider storageProvider;
    private final Executor executor;

    public SqlWorldGroupRepository(@NotNull final MultiWorldApi multiWorldApi,
                                   @NotNull final SqlStorageProvider storageProvider,
                                   @NotNull final Executor executor) {
        this.groupFactory = multiWorldApi.getGroupFactory();
        this.storageProvider = storageProvider;
        this.executor = executor;
    }

    public void initializeSchema() {
        try (final Connection connection = this.storageProvider.getConnection();
             final Statement statement = connection.createStatement()) {

            statement.execute(SqlWorldGroupRepository.CREATE_TABLE);

        } catch (final SQLException exception) {
            throw new RepositoryException("Can't initialize world group schema", exception);
        }
    }

    @Override
    @NotNull
    public CompletableFuture<Void> insert(@NotNull final WorldGroup group) {
        final WorldGroupData data = WorldGroupData.from(group);

        return this.execute(() -> {
            this.executeTransaction(connection -> {
                try (final PreparedStatement statement = connection.prepareStatement(SqlWorldGroupRepository.INSERT)) {
                    this.bind(statement, data);

                    if (statement.executeUpdate() != 1) {
                        throw new RepositoryException("Can't insert world group: " + data.id());
                    }
                }
            });

            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> delete(final int id) {
        return this.execute(() -> {
            this.executeTransaction(connection -> {
                try (final PreparedStatement statement = connection.prepareStatement(SqlWorldGroupRepository.DELETE)) {
                    statement.setInt(1, id);

                    if (statement.executeUpdate() == 0) {
                        throw new RepositoryException("Unknown world group: " + id);
                    }
                }
            });

            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> deleteAll() {
        return this.execute(() -> {
            this.executeTransaction(connection -> {
                try (final PreparedStatement statement = connection.prepareStatement(SqlWorldGroupRepository.DELETE_ALL)) {
                    statement.executeUpdate();
                }
            });

            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> update(@NotNull final WorldGroup group) {
        final WorldGroupData data = WorldGroupData.from(group);

        return this.execute(() -> {
            this.executeTransaction(connection -> {
                try (final PreparedStatement statement = connection.prepareStatement(SqlWorldGroupRepository.UPDATE)) {
                    this.bind(statement, data);

                    final int updated = statement.executeUpdate();

                    if ((updated == 0) && (!this.exists(connection, data.id()))) {
                        throw new RepositoryException("Unknown world group: " + data.id());
                    }
                }
            });

            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Boolean> exists(final int id) {
        return this.execute(() -> {
            try (final Connection connection = this.storageProvider.getConnection()) {
                return this.exists(connection, id);
            }
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Optional<WorldGroup>> find(final int id) {
        return this.execute(() -> {
            try (final Connection connection = this.storageProvider.getConnection();
                 final PreparedStatement statement = connection.prepareStatement(SqlWorldGroupRepository.FIND)) {

                statement.setInt(1, id);

                try (final ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return Optional.empty();
                    }

                    return Optional.of(this.read(resultSet).toGroup(this.groupFactory));
                }
            }
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Map<Integer, WorldGroup>> findAll() {
        return this.execute(() -> {
            final Map<Integer, WorldGroup> groups = new HashMap<>();

            try (final Connection connection = this.storageProvider.getConnection();
                 final PreparedStatement statement = connection.prepareStatement(SqlWorldGroupRepository.FIND_ALL);
                 final ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    final WorldGroupData data = this.read(resultSet);

                    groups.put(data.id(), data.toGroup(this.groupFactory));
                }
            }

            return Map.copyOf(groups);
        });
    }

    private boolean exists(@NotNull final Connection connection, final int id) throws SQLException {
        try (final PreparedStatement statement = connection.prepareStatement(SqlWorldGroupRepository.EXISTS)) {
            statement.setInt(1, id);

            try (final ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private void bind(@NotNull final PreparedStatement statement,
                      @NotNull final WorldGroupData data) throws SQLException {
        statement.setString(1, data.name());
        statement.setString(2, data.displayName());
        statement.setString(3, data.color());
        statement.setString(4, data.icon());
        statement.setString(5, data.creatorName());
        statement.setLong(6, data.registrationTimestamp());
        statement.setInt(7, data.id());
    }

    @NotNull
    private WorldGroupData read(@NotNull final ResultSet resultSet) throws SQLException {
        return new WorldGroupData(
                resultSet.getInt("id"),
                resultSet.getString("name"),
                resultSet.getString("display_name"),
                resultSet.getString("color"),
                resultSet.getString("icon"),
                resultSet.getString("creator_name"),
                resultSet.getLong("registration_timestamp")
        );
    }

    private void executeTransaction(@NotNull final SqlOperation operation) throws SQLException {
        try (final Connection connection = this.storageProvider.getConnection()) {
            connection.setAutoCommit(false);

            try {
                operation.execute(connection);

                connection.commit();

            } catch (final SQLException | RuntimeException exception) {
                try {
                    connection.rollback();

                } catch (final SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }

                throw exception;
            }
        }
    }

    @NotNull
    private <T> CompletableFuture<T> execute(@NotNull final Callable<T> operation) {
        try {
            return CompletableFuture.supplyAsync(() -> {
                try {
                    return operation.call();

                } catch (final RepositoryException exception) {
                    throw exception;

                } catch (final Exception exception) {
                    throw new RepositoryException("World group SQL operation failed", exception);
                }
            }, this.executor);

        } catch (final RejectedExecutionException exception) {
            return CompletableFuture.failedFuture(
                    new RepositoryException("World group repository executor is unavailable", exception)
            );
        }
    }

    @FunctionalInterface
    private interface SqlOperation {

        void execute(@NotNull final Connection connection) throws SQLException;

    }

}