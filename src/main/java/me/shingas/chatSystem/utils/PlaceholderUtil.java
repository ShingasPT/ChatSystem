package me.shingas.chatSystem.utils;

import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class PlaceholderUtil {

    // We keep a cheap “is PAPI available?” check.
    // Using Supplier lets you pass plugin::isPapiEnabled if you already track it.
    private static Supplier<Boolean> papiAvailable = () ->
            Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");

    private PlaceholderUtil() {}

    /** Optional: call once in onEnable() to use your plugin's cached flag. */
    public static void init(Plugin plugin, Supplier<Boolean> availabilitySupplier) {
        papiAvailable = availabilitySupplier != null ? availabilitySupplier : papiAvailable;
    }

    /** Parse placeholders for a Player (best when you have an online player). */
    public static String parse(Player player, String text) {
        if (text == null) return null;
        if (!papiAvailable.get()) return text;
        if (player == null) return text;
        return PlaceholderAPI.setPlaceholders(player, text);
    }

    /** Parse placeholders for an OfflinePlayer (works for offline-aware placeholders). */
    public static String parse(OfflinePlayer player, String text) {
        if (text == null) return null;
        if (!papiAvailable.get()) return text;
        if (player == null) return text;
        return PlaceholderAPI.setPlaceholders(player, text);
    }

    /** Convenience for lists (e.g., lore). */
    public static List<String> parse(OfflinePlayer player, List<String> lines) {
        if (lines == null) return null;
        if (!papiAvailable.get() || player == null) return lines;

        List<String> out = new ArrayList<>(lines.size());
        for (String line : lines) out.add(PlaceholderAPI.setPlaceholders(player, line));
        return out;
    }

    public static boolean isVanished(Player player) {
        String result = PlaceholderAPI.setPlaceholders(
                player,
                "%simplevanish_is-vanished%"
        );

        return Boolean.parseBoolean(result);
    }
}