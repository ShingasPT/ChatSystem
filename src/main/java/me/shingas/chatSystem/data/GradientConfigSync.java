package me.shingas.chatSystem.data;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class GradientConfigSync {

    public enum Mode {
        PUBLISH,
        CONSUME,
        DISABLED
    }

    private final JavaPlugin plugin;
    private final Mode mode;
    private final DatabaseManager databaseManager;
    private final String table;
    private final java.io.File file;

    public GradientConfigSync(
            JavaPlugin plugin,
            String fileName,
            DatabaseManager databaseManager
    ) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        FileConfiguration config = plugin.getConfig();

        this.mode = parseMode(config.getString("Database.gradientSync.mode", "disabled"));
        this.table = validateTableName(
                config.getString("Database.gradientSync.table", "chatsystem_gradients")
        );
        this.file = new java.io.File(plugin.getDataFolder(), fileName);

        if (mode != Mode.DISABLED) {
            initializeDatabase();
        }
    }

    public Mode getMode() {
        return mode;
    }

    public void sync() {
        if (mode == Mode.DISABLED) {
            return;
        }

        try {
            if (mode == Mode.PUBLISH) {
                publish();
            } else {
                consume();
            }
        } catch (IOException | SQLException exception) {
            plugin.getLogger().warning(
                    "Could not sync " + file.getName() + ": " + exception.getMessage()
            );
        }
    }

    private void initializeDatabase() {
        String sql = """
                CREATE TABLE IF NOT EXISTS %s (
                    config_name VARCHAR(100) NOT NULL PRIMARY KEY,
                    config_hash CHAR(64) NOT NULL,
                    config_content LONGTEXT NOT NULL,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                        ON UPDATE CURRENT_TIMESTAMP
                ) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci
                """.formatted(table);

        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw databaseException("initialize gradient config database", exception);
        }
    }

    private void publish() throws IOException, SQLException {
        String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        String hash = hash(content);

        String sql = """
                INSERT INTO %s (config_name, config_hash, config_content)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    config_hash = VALUES(config_hash),
                    config_content = VALUES(config_content)
                """.formatted(table);

        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, file.getName());
            statement.setString(2, hash);
            statement.setString(3, content);
            statement.executeUpdate();
        }
    }

    private void consume() throws IOException, SQLException {
        String sql = "SELECT config_hash, config_content FROM " + table
                + " WHERE config_name = ?";

        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, file.getName());

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return;
                }

                String remoteHash = result.getString("config_hash");
                String localHash = hash(Files.readString(file.toPath(), StandardCharsets.UTF_8));

                if (!remoteHash.equals(localHash)) {
                    Files.writeString(
                            file.toPath(),
                            result.getString("config_content"),
                            StandardCharsets.UTF_8
                    );
                }
            }
        }
    }

    private String hash(String content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(64);
            for (byte value : digest) {
                result.append("%02x".formatted(value));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }

    private Mode parseMode(String value) {
        try {
            return Mode.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException exception) {
            plugin.getLogger().warning(
                    "Invalid Database.gradientSync.mode '" + value
                            + "'. Using disabled."
            );
            return Mode.DISABLED;
        }
    }

    private String validateTableName(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException(
                    "Database.gradientSync.table must contain only letters, numbers, and underscores."
            );
        }
        return value;
    }

    private IllegalStateException databaseException(String action, SQLException cause) {
        plugin.getLogger().severe("Failed to " + action + ": " + cause.getMessage());
        return new IllegalStateException("Could not " + action + ".", cause);
    }
}
