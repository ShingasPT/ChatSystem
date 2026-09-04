package me.shingas.chatSystem.utils;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import me.shingas.chatSystem.managers.NickDataManager;

public class ChatSystemExpansion extends PlaceholderExpansion {

    private final NickDataManager nickDataManager;

    public ChatSystemExpansion(NickDataManager nickDataManager) {
        this.nickDataManager = nickDataManager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "chatsystem";
    }

    @Override
    public @NotNull String getAuthor() {
        return "shingas";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0";
    }

    @Override
    public boolean persist() {
        return true; // This is required or else PlaceholderAPI will unregister the Expansion on reload
    }

    @Override
    public String onPlaceholderRequest(Player player, String params) {
        if (player == null) return "";

        if (params.equalsIgnoreCase("nick")) {
            String nick = nickDataManager.getNickText(player.getUniqueId());

            if (nick == null || nick.isBlank()) {
                return player.getName();
            }

            return nick;
        }

        if (params.equalsIgnoreCase("gradient")
                || params.equalsIgnoreCase("preset_gradient")) {
            return nickDataManager.getSelectedGradient(player.getUniqueId());
        }

        return null;
    }
}
