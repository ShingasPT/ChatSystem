package me.shingas.chatSystem.utils;

import org.bukkit.command.CommandSender;
import me.shingas.chatSystem.data.ChatPerm;

public class Perms {

    public static boolean has(CommandSender sender, ChatPerm perm) {
        return sender.hasPermission(perm.node());
    }

    public static boolean has(CommandSender sender, ChatPerm perm, String value) {
        return sender.hasPermission(perm.of(value));
    }
}
