package me.shingas.chatSystem.managers;

import me.shingas.chatSystem.data.DatabaseManager;
import me.shingas.chatSystem.data.DatabaseNickDataStore;
import me.shingas.chatSystem.data.JsonNickDataStore;
import me.shingas.chatSystem.data.NickDataStore;
import me.shingas.chatSystem.data.NickEntry;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NickDataManager {

    public enum Mode {
        DATABASE,
        JSON,
        BOTH;

        public static Mode parse(String value) {
            try {
                return Mode.valueOf(value.trim().toUpperCase());
            } catch (IllegalArgumentException | NullPointerException exception) {
                return BOTH;
            }
        }
    }

    private final JavaPlugin plugin;
    private final Mode mode;
    private final NickDataStore databaseStore;
    private final NickDataStore jsonStore;
    private boolean databaseFailed;
    private boolean closed;

    public NickDataManager(JavaPlugin plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.mode = Mode.parse(plugin.getConfig().getString("storage.method", "BOTH"));

        NickDataStore database = null;
        if (mode != Mode.JSON) {
            try {
                database = new DatabaseNickDataStore(plugin, databaseManager);
            } catch (RuntimeException exception) {
                if (mode == Mode.DATABASE) {
                    throw exception;
                }
                databaseFailed = true;
                plugin.getLogger().severe(
                        "Could not initialize the nickname database: " + exception.getMessage());
                plugin.getLogger().severe(
                        "Using the local JSON backup. Restart the server once the database is available.");
            }
        }
        this.databaseStore = database;
        this.jsonStore = new JsonNickDataStore(plugin);

        load();
    }

    public synchronized void load() {
        if (closed) {
            return;
        }

        if (databaseStore != null) {
            databaseStore.load();
        }
        if (mode != Mode.DATABASE) {
            jsonStore.load();
        }
    }

    public synchronized void save() {
        if (closed) {
            return;
        }

        if (databaseStore != null) {
            databaseStore.save();
        }
        if (mode != Mode.DATABASE) {
            jsonStore.save();
        }
    }

    public synchronized String getNickText(UUID uuid) {
        if (closed) {
            return "";
        }

        switch (mode) {
            case DATABASE -> {
                return databaseStore.getNickText(uuid);
            }
            case JSON -> {
                return jsonStore.getNickText(uuid);
            }
            default -> {
                if (databaseStore == null) {
                    return jsonStore.getNickText(uuid);
                }
                try {
                    String text = databaseStore.getNickText(uuid);
                    databaseFailed = false;
                    if (text != null && !text.isBlank()) {
                        return text;
                    }
                    return jsonStore.getNickText(uuid);
                } catch (RuntimeException exception) {
                    markDatabaseFailed(exception, "read nickname for " + uuid);
                    return jsonStore.getNickText(uuid);
                }
            }
        }
    }

    public synchronized void setNickText(UUID uuid, String text) {
        ensureOpen();

        switch (mode) {
            case DATABASE -> databaseStore.setNickText(uuid, text);
            case JSON -> jsonStore.setNickText(uuid, text);
            default -> {
                writeToDatabase(() -> databaseStore.setNickText(uuid, text));
                writeToJson(() -> jsonStore.setNickText(uuid, text));
            }
        }
    }

    public synchronized String getSelectedGradient(UUID uuid) {
        if (closed) {
            return "none";
        }

        switch (mode) {
            case DATABASE -> {
                return databaseStore.getSelectedGradient(uuid);
            }
            case JSON -> {
                return jsonStore.getSelectedGradient(uuid);
            }
            default -> {
                if (databaseStore == null) {
                    return jsonStore.getSelectedGradient(uuid);
                }
                try {
                    String value = databaseStore.getSelectedGradient(uuid);
                    databaseFailed = false;
                    if (!"none".equalsIgnoreCase(value)) {
                        return value;
                    }
                    return jsonStore.getSelectedGradient(uuid);
                } catch (RuntimeException exception) {
                    markDatabaseFailed(exception, "read gradient for " + uuid);
                    return jsonStore.getSelectedGradient(uuid);
                }
            }
        }
    }

    public synchronized void setSelectedGradient(UUID uuid, String gradientId) {
        ensureOpen();

        switch (mode) {
            case DATABASE -> databaseStore.setSelectedGradient(uuid, gradientId);
            case JSON -> jsonStore.setSelectedGradient(uuid, gradientId);
            default -> {
                writeToDatabase(() -> databaseStore.setSelectedGradient(uuid, gradientId));
                writeToJson(() -> jsonStore.setSelectedGradient(uuid, gradientId));
            }
        }
    }

    public synchronized void resetNickData(UUID uuid) {
        ensureOpen();

        switch (mode) {
            case DATABASE -> databaseStore.resetNickData(uuid);
            case JSON -> jsonStore.resetNickData(uuid);
            default -> {
                writeToDatabase(() -> databaseStore.resetNickData(uuid));
                writeToJson(() -> jsonStore.resetNickData(uuid));
            }
        }
    }

    public synchronized Map<UUID, NickEntry> getEntries() {
        if (closed) {
            return new HashMap<>();
        }

        switch (mode) {
            case DATABASE -> {
                return databaseStore.getEntries();
            }
            case JSON -> {
                return jsonStore.getEntries();
            }
            default -> {
                Map<UUID, NickEntry> merged = new HashMap<>(jsonStore.getEntries());
                if (databaseStore != null) {
                    try {
                        merged.putAll(databaseStore.getEntries());
                    } catch (RuntimeException exception) {
                        markDatabaseFailed(exception, "load nickname entries");
                    }
                }
                return merged;
            }
        }
    }

    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;

        if (databaseStore != null) {
            databaseStore.close();
        }
        jsonStore.close();
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Nickname data manager is closed.");
        }
    }

    private void writeToDatabase(Runnable task) {
        if (databaseStore == null) {
            return;
        }
        try {
            task.run();
            databaseFailed = false;
        } catch (RuntimeException exception) {
            markDatabaseFailed(exception, null);
        }
    }

    private void writeToJson(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException exception) {
            plugin.getLogger().severe(
                    "Could not save the JSON backup: " + exception.getMessage());
        }
    }

    private void markDatabaseFailed(RuntimeException exception, String action) {
        if (databaseFailed) {
            return;
        }
        databaseFailed = true;
        plugin.getLogger().severe(
                "Database unavailable"
                        + (action == null ? "" : " (" + action + ")")
                        + ": " + exception.getMessage());
        plugin.getLogger().severe(
                "Using the local JSON backup until the database is available.");
    }
}