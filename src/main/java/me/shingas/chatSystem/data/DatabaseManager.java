package me.shingas.chatSystem.data;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseManager implements AutoCloseable {

    private final HikariDataSource dataSource;
    private boolean closed;

    public DatabaseManager(JavaPlugin plugin) {
        FileConfiguration config = plugin.getConfig();
        String host = config.getString("Database.host", "localhost");
        int port = config.getInt("Database.port", 3306);
        String database = config.getString("Database.name", "minecraft");
        String username = config.getString("Database.username", "root");
        String password = config.getString("Database.password", "");

        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(
                "jdbc:mysql://" + host + ":" + port + "/" + database
                        + "?useSSL=false&allowPublicKeyRetrieval=true"
                        + "&serverTimezone=UTC&characterEncoding=UTF-8"
        );
        hikari.setUsername(username);
        hikari.setPassword(password);
        hikari.setPoolName("ChatSystem-MySQL");
        hikari.setMaximumPoolSize(config.getInt("Database.pool.maximumSize", 5));
        hikari.setMinimumIdle(config.getInt("Database.pool.minimumIdle", 1));
        hikari.setConnectionTimeout(config.getLong("Database.pool.connectionTimeout", 5000L));
        hikari.setIdleTimeout(config.getLong("Database.pool.idleTimeout", 600000L));
        hikari.setMaxLifetime(config.getLong("Database.pool.maxLifetime", 1800000L));

        dataSource = new HikariDataSource(hikari);
    }

    public synchronized Connection getConnection() throws SQLException {
        if (closed) {
            throw new SQLException("Database connection pool is closed.");
        }
        return dataSource.getConnection();
    }

    @Override
    public synchronized void close() {
        if (!closed) {
            closed = true;
            dataSource.close();
        }
    }
}
