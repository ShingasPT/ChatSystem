package me.shingas.chatSystem.commands;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.shingas.chatSystem.data.ChatPerm;
import me.shingas.chatSystem.managers.NickDataManager;
import me.shingas.chatSystem.utils.MM;
import me.shingas.chatSystem.utils.Perms;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NickCMD implements BasicCommand {

    public static final Set<String> VALID_COLORS = Set.of(
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red",
            "dark_purple", "gold", "gray", "dark_gray", "blue", "green",
            "aqua", "red", "light_purple", "yellow", "white"
    );
    private static final Set<String> VALID_FORMATS = Set.of(
            "bold", "italic", "b", "i"
    );
    private static final Pattern TAG_PATTERN = Pattern.compile("<(/?)([a-zA-Z_#]+)(?::([^>]+))?>");

    private final NickDataManager nickDataManager;

    public NickCMD(NickDataManager nickDataManager) {
        this.nickDataManager = nickDataManager;
    }

    @Override
    public void execute(CommandSourceStack ctx, String[] args) {
        CommandSender sender = ctx.getSender();

        // ✅ Base permission
        if (!Perms.has(sender, ChatPerm.BASE)) {
            sender.sendMessage(MM.mm("<red>You do not have permission to use this command.</red>"));
            return;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return;
        }

        String sub = args[0].toLowerCase();

        // ✅ Admin
        if (sub.equals("set") && args.length >= 3 && Perms.has(sender, ChatPerm.ADMIN)) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target != null) {
                handleAdminSet(sender, target, Arrays.copyOfRange(args, 2, args.length));
                return;
            }
        }

        if (sub.equals("reset") && args.length >= 2 && Perms.has(sender, ChatPerm.ADMIN)) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target != null) {
                handleAdminReset(sender, target);
                return;
            }
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use that syntax.");
            return;
        }

        switch (sub) {
            case "set" -> {
                if (!Perms.has(player, ChatPerm.BASE)) {
                    player.sendMessage(MM.mm("<red>You cannot set a nickname.</red>"));
                    return;
                }
                handleSelfSet(player, args);
            }

            case "colors" -> {
                if (!hasAnyColorPermission(player)) {
                    player.sendMessage(MM.mm("<red>You cannot use colors.</red>"));
                    return;
                }
                sendColors(player);
            }

            case "formats" -> {
                if (!Perms.has(player, ChatPerm.FORMAT)) {
                    player.sendMessage(MM.mm("<red>You cannot use formats.</red>"));
                    return;
                }
                sendFormats(player);
            }

            case "gradients" -> {
                if (!Perms.has(player, ChatPerm.GRADIENT)) {
                    player.sendMessage(MM.mm("<red>You cannot use gradients.</red>"));
                    return;
                }
                sendGradientHelp(player);
            }

            case "reset" -> {
                if (!Perms.has(player, ChatPerm.RESET)) {
                    player.sendMessage(MM.mm("<red>You cannot reset your nickname.</red>"));
                    return;
                }
                handleSelfReset(player);
            }

            default -> sendHelp(sender);
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(MM.mm("<gold>Nickname Commands</gold>"));

        sender.sendMessage(MM.mm("<yellow>/nick set <text> <gray>- Set your nickname."));
        sender.sendMessage(MM.mm("<yellow>/nick colors <gray>- List available colors."));
        sender.sendMessage(MM.mm("<yellow>/nick formats <gray>- List formatting options."));
        sender.sendMessage(MM.mm("<yellow>/nick gradients <gray>- Show gradient usage."));
        sender.sendMessage(MM.mm("<yellow>/nick reset <gray>- Reset your nickname."));

        if (Perms.has(sender, ChatPerm.ADMIN)) {
            sender.sendMessage(MM.mm("<yellow>/nick set <player> <text> <gray>- Set another player's nickname."));
            sender.sendMessage(MM.mm("<yellow>/nick reset <player> <gray>- Reset another player's nickname."));
        }
    }

    private void sendColors(Player player) {
        List<String> available = new ArrayList<>();

        for (String color : VALID_COLORS) {
            if (Perms.has(player, ChatPerm.COLOR) ||
                    Perms.has(player, ChatPerm.COLOR_SPECIFIC, color)) {
                available.add(color);
            }
        }

        if (available.isEmpty()) {
            player.sendMessage(MM.mm("<red>You do not have access to any nickname colors.</red>"));
            return;
        }

        StringBuilder colorsLine = new StringBuilder("<white>Colors: ");
        for (int i = 0; i < available.size(); i++) {
            String c = available.get(i);
            colorsLine.append("<").append(c).append(">").append(c).append("</").append(c).append(">");
            if (i < available.size() - 1) {
                colorsLine.append("<gray>, </gray>");
            }
        }

        String exampleColor = available.getFirst();
        // Example: show literal MiniMessage text
        String example = "Example: <" + exampleColor + ">Shingas";
        // Result: parse MiniMessage for rendered output
        String result = "<white>Result: </white><" + exampleColor + ">Shingas</" + exampleColor + ">";

        player.sendMessage(MM.mm(colorsLine.toString()));
        player.sendMessage(Component.text(example)); // literal
        player.sendMessage(MM.mm(result)); // parsed
    }

    private void sendFormats(Player player) {
        List<String> formats = new ArrayList<>();

        if (Perms.has(player, ChatPerm.FORMAT) || Perms.has(player, ChatPerm.FORMAT_SPECIFIC, "bold")) {
            formats.add("bold");
        }
        if (Perms.has(player, ChatPerm.FORMAT) || Perms.has(player, ChatPerm.FORMAT_SPECIFIC, "italic")) {
            formats.add("italic");
        }

        if (formats.isEmpty()) {
            player.sendMessage(MM.mm("<red>You do not have access to any nickname formats.</red>"));
            return;
        }

        StringBuilder formatLine = new StringBuilder("<white>Formats: ");
        for (int i = 0; i < formats.size(); i++) {
            String f = formats.get(i);
            formatLine.append("<").append(f).append(">").append(f).append("</").append(f).append(">");
            if (i < formats.size() - 1) {
                formatLine.append("<gray>, </gray>");
            }
        }

        String exampleFormat = formats.getFirst();
        String example = "Example: <" + exampleFormat + ">Shingas";
        String result = "<white>Result: </white><" + exampleFormat + ">Shingas</" + exampleFormat + ">";

        player.sendMessage(MM.mm(formatLine.toString()));
        player.sendMessage(Component.text(example)); // literal
        player.sendMessage(MM.mm(result)); // parsed
    }

    private void sendGradientHelp(Player player) {
        if (!Perms.has(player, ChatPerm.GRADIENT)) {
            player.sendMessage(MM.mm("<red>You cannot use gradients.</red>"));
            return;
        }

        // Example shows literal MiniMessage
        String example = "Example: <gradient:#ff0000:#00ff00>Shingas";
        // Result shows rendered gradient
        String result = "<white>Result: </white><gradient:#ff0000:#00ff00>Shingas</gradient>";

        player.sendMessage(Component.text(example)); // literal
        player.sendMessage(MM.mm(result)); // parsed
    }

    private void handleSelfSet(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(MM.mm("<red>Usage: /nick set <text></red>"));
            return;
        }

        String rawNick = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();

        // ✅ Preset override
        String preset = nickDataManager.getSelectedGradient(player.getUniqueId());
        if (preset != null && !preset.equalsIgnoreCase("none")) {

            if (!Perms.has(player, ChatPerm.GRADIENT_PRESET, preset)) {
                player.sendMessage(MM.mm("<red>You cannot use this gradient preset.</red>"));
                return;
            }

            rawNick = stripColorsAndGradients(rawNick);
        }

        ValidationResult result = validateNickInput(player, rawNick);
        if (!result.allowed()) {
            player.sendMessage(
                    MM.mm(
                            "<red>"
                                    + escapeMiniMessage(result.message())
                                    + "</red>"
                    )
            );
            return;
        }
        int length = plainLength(result.value());

        if (length < 3 || length > 16) {
            player.sendMessage(MM.mm("<red>Nickname must have between 3-16 visible characters</red>"));
            return;
        }

        String finalNick = autoCloseGradient(result.value());
        nickDataManager.setNickText(player.getUniqueId(), finalNick);

        player.sendMessage(MM.mm("<green>Your nickname has been updated.</green>"));
    }

    private void handleAdminSet(CommandSender sender, Player target, String[] nameArgs) {
        String rawNick = String.join(" ", nameArgs).trim();

        String preset = nickDataManager.getSelectedGradient(target.getUniqueId());
        if (preset != null && !preset.equalsIgnoreCase("none")) {
            rawNick = stripColorsAndGradients(rawNick);
        }

        ValidationResult result = validateNickInput(target, rawNick);

        if (!result.allowed()) {
            sender.sendMessage(MM.mm("<red>" + escapeMiniMessage(result.message()) + "</red>"));
            return;
        }

        int length = plainLength(result.value());

        if (length < 3 || length > 16) {
            sender.sendMessage(MM.mm("<red>Nickname must be 16 visible characters or less.</red>"));
            return;
        }

        String finalNick = autoCloseGradient(result.value());
        nickDataManager.setNickText(target.getUniqueId(), finalNick);

        sender.sendMessage(MM.mm("<green>Set <white>" + escapeMiniMessage(target.getName()) + "</white>'s nickname.</green>"));
        target.sendMessage(MM.mm("<green>Your nickname has been updated by staff.</green>"));
    }

    private void handleSelfReset(Player player) {
        nickDataManager.resetNickData(player.getUniqueId());
        player.sendMessage(MM.mm("<green>Your nickname settings have been reset.</green>"));
    }

    private void handleAdminReset(CommandSender sender, Player target) {
        nickDataManager.resetNickData(target.getUniqueId());

        sender.sendMessage(MM.mm("<green>Reset <white>" + escapeMiniMessage(target.getName()) + "</white>'s nickname settings.</green>"));
        target.sendMessage(MM.mm("<green>Your nickname settings have been reset.</green>"));
    }

    // ================= VALIDATION =================

    private ValidationResult validateNickInput(Player player, String input) {
        if (input == null || input.isBlank()) {
            return new ValidationResult(false, null, "Nickname cannot be empty.");
        }

        String trimmed = input.trim();

        // ✅ Block usage if preset active
        String preset = nickDataManager.getSelectedGradient(player.getUniqueId());
        if (preset != null && !preset.equalsIgnoreCase("none")) {
            if (trimmed.contains("<")) {
                return new ValidationResult(false, null,
                        "You cannot use colors or gradients while a preset gradient is active.");
            }
        }

        Matcher matcher = TAG_PATTERN.matcher(trimmed);

        List<String> disallowed = new ArrayList<>();
        int colorCount = 0;
        int gradientOpenCount = 0;
        int gradientCloseCount = 0;

        while (matcher.find()) {
            String slash = matcher.group(1);
            String tagName = matcher.group(2).toLowerCase();
            String tagArgs = matcher.group(3);
            boolean closing = "/".equals(slash);

            if (closing) {
                if (tagName.equals("gradient")) {
                    gradientCloseCount++;
                }
                continue;
            }

            // ==================================================
            // HEX COLORS
            // ==================================================

            if (tagName.startsWith("#")) {

                if (normalizeHex(tagName) == null) {
                    disallowed.add("<" + tagName + ">");
                    continue;
                }

                // Hex colors require the general color permission
                if (!Perms.has(player, ChatPerm.COLOR)) {
                    disallowed.add("<" + tagName + ">");
                    continue;
                }

                colorCount++;
                continue;
            }

            // ==================================================
            // NAMED COLORS
            // ==================================================

            if (VALID_COLORS.contains(tagName)) {

                if (!hasColorPermission(player, tagName)) {
                    disallowed.add("<" + tagName + ">");
                } else {
                    colorCount++;
                }

                continue;
            }

            // ==================================================
            // FORMATS
            // ==================================================

            if (VALID_FORMATS.contains(tagName)) {

                if (!Perms.has(player, ChatPerm.FORMAT)
                        && !Perms.has(
                        player,
                        ChatPerm.FORMAT_SPECIFIC,
                        tagName
                )) {

                    disallowed.add("<" + tagName + ">");
                }

                continue;
            }

            // ==================================================
            // GRADIENT
            // ==================================================

            if (tagName.equals("gradient")) {

                gradientOpenCount++;

                if (!Perms.has(player, ChatPerm.GRADIENT)
                        || tagArgs == null) {

                    disallowed.add("<gradient>");
                    continue;
                }

                String[] parts = tagArgs.split(":");

                if (parts.length < 2) {
                    disallowed.add("<gradient:" + tagArgs + ">");
                    continue;
                }

                for (String part : parts) {

                    if (normalizeHex(part) == null) {
                        disallowed.add("<gradient:" + tagArgs + ">");
                        break;
                    }
                }

                continue;
            }

            disallowed.add("<" + tagName + ">");
        }

        if (gradientOpenCount > 1) {
            disallowed.add("Only one gradient can be used");
        }

        if (colorCount > 0 && gradientOpenCount > 0) {
            disallowed.add("Cannot combine a color tag with a gradient.");
        }

        if (!disallowed.isEmpty()) {
            return new ValidationResult(false, null,
                    "These tags or rules are not allowed: " + String.join(", ", disallowed));
        }

        return new ValidationResult(true, trimmed, null);
    }

    // ================= HELPERS =================

    private String stripColorsAndGradients(String input) {
        input = input.replaceAll("</?gradient(:[^>]+)?>", "");
        input = input.replaceAll("</?#[0-9a-fA-F]{6}>", "");

        for (String color : VALID_COLORS) {
            input = input.replaceAll("</?" + color + ">", "");
        }

        return input;
    }

    private int plainLength(String input) {
        return input.replaceAll("<[^>]+>", "").length();
    }

    private String normalizeHex(String input) {
        if (input == null) return null;

        String value = input.startsWith("#") ? input : "#" + input;
        if (!value.matches("^#[0-9a-fA-F]{6}$")) return null;

        return value.toLowerCase();
    }

    private String escapeMiniMessage(String text) {
        return text.replace("<", "\\<").replace(">", "\\>");
    }

    private String autoCloseGradient(String input) {
        if (input.contains("<gradient:") && !input.contains("</gradient>")) {
            return input + "</gradient>";
        }
        return input;
    }

    private boolean hasColorPermission(Player player, String color) {
        return Perms.has(player, ChatPerm.COLOR)
                || Perms.has(player, ChatPerm.COLOR_SPECIFIC, color);
    }

    private boolean hasAnyColorPermission(Player player) {
        return Perms.has(player, ChatPerm.COLOR)
                || VALID_COLORS.stream()
                .anyMatch(color -> Perms.has(player, ChatPerm.COLOR_SPECIFIC, color));
    }

    private record ValidationResult(boolean allowed, String value, String message) {}
}
