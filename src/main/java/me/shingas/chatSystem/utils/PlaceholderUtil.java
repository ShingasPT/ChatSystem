package me.shingas.chatSystem.utils;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class PlaceholderUtil {

    private PlaceholderUtil() {}

    public static boolean isPapiAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
    }

    /** Parse placeholders for a Player (best when you have an online player). */
    public static String parse(Player player, String text) {
        if (text == null) return null;
        if (!isPapiAvailable()) return text;
        if (player == null) return text;
        return PlaceholderAPI.setPlaceholders(player, text);
    }

    /** Parse placeholders for an OfflinePlayer (works for offline-aware placeholders). */
    public static String parse(OfflinePlayer player, String text) {
        if (text == null) return null;
        if (!isPapiAvailable()) return text;
        if (player == null) return text;
        return PlaceholderAPI.setPlaceholders(player, text);
    }

    /** Convenience for lists (e.g., lore). */
    public static List<String> parse(OfflinePlayer player, List<String> lines) {
        if (lines == null) return null;
        if (!isPapiAvailable() || player == null) return lines;

        List<String> out = new ArrayList<>(lines.size());
        for (String line : lines) out.add(PlaceholderAPI.setPlaceholders(player, line));
        return out;
    }
}
