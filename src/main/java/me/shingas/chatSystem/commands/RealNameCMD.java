package me.shingas.chatSystem.commands;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.shingas.chatSystem.data.ChatPerm;
import me.shingas.chatSystem.data.NickEntry;
import me.shingas.chatSystem.managers.NickDataManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

import java.util.*;

public class RealNameCMD implements BasicCommand {

    private final NickDataManager nickDataManager;

    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final PlainTextComponentSerializer plainText =
            PlainTextComponentSerializer.plainText();

    public RealNameCMD(NickDataManager nickDataManager) {
        this.nickDataManager = nickDataManager;
    }

    @Override
    public void execute(CommandSourceStack ctx, String[] args) {

        if (!(ctx.getSender() instanceof Player)) {
            ctx.getSender().sendMessage("Only players can use this command.");
            return;
        }

        if (args.length == 0) {
            ctx.getSender().sendMessage("Usage: /realname <nickname>");
            return;
        }

        String requestedNick = String.join(" ", args).trim();

        if (requestedNick.isBlank()) {
            ctx.getSender().sendMessage("Usage: /realname <nickname>");
            return;
        }

        Map<UUID, NickEntry> entries = nickDataManager.getEntries();

        Player matchedPlayer = null;
        String matchedNick = null;
        int matches = 0;

        for (Map.Entry<UUID, NickEntry> entry : entries.entrySet()) {

            UUID uuid = entry.getKey();
            NickEntry nickEntry = entry.getValue();

            if (nickEntry == null) {
                continue;
            }

            String nickText = nickEntry.getNickText();

            if (nickText == null || nickText.isBlank()) {
                continue;
            }

            String plainNick;

            try {
                plainNick = plainText.serialize(
                        miniMessage.deserialize(nickText)
                );
            } catch (Exception ignored) {
                continue;
            }

            if (!plainNick.equalsIgnoreCase(requestedNick)) {
                continue;
            }

            Player player = Bukkit.getPlayer(uuid);

            if (player == null) {
                continue;
            }

            matches++;

            matchedPlayer = player;
            matchedNick = plainNick;
        }

        if (matches == 0) {
            ctx.getSender().sendMessage(
                    "No online player was found with the nickname <white>"
                            + requestedNick
                            + "</white>."
            );
            return;
        }

        if (matches > 1) {
            ctx.getSender().sendMessage(
                    "Multiple online players are using the nickname <white>"
                            + matchedNick
                            + "</white>."
            );

            ctx.getSender().sendMessage(
                    "Please use a nickname that uniquely identifies a player."
            );
            return;
        }

        ctx.getSender().sendMessage(
                "<gray>The real username of <white>"
                        + matchedNick
                        + "</white> is <white>"
                        + matchedPlayer.getName()
                        + "</white>."
        );
    }

    @Override
    public Collection<String> suggest(CommandSourceStack ctx, String[] args) {

        /*
         * Only suggest the nickname for the argument currently
         * being typed.
         */
        if (args.length != 1) {
            return List.of("");
        }

        String input = args[0].toLowerCase();

        Collection<String> suggestions = new LinkedHashSet<>();

        for (Map.Entry<UUID, NickEntry> entry : nickDataManager.getEntries().entrySet()) {

            UUID uuid = entry.getKey();
            NickEntry nickEntry = entry.getValue();

            if (nickEntry == null) {
                continue;
            }

            if (Bukkit.getPlayer(uuid) == null) {
                continue;
            }

            String nickText = nickEntry.getNickText();

            if (nickText == null || nickText.isBlank()) {
                continue;
            }

            String plainNick;

            try {
                plainNick = plainText.serialize(
                        miniMessage.deserialize(nickText)
                );
            } catch (Exception ignored) {
                continue;
            }

            if (plainNick.isBlank()) {
                continue;
            }

            if (plainNick.toLowerCase().startsWith(input)) {
                suggestions.add(plainNick);
            }
        }

        return suggestions;
    }

}
