package me.almana.messagesplus;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.event.events.player.PlayerChatEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.plugin.PluginType;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import me.almana.messagesplus.commands.GlobalBroadcastCommand;
import me.almana.messagesplus.commands.MessagesPlusCommand;
import me.almana.messagesplus.config.ConfigManager;
import me.almana.messagesplus.listeners.ChatListener;
import me.almana.messagesplus.listeners.JoinListener;
import me.almana.messagesplus.listeners.LeaveListener;
import me.almana.messagesplus.placeholders.PlaceholderRegistry;
import me.almana.messagesplus.tasks.BroadcastTask;

public class MessagesPlus extends JavaPlugin {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private ConfigManager configManager;

    public MessagesPlus(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        // Init config
        Path configDir = getDataDirectory();
        this.configManager = new ConfigManager(configDir);
        this.configManager.loadConfigs();

        PlaceholderRegistry registry = new PlaceholderRegistry();

        // Register listeners
        getEventRegistry().register(PlayerConnectEvent.class, new JoinListener(configManager));
        getEventRegistry().registerGlobal(PlayerChatEvent.class, new ChatListener(configManager, registry));
        getEventRegistry().register(PlayerDisconnectEvent.class, new LeaveListener(configManager));
        getEventRegistry().registerGlobal(
                com.hypixel.hytale.server.core.event.events.player.AddPlayerToWorldEvent.class,
                new me.almana.messagesplus.listeners.JoinMessageSuppressor());

        // Schedule task
        HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(
                new BroadcastTask(configManager),
                60, 1, TimeUnit.SECONDS);

        // Register commands
        LOGGER.at(Level.INFO).log("Registering GlobalBroadcastCommand...");
        getCommandRegistry().registerCommand(new GlobalBroadcastCommand(configManager));
        LOGGER.at(Level.INFO).log("Registering MessagesPlusCommand (messagesplus)...");
        getCommandRegistry().registerCommand(new MessagesPlusCommand("messagesplus", configManager, LOGGER));
        LOGGER.at(Level.INFO).log("Registering MessagesPlusCommand (mp)...");
        getCommandRegistry().registerCommand(new MessagesPlusCommand("mp", configManager, LOGGER));
        LOGGER.at(Level.INFO).log("Commands registered!");

        LOGGER.at(Level.INFO).log("MessagesPlus enabled!");
    }

    @Override
    protected void shutdown() {
        LOGGER.at(Level.INFO).log("MessagesPlus disabled!");
    }
}
