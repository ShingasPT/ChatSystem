package me.shingas.chatSystem.data;

import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseManager implements AutoCloseable {

    private final String jdbcUrl;
    private final String username;
    private final String password;
    private final int maximumPoolSize;
    private final int minimumIdle;
    private final long connectionTimeout;
    private final long idleTimeout;
    private final long maxLifetime;

    private HikariDataSource dataSource;
    private boolean closed;

    public DatabaseManager(JavaPlugin plugin) {
        FileConfiguration config = plugin.getConfig();
        String host = config.getString("Database.host", "localhost");
        int port = config.getInt("Database.port", 3306);
        String database = config.getString("Database.name", "minecraft");
        username = config.getString("Database.username", "root");
        password = config.getString("Database.password", "");

        jdbcUrl = "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=false&allowPublicKeyRetrieval=true"
                + "&serverTimezone=UTC&characterEncoding=UTF-8";
        maximumPoolSize = config.getInt("Database.pool.maximumSize", 5);
        minimumIdle = config.getInt("Database.pool.minimumIdle", 1);
        connectionTimeout = config.getLong("Database.pool.connectionTimeout", 5000L);
        idleTimeout = config.getLong("Database.pool.idleTimeout", 600000L);
        maxLifetime = config.getLong("Database.pool.maxLifetime", 1800000L);
    }

    public synchronized Connection getConnection() throws SQLException {
        if (closed) {
            throw new SQLException("Database connection pool is closed.");
        }
        if (dataSource == null) {
            dataSource = createDataSource();
        }
        return dataSource.getConnection();
    }

    private HikariDataSource createDataSource() {
        HikariDataSource dataSource = new HikariDataSource();

        dataSource.setJdbcUrl(jdbcUrl);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setPoolName("ChatSystem-MySQL");
        dataSource.setMaximumPoolSize(maximumPoolSize);
        dataSource.setMinimumIdle(minimumIdle);
        dataSource.setConnectionTimeout(connectionTimeout);
        dataSource.setIdleTimeout(idleTimeout);
        dataSource.setMaxLifetime(maxLifetime);

        return dataSource;
    }

    @Override
    public synchronized void close() {
        if (!closed) {
            closed = true;
            if (dataSource != null) {
                dataSource.close();
            }
        }
    }
}