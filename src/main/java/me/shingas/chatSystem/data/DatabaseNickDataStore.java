package me.shingas.chatSystem.data;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DatabaseNickDataStore implements NickDataStore {

    private final JavaPlugin plugin;
    private final DatabaseManager databaseManager;
    private final String table;
    private boolean closed;

    public DatabaseNickDataStore(JavaPlugin plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;

        FileConfiguration config = plugin.getConfig();
        this.table = validateTableName(
                config.getString("Database.table", "chatsystem_nicknames")
        );

        initializeDatabase();
    }

    private void initializeDatabase() {
        String sql = """
                CREATE TABLE IF NOT EXISTS %s (
                    uuid CHAR(36) NOT NULL PRIMARY KEY,
                    nick_text VARCHAR(255) NOT NULL DEFAULT '',
                    selected_gradient VARCHAR(100) NOT NULL DEFAULT 'none',
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                        ON UPDATE CURRENT_TIMESTAMP
                ) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci
                """.formatted(table);

        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        } catch (SQLException exception) {
            throw databaseException("initialize nickname database", exception);
        }
    }

    private Connection openConnection() throws SQLException {
        return databaseManager.getConnection();
    }

    @Override
    public synchronized void load() {
        // Data is read from MySQL for each request so multiple proxy backends
        // always see the latest nickname and gradient selection.
    }

    @Override
    public synchronized void save() {
        // Writes are persisted immediately by setNickText/setSelectedGradient.
    }

    @Override
    public synchronized String getNickText(UUID uuid) {
        if (closed) {
            return "";
        }

        String sql = "SELECT nick_text FROM " + table + " WHERE uuid = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString("nick_text") : "";
            }
        } catch (SQLException exception) {
            throw databaseException("load nickname for " + uuid, exception);
        }
    }

    @Override
    public synchronized void setNickText(UUID uuid, String text) {
        ensureOpen();

        String sql = """
                INSERT INTO %s (uuid, nick_text, selected_gradient)
                VALUES (?, ?, 'none')
                ON DUPLICATE KEY UPDATE nick_text = VALUES(nick_text)
                """.formatted(table);
        executeUpdate(
                sql,
                uuid,
                text == null ? "" : text,
                "save nickname for " + uuid
        );
    }

    @Override
    public synchronized String getSelectedGradient(UUID uuid) {
        if (closed) {
            return "none";
        }

        String sql = "SELECT selected_gradient FROM " + table + " WHERE uuid = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString("selected_gradient") : "none";
            }
        } catch (SQLException exception) {
            throw databaseException("load gradient for " + uuid, exception);
        }
    }

    @Override
    public synchronized void setSelectedGradient(UUID uuid, String gradientId) {
        ensureOpen();

        String sql = """
                INSERT INTO %s (uuid, nick_text, selected_gradient)
                VALUES (?, '', ?)
                ON DUPLICATE KEY UPDATE selected_gradient = VALUES(selected_gradient)
                """.formatted(table);
        executeUpdate(
                sql,
                uuid,
                gradientId == null || gradientId.isBlank() ? "none" : gradientId,
                "save gradient for " + uuid
        );
    }

    @Override
    public synchronized void resetNickData(UUID uuid) {
        ensureOpen();
        upsert(uuid, "", "none");
    }

    @Override
    public synchronized Map<UUID, NickEntry> getEntries() {
        Map<UUID, NickEntry> result = new HashMap<>();
        if (closed) {
            return result;
        }

        String sql = "SELECT uuid, nick_text, selected_gradient FROM " + table;

        try (Connection connection = openConnection();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                try {
                    result.put(
                            UUID.fromString(rows.getString("uuid")),
                            new NickEntry(
                                    rows.getString("nick_text"),
                                    rows.getString("selected_gradient")
                            )
                    );
                } catch (IllegalArgumentException exception) {
                    plugin.getLogger().warning(
                            "Invalid UUID in nickname database: " + rows.getString("uuid")
                    );
                }
            }
        } catch (SQLException exception) {
            throw databaseException("load nickname entries", exception);
        }

        return result;
    }

    @Override
    public synchronized void close() {
        closed = true;
    }

    private void upsert(UUID uuid, String nickText, String selectedGradient) {
        String sql = """
                INSERT INTO %s (uuid, nick_text, selected_gradient)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    nick_text = VALUES(nick_text),
                    selected_gradient = VALUES(selected_gradient)
                """.formatted(table);

        executeUpdate(
                sql,
                uuid,
                nickText == null ? "" : nickText,
                selectedGradient == null || selectedGradient.isBlank()
                        ? "none"
                        : selectedGradient,
                "save nickname data for " + uuid
        );
    }

    private void executeUpdate(
            String sql,
            UUID uuid,
            String value,
            String action
    ) {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            statement.setString(2, value);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw databaseException(action, exception);
        }
    }

    private void executeUpdate(
            String sql,
            UUID uuid,
            String firstValue,
            String secondValue,
            String action
    ) {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            statement.setString(2, firstValue);
            statement.setString(3, secondValue);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw databaseException(action, exception);
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Nickname data store is closed.");
        }
    }

    private IllegalStateException databaseException(String action, SQLException cause) {
        plugin.getLogger().severe("Failed to " + action + ": " + cause.getMessage());
        return new IllegalStateException("Could not " + action + ".", cause);
    }

    private String validateTableName(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException(
                    "Database.table must contain only letters, numbers, and underscores."
            );
        }
        return value;
    }
}