package me.shingas.chatSystem.data;

import java.util.Map;
import java.util.UUID;

public interface NickDataStore {

    void load();

    void save();

    String getNickText(UUID uuid);

    void setNickText(UUID uuid, String text);

    String getSelectedGradient(UUID uuid);

    void setSelectedGradient(UUID uuid, String gradientId);

    void resetNickData(UUID uuid);

    Map<UUID, NickEntry> getEntries();

    void close();
}