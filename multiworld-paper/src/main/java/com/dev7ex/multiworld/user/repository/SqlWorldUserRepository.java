package com.dev7ex.multiworld.user.repository;

import com.dev7ex.multicommon.api.storage.provider.sql.SqlStorageProvider;
import com.dev7ex.multicommon.api.storage.repository.RepositoryException;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.user.WorldUserLocation;
import com.dev7ex.multiworld.api.user.WorldUserRepository;
import com.dev7ex.multiworld.api.user.WorldUserSkin;
import com.dev7ex.multiworld.user.DefaultWorldUserLocation;
import com.dev7ex.multiworld.user.DefaultWorldUserSkin;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

import java.sql.*;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

/**
 * @author MGG
 * @since 22.11.2026
 */
@RequiredArgsConstructor
public final class SqlWorldUserRepository implements WorldUserRepository {

    private static final int SCHEMA_VERSION = 3;

    private static final String SELECT_USER = """
            SELECT name, first_login, last_login, skin_value, skin_signature
            FROM user WHERE unique_id = ?
            """;

    private static final String SELECT_LOCATIONS = """
            SELECT world.world_key, user_location.x, user_location.y,
                   user_location.z, user_location.yaw, user_location.pitch
            FROM user_location
            INNER JOIN world ON world.id = user_location.world_id
            WHERE user_location.unique_id = ?
            """;

    private static final String SELECT_WORLD = """
            SELECT id FROM world WHERE world_key = ?
            """;

    private static final String SQLITE_CREATE_USER_TABLE = """
            CREATE TABLE IF NOT EXISTS user (
                unique_id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                first_login INTEGER NOT NULL,
                last_login INTEGER NOT NULL,
                skin_value TEXT,
                skin_signature TEXT
            )
            """;

    private static final String SQLITE_CREATE_WORLD_TABLE = """
            CREATE TABLE IF NOT EXISTS world (
                id INTEGER PRIMARY KEY,
                world_key TEXT NOT NULL UNIQUE
            )
            """;

    private static final String SQLITE_CREATE_LOCATION_TABLE = """
            CREATE TABLE IF NOT EXISTS user_location (
                unique_id TEXT NOT NULL,
                world_id INTEGER NOT NULL,
                x REAL NOT NULL,
                y REAL NOT NULL,
                z REAL NOT NULL,
                yaw REAL NOT NULL,
                pitch REAL NOT NULL,
                PRIMARY KEY (unique_id, world_id)
            ) WITHOUT ROWID
            """;

    private static final String MYSQL_CREATE_USER_TABLE = """
            CREATE TABLE IF NOT EXISTS user (
                unique_id VARCHAR(36) NOT NULL PRIMARY KEY,
                name VARCHAR(16) NOT NULL,
                first_login BIGINT NOT NULL,
                last_login BIGINT NOT NULL,
                skin_value TEXT,
                skin_signature TEXT
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
            """;

    private static final String MYSQL_CREATE_WORLD_TABLE = """
            CREATE TABLE IF NOT EXISTS world (
                id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                world_key VARCHAR(255) NOT NULL UNIQUE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
            """;

    private static final String MYSQL_CREATE_LOCATION_TABLE = """
            CREATE TABLE IF NOT EXISTS user_location (
                unique_id VARCHAR(36) NOT NULL,
                world_id INT NOT NULL,
                x DOUBLE NOT NULL,
                y DOUBLE NOT NULL,
                z DOUBLE NOT NULL,
                yaw FLOAT NOT NULL,
                pitch FLOAT NOT NULL,
                PRIMARY KEY (unique_id, world_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
            """;

    private static final String SQLITE_SAVE_USER = """
            INSERT INTO user (
                unique_id, name, first_login, last_login,
                skin_value, skin_signature
            ) VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (unique_id) DO UPDATE SET
                name = excluded.name,
                last_login = excluded.last_login,
                skin_signature = CASE
                    WHEN excluded.skin_value IS NULL
                    THEN skin_signature
                    ELSE excluded.skin_signature
                END,
                skin_value = COALESCE(excluded.skin_value, skin_value)
            """;

    private static final String MYSQL_SAVE_USER = """
            INSERT INTO user (
                unique_id, name, first_login, last_login,
                skin_value, skin_signature
            ) VALUES (?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                name = VALUES(name),
                last_login = VALUES(last_login),
                skin_signature = CASE
                    WHEN VALUES(skin_value) IS NULL
                    THEN skin_signature
                    ELSE VALUES(skin_signature)
                END,
                skin_value = COALESCE(VALUES(skin_value), skin_value)
            """;

    private static final String SQLITE_SAVE_LOCATION = """
            INSERT INTO user_location (
                unique_id, world_id, x, y, z, yaw, pitch
            ) VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (unique_id, world_id) DO UPDATE SET
                x = excluded.x,
                y = excluded.y,
                z = excluded.z,
                yaw = excluded.yaw,
                pitch = excluded.pitch
            """;

    private static final String MYSQL_SAVE_LOCATION = """
            INSERT INTO user_location (
                unique_id, world_id, x, y, z, yaw, pitch
            ) VALUES (?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                x = VALUES(x),
                y = VALUES(y),
                z = VALUES(z),
                yaw = VALUES(yaw),
                pitch = VALUES(pitch)
            """;

    private static final String SQLITE_INSERT_WORLD = """
            INSERT INTO world (world_key) VALUES (?)
            ON CONFLICT (world_key) DO NOTHING
            """;

    private static final String MYSQL_INSERT_WORLD = """
            INSERT INTO world (world_key) VALUES (?)
            ON DUPLICATE KEY UPDATE world_key = world_key
            """;

    private final MultiWorldApi multiWorldApi;

    @Getter(AccessLevel.PUBLIC)
    private final SqlStorageProvider storageProvider;

    private final Executor executor;

    public void initializeSchema() {
        try (final Connection connection = this.storageProvider.getConnection()) {
            switch (this.storageProvider.type()) {
                case SQLITE -> this.initializeSQLiteSchema(connection);
                case MYSQL -> this.initializeMySqlSchema(connection);
                default -> throw new RepositoryException(
                        "Unsupported SQL storage type: " + this.storageProvider.type()
                );
            }

        } catch (final SQLException exception) {
            throw new RepositoryException("Failed to initialize user storage schema", exception);
        }
    }

    private void initializeSQLiteSchema(@NotNull final Connection connection) throws SQLException {
        connection.setAutoCommit(false);

        try (final Statement statement = connection.createStatement()) {
            final int version;

            try (final ResultSet resultSet = statement.executeQuery("PRAGMA user_version")) {
                version = resultSet.next() ? resultSet.getInt(1) : 0;
            }

            if (version > SqlWorldUserRepository.SCHEMA_VERSION) {
                throw new SQLException("Unsupported user storage schema version: " + version);
            }

            statement.executeUpdate(SqlWorldUserRepository.SQLITE_CREATE_USER_TABLE);
            statement.executeUpdate(SqlWorldUserRepository.SQLITE_CREATE_WORLD_TABLE);
            statement.executeUpdate(SqlWorldUserRepository.SQLITE_CREATE_LOCATION_TABLE);

            this.addSkinColumns(statement, "PRAGMA table_info(user)", "name");

            statement.executeUpdate("PRAGMA user_version = " + SqlWorldUserRepository.SCHEMA_VERSION);

            connection.commit();

        } catch (final SQLException | RuntimeException exception) {
            this.rollback(connection, exception);

            throw exception;
        }
    }

    private void initializeMySqlSchema(@NotNull final Connection connection) throws SQLException {
        try (final Statement statement = connection.createStatement()) {
            statement.executeUpdate(SqlWorldUserRepository.MYSQL_CREATE_USER_TABLE);
            statement.executeUpdate(SqlWorldUserRepository.MYSQL_CREATE_WORLD_TABLE);
            statement.executeUpdate(SqlWorldUserRepository.MYSQL_CREATE_LOCATION_TABLE);

            this.addSkinColumns(statement, "SHOW COLUMNS FROM user", "Field");
        }
    }

    private void addSkinColumns(@NotNull final Statement statement, @NotNull final String query, @NotNull final String columnName) throws SQLException {
        final Set<String> columns = new HashSet<>();

        try (final ResultSet resultSet = statement.executeQuery(query)) {
            while (resultSet.next()) {
                columns.add(resultSet.getString(columnName).toLowerCase(Locale.ROOT));
            }
        }

        if (!columns.contains("skin_value")) {
            statement.executeUpdate("ALTER TABLE user ADD COLUMN skin_value TEXT");
        }

        if (!columns.contains("skin_signature")) {
            statement.executeUpdate("ALTER TABLE user ADD COLUMN skin_signature TEXT");
        }
    }

    @Override
    @NotNull
    public CompletableFuture<Optional<WorldUser>> find(@NotNull final UUID uniqueId) {
        return this.submit(() -> {
            try (final Connection connection = this.storageProvider.getConnection();
                 final PreparedStatement statement = connection.prepareStatement(SqlWorldUserRepository.SELECT_USER)) {

                statement.setString(1, uniqueId.toString());

                final WorldUser user;

                try (final ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return Optional.empty();
                    }

                    user = this.multiWorldApi.getUserFactory().create(
                            uniqueId,
                            resultSet.getString("name"),
                            resultSet.getLong("first_login"),
                            resultSet.getLong("last_login")
                    );

                    final String skinValue = resultSet.getString("skin_value");

                    if (skinValue != null) {
                        user.setSkin(new DefaultWorldUserSkin(
                                skinValue,
                                resultSet.getString("skin_signature")
                        ));
                    }
                }

                this.loadLocations(connection, user);

                return Optional.of(user);
            }
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> save(@NotNull final WorldUser user) {
        final UserSnapshot snapshot = new UserSnapshot(user, false);

        return this.submit(() -> {
            this.write(List.of(snapshot), List.of());

            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> saveLocation(@NotNull final UUID uniqueId, @NotNull final WorldUserLocation location) {
        final LocationSnapshot snapshot = new LocationSnapshot(uniqueId, location);

        return this.submit(() -> {
            this.write(List.of(), List.of(snapshot));

            return null;
        });
    }

    @Override
    @NotNull
    public CompletableFuture<Void> saveAll(@NotNull final Collection<? extends WorldUser> users) {
        final List<UserSnapshot> snapshots = users.stream()
                .map(user -> new UserSnapshot(user, true))
                .toList();

        final List<LocationSnapshot> locations = snapshots.stream()
                .flatMap(snapshot -> snapshot.getLocations().stream())
                .toList();

        return this.submit(() -> {
            this.write(snapshots, locations);

            return null;
        });
    }

    private void write(@NotNull final List<UserSnapshot> users, @NotNull final List<LocationSnapshot> locations) throws SQLException {
        if (users.isEmpty() && locations.isEmpty()) {
            return;
        }

        try (final Connection connection = this.storageProvider.getConnection()) {
            connection.setAutoCommit(false);

            try {
                this.writeUsers(connection, users);
                this.writeLocations(connection, locations);

                connection.commit();

            } catch (final SQLException | RuntimeException exception) {
                this.rollback(connection, exception);

                throw exception;
            }
        }
    }

    private void writeUsers(@NotNull final Connection connection, @NotNull final List<UserSnapshot> users) throws SQLException {
        if (users.isEmpty()) {
            return;
        }

        try (final PreparedStatement statement = connection.prepareStatement(this.getSaveUserStatement())) {
            for (final UserSnapshot snapshot : users) {
                statement.setString(1, snapshot.getUniqueId().toString());
                statement.setString(2, snapshot.getName());
                statement.setLong(3, snapshot.getFirstLogin());
                statement.setLong(4, snapshot.getLastLogin());
                statement.setString(5, snapshot.getSkinValue());
                statement.setString(6, snapshot.getSkinSignature());

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    private void writeLocations(@NotNull final Connection connection, @NotNull final List<LocationSnapshot> locations) throws SQLException {
        if (locations.isEmpty()) {
            return;
        }

        final Map<NamespacedKey, Integer> worldIds = new HashMap<>();

        try (final PreparedStatement statement = connection.prepareStatement(this.getSaveLocationStatement())) {
            for (final LocationSnapshot snapshot : locations) {
                Integer worldId = worldIds.get(snapshot.getWorldKey());

                if (worldId == null) {
                    worldId = this.resolveWorldId(connection, snapshot.getWorldKey());

                    worldIds.put(snapshot.getWorldKey(), worldId);
                }

                statement.setString(1, snapshot.getUniqueId().toString());
                statement.setInt(2, worldId);
                statement.setDouble(3, snapshot.getX());
                statement.setDouble(4, snapshot.getY());
                statement.setDouble(5, snapshot.getZ());
                statement.setFloat(6, snapshot.getYaw());
                statement.setFloat(7, snapshot.getPitch());

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    private void loadLocations(@NotNull final Connection connection, @NotNull final WorldUser user) throws SQLException {
        try (final PreparedStatement statement = connection.prepareStatement(SqlWorldUserRepository.SELECT_LOCATIONS)) {
            statement.setString(1, user.getUniqueId().toString());

            try (final ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    final NamespacedKey worldKey = NamespacedKey.fromString(resultSet.getString("world_key"));

                    if (worldKey == null) {
                        continue;
                    }

                    user.setLastLocation(new DefaultWorldUserLocation(
                            worldKey,
                            resultSet.getDouble("x"),
                            resultSet.getDouble("y"),
                            resultSet.getDouble("z"),
                            resultSet.getFloat("yaw"),
                            resultSet.getFloat("pitch")
                    ));
                }
            }
        }
    }

    private int resolveWorldId(@NotNull final Connection connection, @NotNull final NamespacedKey worldKey) throws SQLException {
        try (final PreparedStatement statement = connection.prepareStatement(this.getInsertWorldStatement())) {
            statement.setString(1, worldKey.toString());
            statement.executeUpdate();
        }

        try (final PreparedStatement statement = connection.prepareStatement(SqlWorldUserRepository.SELECT_WORLD)) {
            statement.setString(1, worldKey.toString());

            try (final ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new SQLException("Failed to resolve world id: " + worldKey);
                }

                return resultSet.getInt("id");
            }
        }
    }

    private void rollback(@NotNull final Connection connection, @NotNull final Throwable throwable) {
        try {
            connection.rollback();

        } catch (final SQLException exception) {
            throwable.addSuppressed(exception);
        }
    }

    @NotNull
    private String getSaveUserStatement() {
        return switch (this.storageProvider.type()) {
            case SQLITE -> SqlWorldUserRepository.SQLITE_SAVE_USER;
            case MYSQL -> SqlWorldUserRepository.MYSQL_SAVE_USER;
            default -> throw new RepositoryException("Unsupported SQL storage type: " + this.storageProvider.type());
        };
    }

    @NotNull
    private String getSaveLocationStatement() {
        return switch (this.storageProvider.type()) {
            case SQLITE -> SqlWorldUserRepository.SQLITE_SAVE_LOCATION;
            case MYSQL -> SqlWorldUserRepository.MYSQL_SAVE_LOCATION;
            default -> throw new RepositoryException("Unsupported SQL storage type: " + this.storageProvider.type());
        };
    }

    @NotNull
    private String getInsertWorldStatement() {
        return switch (this.storageProvider.type()) {
            case SQLITE -> SqlWorldUserRepository.SQLITE_INSERT_WORLD;
            case MYSQL -> SqlWorldUserRepository.MYSQL_INSERT_WORLD;
            default -> throw new RepositoryException("Unsupported SQL storage type: " + this.storageProvider.type());
        };
    }

    @NotNull
    private <T> CompletableFuture<T> submit(@NotNull final Callable<T> task) {
        try {
            return CompletableFuture.supplyAsync(() -> {
                try {
                    return task.call();

                } catch (final RepositoryException exception) {
                    throw exception;

                } catch (final Exception exception) {
                    throw new RepositoryException("User storage operation failed", exception);
                }
            }, this.executor);

        } catch (final RejectedExecutionException exception) {
            return CompletableFuture.failedFuture(
                    new RepositoryException("User storage executor is unavailable", exception)
            );
        }
    }

    @Getter(AccessLevel.PRIVATE)
    private static final class UserSnapshot {

        private final UUID uniqueId;
        private final String name;

        private final long firstLogin;
        private final long lastLogin;

        private final String skinValue;
        private final String skinSignature;

        private final List<LocationSnapshot> locations;

        private UserSnapshot(@NotNull final WorldUser user, final boolean withLocations) {
            this.uniqueId = user.getUniqueId();
            this.name = user.getName();

            this.firstLogin = user.getFirstLogin();
            this.lastLogin = user.getLastLogin();

            final WorldUserSkin skin = user.getSkin();

            this.skinValue = (skin == null) ? null : skin.getValue();
            this.skinSignature = (skin == null) ? null : skin.getSignature();

            this.locations = withLocations
                    ? user.getLastLocations().values().stream()
                    .map(location -> new LocationSnapshot(this.uniqueId, location))
                    .toList()
                    : List.of();
        }

    }

    @Getter(AccessLevel.PRIVATE)
    private static final class LocationSnapshot {

        private final UUID uniqueId;
        private final NamespacedKey worldKey;

        private final double x;
        private final double y;
        private final double z;

        private final float yaw;
        private final float pitch;

        private LocationSnapshot(@NotNull final UUID uniqueId, @NotNull final WorldUserLocation location) {
            this.uniqueId = uniqueId;
            this.worldKey = location.getWorldKey();

            this.x = location.getX();
            this.y = location.getY();
            this.z = location.getZ();

            this.yaw = location.getYaw();
            this.pitch = location.getPitch();
        }

    }

}