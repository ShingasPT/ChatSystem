package me.shingas.chatSystem.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

public class JsonNickDataStore implements NickDataStore {

    private static final String DEFAULT_FILE_NAME = "nickdata.json";

    private final JavaPlugin plugin;
    private final String fileName;
    private final java.io.File file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Guards {@link #entries} only. Disk writes are performed outside the
     * lock so that chat lookups are never blocked by I/O.
     */
    private final ReentrantLock lock = new ReentrantLock();

    private final Map<String, NickEntry> entries = new HashMap<>();

    /**
     * Signals that a write is pending (or in flight and superseded by a newer
     * one). Read under {@link #lock}.
     */
    private boolean dirty;
    private boolean writing;
    private boolean closed;

    public JsonNickDataStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.fileName = resolveFileName(
                plugin.getConfig().getString("storage.json-file", DEFAULT_FILE_NAME)
        );
        this.file = new java.io.File(plugin.getDataFolder(), fileName);
    }

    private String resolveFileName(String configured) {
        String value = configured == null || configured.isBlank()
                ? DEFAULT_FILE_NAME
                : configured.trim().replace('\\', '/');

        java.io.File dataFolder = plugin.getDataFolder();
        java.io.File resolved = new java.io.File(dataFolder, value);

        try {
            if (!resolved.getCanonicalFile()
                    .toPath()
                    .startsWith(dataFolder.getCanonicalFile().toPath())) {
                plugin.getLogger().severe(
                        "storage.json-file '" + value + "' resolves outside the plugin folder. Falling back to "
                                + DEFAULT_FILE_NAME + ".");
                return DEFAULT_FILE_NAME;
            }
        } catch (IOException exception) {
            plugin.getLogger().warning(
                    "Could not validate storage.json-file '" + value + "': " + exception.getMessage());
        }

        return value;
    }

    @Override
    public void load() {
        if (!file.exists()) {
            return;
        }

        Map<String, NickEntry> loaded;

        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            Type type = new TypeToken<Map<String, NickEntry>>() {}.getType();
            loaded = gson.fromJson(reader, type);
        } catch (IOException | RuntimeException exception) {
            quarantineCorruptFile(exception);
            return;
        }

        lock.lock();
        try {
            entries.clear();
            if (loaded != null) {
                entries.putAll(loaded);
            }
            dirty = false;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void save() {
        flush();
    }

    @Override
    public String getNickText(UUID uuid) {
        lock.lock();
        try {
            if (closed) {
                return "";
            }

            NickEntry entry = entries.get(uuid.toString());
            return entry == null ? "" : entry.getNickText();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void setNickText(UUID uuid, String text) {
        String value = text == null ? "" : text;

        lock.lock();
        try {
            ensureOpen();
            NickEntry entry = entry(uuid);
            if (value.equals(entry.getNickText())) {
                return;
            }
            entry.setNickText(value);
            markDirty();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public String getSelectedGradient(UUID uuid) {
        lock.lock();
        try {
            if (closed) {
                return "none";
            }

            NickEntry entry = entries.get(uuid.toString());
            return entry == null ? "none" : entry.getSelectedGradient();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void setSelectedGradient(UUID uuid, String gradientId) {
        String value = gradientId == null || gradientId.isBlank() ? "none" : gradientId;

        lock.lock();
        try {
            ensureOpen();
            NickEntry entry = entry(uuid);
            if (value.equalsIgnoreCase(entry.getSelectedGradient())) {
                return;
            }
            entry.setSelectedGradient(value);
            markDirty();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void resetNickData(UUID uuid) {
        lock.lock();
        try {
            ensureOpen();
            NickEntry entry = entry(uuid);
            if (entry.getNickText().isEmpty()
                    && "none".equalsIgnoreCase(entry.getSelectedGradient())) {
                return;
            }
            entry.setNickText("");
            entry.setSelectedGradient("none");
            markDirty();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public Map<UUID, NickEntry> getEntries() {
        Map<UUID, NickEntry> result = new HashMap<>();

        lock.lock();
        try {
            if (closed) {
                return result;
            }

            for (Map.Entry<String, NickEntry> entry : entries.entrySet()) {
                try {
                    result.put(UUID.fromString(entry.getKey()), copyOf(entry.getValue()));
                } catch (IllegalArgumentException exception) {
                    plugin.getLogger().warning(
                            "Invalid UUID in " + fileName + ": " + entry.getKey());
                }
            }
        } finally {
            lock.unlock();
        }

        return result;
    }

    @Override
    public void close() {
        flush();

        lock.lock();
        try {
            closed = true;
        } finally {
            lock.unlock();
        }
    }

    // ==================================================
    // Write path
    // ==================================================

    /**
     * Must be called while holding {@link #lock}.
     */
    private void markDirty() {
        dirty = true;
    }

    /**
     * Runs at most one write at a time. Callers that supersede an in-flight
     * write simply set {@code dirty} again; the running writer picks it up
     * and loops once more, so writes coalesce instead of queueing up.
     */
    private void flush() {
        lock.lock();
        try {
            if (closed || !dirty) {
                return;
            }

            if (writing) {
                return;
            }

            writing = true;
        } finally {
            lock.unlock();
        }

        try {
            while (true) {
                Map<String, NickEntry> snapshot;

                lock.lock();
                try {
                    if (!dirty) {
                        break;
                    }
                    dirty = false;
                    snapshot = copyOfEntries();
                } finally {
                    lock.unlock();
                }

                if (!writeToDisk(snapshot)) {
                    // Re-arm so the next mutation or shutdown retries instead
                    // of silently losing the change.
                    lock.lock();
                    try {
                        dirty = true;
                    } finally {
                        lock.unlock();
                    }
                    break;
                }
            }
        } finally {
            lock.lock();
            try {
                writing = false;
            } finally {
                lock.unlock();
            }
        }
    }

    private Map<String, NickEntry> copyOfEntries() {
        Map<String, NickEntry> snapshot = new HashMap<>(entries.size() * 2);

        for (Map.Entry<String, NickEntry> entry : entries.entrySet()) {
            snapshot.put(entry.getKey(), copyOf(entry.getValue()));
        }

        return snapshot;
    }

    private NickEntry copyOf(NickEntry entry) {
        return entry == null ? null : new NickEntry(entry.getNickText(), entry.getSelectedGradient());
    }

    private boolean writeToDisk(Map<String, NickEntry> snapshot) {
        try {
            java.io.File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                plugin.getLogger().severe(
                        "Could not create folder " + parent.getPath() + " for " + fileName);
                return false;
            }

            java.io.File temp = new java.io.File(parent, file.getName() + ".tmp");

            try (Writer writer = Files.newBufferedWriter(temp.toPath(), StandardCharsets.UTF_8)) {
                gson.toJson(snapshot, writer);
            }

            move(temp, file);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe(
                    "Could not save " + fileName + ": " + exception.getMessage());
            return false;
        }
    }

    private void move(java.io.File from, java.io.File to) throws IOException {
        try {
            Files.move(
                    from.toPath(),
                    to.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * A parse failure must never destroy the existing file, otherwise the
     * next write would replace real data with an empty map. The unreadable
     * file is preserved alongside it and the store starts empty.
     */
    private void quarantineCorruptFile(Exception cause) {
        String backupName = file.getName() + ".corrupt-" + System.currentTimeMillis();

        try {
            Files.move(file.toPath(), new java.io.File(file.getParentFile(), backupName).toPath());
            plugin.getLogger().severe(
                    "Could not parse " + fileName + " (" + cause.getMessage() + ").");
            plugin.getLogger().severe(
                    "The unreadable file was kept as " + backupName
                            + " and nickname storage started empty.");
        } catch (IOException exception) {
            plugin.getLogger().severe(
                    "Could not parse " + fileName + " (" + cause.getMessage() + ").");
            plugin.getLogger().severe(
                    "The file could not be moved aside and will be overwritten on the next save.");
        }
    }

    private NickEntry entry(UUID uuid) {
        String key = uuid.toString();
        NickEntry entry = entries.get(key);
        if (entry == null) {
            entry = new NickEntry();
            entries.put(key, entry);
        }
        return entry;
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Nickname JSON storage is closed.");
        }
    }
}