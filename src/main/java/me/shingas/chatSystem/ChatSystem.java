package me.shingas.chatSystem;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import me.shingas.chatSystem.commands.GradientsCMD;
import org.bukkit.plugin.java.JavaPlugin;
import me.shingas.chatSystem.commands.ChatCMD;
import me.shingas.chatSystem.commands.NickCMD;
import me.shingas.chatSystem.commands.RealNameCMD;
import me.shingas.chatSystem.data.CustomConfig;
import me.shingas.chatSystem.managers.ChatManager;
import me.shingas.chatSystem.managers.GradientsManager;
import me.shingas.chatSystem.managers.NickDataManager;
import me.shingas.chatSystem.utils.ChatSystemExpansion;

public final class ChatSystem extends JavaPlugin {

    private NickDataManager nickDataManager;
    private GradientsManager gradientsManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        CustomConfig gradientsConfig = new CustomConfig(this, "gradients.yml");
        nickDataManager = new NickDataManager(this);
        gradientsManager = new GradientsManager(this, gradientsConfig, nickDataManager);

        ChatManager chatManager = new ChatManager(gradientsManager, nickDataManager, getConfig());
        getServer().getPluginManager().registerEvents(chatManager, this);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register("gradients", new GradientsCMD(gradientsManager));
            event.registrar().register("nick", new NickCMD(nickDataManager));
            event.registrar().register("chat", new ChatCMD(getConfig()));
            event.registrar().register("realname", new RealNameCMD(nickDataManager));
        });

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new ChatSystemExpansion(nickDataManager).register();
        }

        getLogger().info("ChatGradients has started.");
    }

    @Override
    public void onDisable() {
        if (nickDataManager != null) {
            nickDataManager.save();
        }
        getLogger().info("ChatGradients is offline.");
    }
}
