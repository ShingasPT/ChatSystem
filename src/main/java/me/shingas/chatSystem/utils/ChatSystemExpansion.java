package me.shingas.chatSystem.utils;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.shingas.chatSystem.data.GradientData;
import me.shingas.chatSystem.managers.GradientsManager;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import me.shingas.chatSystem.managers.NickDataManager;
import me.shingas.chatSystem.commands.NickCMD;

public class ChatSystemExpansion extends PlaceholderExpansion {

    private final NickDataManager nickDataManager;
    private final GradientsManager gradientsManager;
    private final String identifier;

    public ChatSystemExpansion(
            NickDataManager nickDataManager,
            GradientsManager gradientsManager,
            String identifier
    ) {
        this.nickDataManager = nickDataManager;
        this.gradientsManager = gradientsManager;
        this.identifier = identifier;
    }

    @Override
    public @NotNull String getIdentifier() {
        return identifier;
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
                nick = player.getName();
            }

            return applySelectedPreset(player, nick);
        }

        if (params.equalsIgnoreCase("gradient")
                || params.equalsIgnoreCase("preset_gradient")) {
            return nickDataManager.getSelectedGradient(player.getUniqueId());
        }

        return null;
    }

    private String applySelectedPreset(Player player, String nick) {
        String selected = nickDataManager.getSelectedGradient(
                player.getUniqueId()
        );

        if (selected == null || selected.equalsIgnoreCase("none")) {
            return nick;
        }

        GradientData gradient = gradientsManager.getGradientById(selected);
        if (gradient == null
                || !gradientsManager.hasGradientPermission(player, gradient)) {
            return nick;
        }

        return "<gradient:"
                + gradient.gradientStart()
                + ":"
                + gradient.gradientEnd()
                + ">"
                + stripColorAndGradientTags(nick)
                + "</gradient>";
    }

    private String stripColorAndGradientTags(String input) {
        String result = input.replaceAll("(?i)</?gradient(?::[^>]*)?>", "");
        result = result.replaceAll("(?i)</?#[0-9a-f]{6}>", "");

        for (String color : NickCMD.VALID_COLORS) {
            result = result.replaceAll("(?i)</?" + color + ">", "");
        }

        return result;
    }
}
