package me.shingas.chatSystem.commands;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.shingas.chatSystem.utils.MM;
import me.shingas.chatSystem.utils.Placeholders;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.jspecify.annotations.Nullable;

public class ChatCMD implements BasicCommand {

    public static boolean chatOn = true;
    private final FileConfiguration config;

    public ChatCMD(FileConfiguration config) {
        this.config = config;
    }

    @Override
    public void execute(CommandSourceStack ctx, String[] args) {

        CommandSender sender = ctx.getSender();
        String prefix = config.getString("Prefix");

        chatOn = !chatOn;
        String msg = chatOn
                ? config.getString("Chat.enable")
                : config.getString("Chat.disable");
        Bukkit.broadcast(MM.mm(
                msg,
                Placeholders.p("prefix", prefix),
                Placeholders.p("player", sender.getName())
        ));

    }

    @Override
    public @Nullable String permission() {
        return "vsmp.command.chat";
    }

    public static boolean isChatOn() { return chatOn; }

}
