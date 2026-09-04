package me.shingas.chatSystem.commands;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.shingas.chatSystem.data.ChatPerm;
import me.shingas.chatSystem.utils.MM;
import me.shingas.chatSystem.utils.Perms;
import org.bukkit.entity.Player;
import me.shingas.chatSystem.managers.GradientsManager;

public class GradientsCMD implements BasicCommand {

    private final GradientsManager gradientsManager;

    public GradientsCMD(GradientsManager gradientsManager) {
        this.gradientsManager = gradientsManager;
    }

    @Override
    public void execute(CommandSourceStack ctx, String[] args) {

        if (!(ctx.getSender() instanceof Player player)) {
            ctx.getSender().sendMessage(
                    "<red>Only players can use this command.</red>"
            );
            return;
        }

        if (!Perms.has(player, ChatPerm.GRADIENTS)) {
            player.sendMessage(MM.mm("<red>You do not have permission to use this command.</red>"));
            return;
        }

        gradientsManager.openMenu(player);
    }

}