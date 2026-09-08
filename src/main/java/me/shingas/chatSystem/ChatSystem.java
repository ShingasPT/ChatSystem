package me.shingas.chatSystem;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import me.shingas.chatSystem.commands.GradientsCMD;
import org.bukkit.plugin.java.JavaPlugin;
import me.shingas.chatSystem.commands.ChatCMD;
import me.shingas.chatSystem.commands.NickCMD;
import me.shingas.chatSystem.commands.RealNameCMD;
import me.shingas.chatSystem.data.CustomConfig;
import me.shingas.chatSystem.data.DatabaseManager;
import me.shingas.chatSystem.data.GradientConfigSync;
import me.shingas.chatSystem.managers.ChatManager;
import me.shingas.chatSystem.managers.GradientsManager;
import me.shingas.chatSystem.managers.NickDataManager;
import me.shingas.chatSystem.utils.ChatSystemExpansion;

public final class ChatSystem extends JavaPlugin {

    private NickDataManager nickDataManager;
    private GradientsManager gradientsManager;
    private DatabaseManager databaseManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        CustomConfig gradientsConfig = new CustomConfig(this, "gradients.yml");
        databaseManager = new DatabaseManager(this);
        nickDataManager = new NickDataManager(this, databaseManager);
        GradientConfigSync gradientConfigSync =
                new GradientConfigSync(this, gradientsConfig.getFileName(), databaseManager);

        if (gradientConfigSync.getMode() == GradientConfigSync.Mode.CONSUME) {
            gradientConfigSync.sync();
            gradientsConfig.reload();
        } else if (gradientConfigSync.getMode() == GradientConfigSync.Mode.PUBLISH) {
            gradientConfigSync.sync();
        }

        gradientsManager = new GradientsManager(this, gradientsConfig, nickDataManager);

        ChatManager chatManager = new ChatManager(gradientsManager, nickDataManager, this);
        getServer().getPluginManager().registerEvents(chatManager, this);

        getServer().getScheduler().runTaskTimer(
                this,
                () -> {
                    reloadConfig();
                    if (gradientConfigSync.getMode() == GradientConfigSync.Mode.CONSUME) {
                        gradientConfigSync.sync();
                    } else if (gradientConfigSync.getMode() == GradientConfigSync.Mode.PUBLISH) {
                        gradientConfigSync.sync();
                    }
                    gradientsConfig.reload();
                    gradientsManager.loadGradients();
                },
                1200L,
                1200L
        );

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register("gradients", new GradientsCMD(gradientsManager));
            event.registrar().register("nick", new NickCMD(nickDataManager));
            event.registrar().register("chat", new ChatCMD(this));
            event.registrar().register("realname", new RealNameCMD(nickDataManager));
        });

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new ChatSystemExpansion(
                    nickDataManager,
                    gradientsManager,
                    "chatsystem"
            ).register();
        }

        getLogger().info("ChatGradients has started.");
    }

    @Override
    public void onDisable() {
        if (nickDataManager != null) {
            nickDataManager.save();
            nickDataManager.close();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
        getLogger().info("ChatGradients is offline.");
    }
}
