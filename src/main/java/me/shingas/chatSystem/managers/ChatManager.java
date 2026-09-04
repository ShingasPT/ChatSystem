package me.shingas.chatSystem.managers;

import io.papermc.paper.event.player.AsyncChatEvent;
import me.shingas.chatSystem.utils.Perms;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import me.shingas.chatSystem.commands.ChatCMD;
import me.shingas.chatSystem.commands.NickCMD;
import me.shingas.chatSystem.data.GradientData;
import me.shingas.chatSystem.data.ChatPerm;
import me.shingas.chatSystem.utils.MM;
import me.shingas.chatSystem.utils.PlaceholderUtil;
import me.shingas.chatSystem.utils.Placeholders;

import java.util.Optional;
import java.util.Set;

public class ChatManager implements Listener {

    private static final Set<String> NEUTRAL_PREFIX_COLORS = Set.of(
            "#000000",
            "#555555",
            "#aaaaaa",
            "#ffffff"
    );

    private final GradientsManager gradientsManager;
    private final NickDataManager nickDataManager;
    private final FileConfiguration config;

    public ChatManager(
            GradientsManager gradientsManager,
            NickDataManager nickDataManager,
            FileConfiguration config
    ) {
        this.gradientsManager = gradientsManager;
        this.nickDataManager = nickDataManager;
        this.config = config;
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();

        // --------------------------------------------------
        // CHAT TOGGLE
        // --------------------------------------------------

        if (!ChatCMD.isChatOn() && !Perms.has(player, ChatPerm.CHAT_BYPASS)) {
            String prefix = config.getString("Prefix");
            String msg = config.getString("Chat.disabledMessage");

            player.sendMessage(
                MM.mm(
                    msg,
                    Placeholders.p("prefix", prefix)
                )
            );

            event.setCancelled(true);
            return;
        }

        // --------------------------------------------------
        // MESSAGE
        // --------------------------------------------------

        String rawMessage = PlainTextComponentSerializer
                .plainText()
                .serialize(event.message());

        // --------------------------------------------------
        // PREFIX / SUFFIX
        // --------------------------------------------------

        String prefixRaw = PlaceholderUtil.parse(
                player,
                "%luckperms_prefix%"
        );

        String suffixRaw = PlaceholderUtil.parse(
                player,
                "%luckperms_suffix%"
        );

        if (prefixRaw == null) {
            prefixRaw = "";
        }

        if (suffixRaw == null) {
            suffixRaw = "";
        }

        String prefix = MM.convertLegacy(prefixRaw);
        String suffix = MM.convertLegacy(suffixRaw);

        // --------------------------------------------------
        // NAME / MESSAGE
        // --------------------------------------------------

        String renderedName = renderName(player, prefixRaw);
        String renderedMessage = renderMessage(player, rawMessage);

        // Prepend <reset> so prefix/suffix colors cannot
        // leak into the actual chat message.
        String full =
                (prefix.isBlank() ? "" : prefix)
                        + renderedName
                        + (suffix.isBlank() ? "" : suffix)
                        + " <dark_gray>»</dark_gray> <reset>"
                        + renderedMessage;

        Component finalMessage = MM.mm(full);

        event.renderer(
                (source, sourceDisplayName, message, viewer) -> finalMessage
        );
    }

    // ==================================================
    // NAME RENDERING
    // ==================================================

    private String renderName(Player player, String rawPrefix) {

        // --------------------------------------------------
        // Base name: nickname or Minecraft username
        // --------------------------------------------------

        String baseName = nickDataManager.getNickText(
                player.getUniqueId()
        );

        if (baseName == null || baseName.isBlank()) {
            baseName = player.getName();
        }

        // --------------------------------------------------
        // Check selected preset gradient FIRST
        //
        // Preset gradients override:
        // - Nickname colors
        // - Nickname gradients
        // - Prefix colors
        // --------------------------------------------------

        String gradientValue = nickDataManager.getSelectedGradient(
                player.getUniqueId()
        );

        if (gradientValue != null
                && !gradientValue.equalsIgnoreCase("none")) {

            GradientData gradient =
                    gradientsManager.getGradientById(gradientValue);

            if (gradient != null
                    && hasGradientPermission(player, gradient)) {

                // Remove any manual color/gradient styling from
                // the nickname so the selected preset ALWAYS wins.
                String cleanName = stripColorAndGradientTags(baseName);

                return "<gradient:"
                        + gradient.gradientStart()
                        + ":"
                        + gradient.gradientEnd()
                        + ">"
                        + cleanName
                        + "</gradient>";
            }
        }

        // --------------------------------------------------
        // No selected preset gradient
        //
        // Now allow normal /nick formatting and colors.
        // --------------------------------------------------

        baseName = sanitizePlayerInput(player, baseName);

        // --------------------------------------------------
        // LuckPerms prefix color fallback
        // --------------------------------------------------

        String prefixColor = extractBestPrefixColor(rawPrefix);

        if (prefixColor != null) {
            return "<"
                    + prefixColor
                    + ">"
                    + baseName
                    + "</"
                    + prefixColor
                    + ">";
        }

        // --------------------------------------------------
        // Default white
        // --------------------------------------------------

        return "<white>"
                + baseName
                + "</white>";
    }

    // ==================================================
    // CHAT MESSAGE RENDERING
    // ==================================================

    private String renderMessage(Player player, String rawMessage) {

        if (rawMessage == null || rawMessage.isBlank()) {
            return "";
        }

        // --------------------------------------------------
        // ADMIN CHAT
        // --------------------------------------------------

        if (Perms.has(player, ChatPerm.ADMIN)) {

            String gradientValue =
                    nickDataManager.getSelectedGradient(
                            player.getUniqueId()
                    );

            // If the player has a selected preset gradient,
            // apply it to their chat message too.
            if (gradientValue != null
                    && !gradientValue.equalsIgnoreCase("none")) {

                GradientData gradient =
                        gradientsManager.getGradientById(
                                gradientValue
                        );

                if (gradient != null
                        && hasGradientPermission(player, gradient)) {

                    return "<gradient:"
                            + gradient.gradientStart()
                            + ":"
                            + gradient.gradientEnd()
                            + ">"
                            + rawMessage
                            + "</gradient>";
                }
            }

            // Admin without a selected gradient:
            // allow full MiniMessage.
            return rawMessage;
        }

        // --------------------------------------------------
        // NON-ADMIN CHAT
        // --------------------------------------------------

        // Strip all MiniMessage from regular chat messages.
        String plain =
                PlainTextComponentSerializer.plainText().serialize(
                        MiniMessage.miniMessage().deserialize(rawMessage)
                );

        // White chat permission
        if (Perms.has(player, ChatPerm.WHITE_CHAT)) {
            return "<white>"
                    + plain
                    + "</white>";
        }

        // Default gray
        return "<gray>"
                + plain
                + "</gray>";
    }

    // ==================================================
    // GRADIENT PERMISSIONS
    // ==================================================

    private boolean hasGradientPermission(
            Player player,
            GradientData gradient
    ) {

        // Gradient can optionally define its own
        // explicit permission in its configuration.
        String explicit = gradient.permission();

        if (explicit != null && !explicit.isBlank()) {
            return player.hasPermission(explicit);
        }

        // Otherwise use:
        //
        // vsmp.nick.gradients.<gradient-id>
        //
        return Perms.has(player, ChatPerm.GRADIENT_PRESET, gradient.id());
    }

    // ==================================================
    // PREFIX COLOR
    // ==================================================

    private String extractBestPrefixColor(String rawPrefix) {

        if (rawPrefix == null || rawPrefix.isBlank()) {
            return null;
        }

        return Optional.ofNullable(
                        extractBestPrefixColor(
                                LegacyComponentSerializer
                                        .legacyAmpersand()
                                        .deserialize(rawPrefix),
                                null
                        )
                )
                .map(TextColor::asHexString)
                .orElse(null);
    }

    private TextColor extractBestPrefixColor(
            Component component,
            TextColor currentBest
    ) {

        TextColor own = component.style().color();

        if (isUsefulPrefixColor(own)) {
            currentBest = own;
        }

        for (Component child : component.children()) {

            TextColor childBest =
                    extractBestPrefixColor(child, currentBest);

            if (childBest != null) {
                currentBest = childBest;
            }
        }

        return currentBest;
    }

    private boolean isUsefulPrefixColor(TextColor color) {

        return color != null
                && !NEUTRAL_PREFIX_COLORS.contains(
                color.asHexString().toLowerCase()
        );
    }

    // ==================================================
    // HEX NORMALIZATION
    // ==================================================

    private String normalizeHex(String input) {

        if (input == null) {
            return null;
        }

        String value =
                input.startsWith("#")
                        ? input
                        : "#" + input;

        return value.matches(
                "^#[0-9a-fA-F]{6}$"
        )
                ? value.toLowerCase()
                : null;
    }

    // ==================================================
    // NICKNAME SANITIZATION
    // ==================================================

    private String sanitizePlayerInput(
            Player player,
            String input
    ) {

        if (input == null || input.isBlank()) {
            return "";
        }

        String sanitized = input;

        // --------------------------------------------------
        // NORMAL COLORS
        //
        // Permission:
        // vsmp.nick.color
        // --------------------------------------------------

        // Hex colors require the aggregate color permission.
        if (!Perms.has(player, ChatPerm.COLOR)) {
            sanitized = sanitized.replaceAll(
                    "(?i)</?#[0-9a-fA-F]{6}>",
                    ""
            );
        }

        // Named colors may use either the aggregate permission or their
        // specific permission node.
        for (String color : NickCMD.VALID_COLORS) {
            if (!hasColorPermission(player, color)) {
                sanitized = sanitized.replaceAll(
                        "(?i)</?" + color + ">",
                        ""
                );
            }
        }

        // --------------------------------------------------
        // GRADIENTS
        //
        // Permission:
        // vsmp.nick.gradient
        //
        // This is DIFFERENT from:
        // vsmp.nick.gradients.<id>
        // --------------------------------------------------

        if (!Perms.has(player, ChatPerm.GRADIENT)) {

            sanitized = sanitized.replaceAll(
                    "(?i)<gradient(?::[^>]*)?>",
                    ""
            );

            sanitized = sanitized.replaceAll(
                    "(?i)</gradient>",
                    ""
            );
        }

        // --------------------------------------------------
        // BOLD
        //
        // Permission:
        // vsmp.nick.format.bold
        // --------------------------------------------------

        if (!Perms.has(player, ChatPerm.FORMAT)
                && !Perms.has(player, ChatPerm.FORMAT_SPECIFIC, "bold")) {
            sanitized = sanitized.replaceAll(
                    "(?i)</?bold>",
                    ""
            );
        }

        // --------------------------------------------------
        // ITALIC
        //
        // Permission:
        // vsmp.nick.format.italic
        // --------------------------------------------------

        if (!Perms.has(player, ChatPerm.FORMAT)
                && !Perms.has(player, ChatPerm.FORMAT_SPECIFIC, "italic")) {
            sanitized = sanitized.replaceAll(
                    "(?i)</?italic>",
                    ""
            );
        }

        /*
         * IMPORTANT:
         *
         * Do NOT call MiniMessage.escapeTags() here.
         *
         * We have already removed the tags the player isn't
         * allowed to use. The remaining tags are intentional
         * and should be parsed by MiniMessage.
         */

        return sanitized;
    }

    private boolean hasColorPermission(Player player, String color) {
        return Perms.has(player, ChatPerm.COLOR)
                || Perms.has(player, ChatPerm.COLOR_SPECIFIC, color);
    }

    // ==================================================
    // REMOVE COLOR / GRADIENT STYLING
    // ==================================================

    private String stripColorAndGradientTags(String input) {

        if (input == null || input.isBlank()) {
            return "";
        }

        String result = input;

        // Named colors
        result = result.replaceAll(
                "(?i)</?("
                        + String.join(
                        "|",
                        NickCMD.VALID_COLORS
                )
                        + ")>",
                ""
        );

        // Hex colors
        result = result.replaceAll(
                "(?i)</?#[0-9a-fA-F]{6}>",
                ""
        );

        // Gradient opening tags
        result = result.replaceAll(
                "(?i)<gradient(?::[^>]*)?>",
                ""
        );

        // Gradient closing tags
        result = result.replaceAll(
                "(?i)</gradient>",
                ""
        );

        return result;
    }
}