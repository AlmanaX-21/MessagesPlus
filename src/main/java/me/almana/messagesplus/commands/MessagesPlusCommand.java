package me.almana.messagesplus.commands;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hypixel.hytale.protocol.packets.interface_.ChatType;
import com.hypixel.hytale.protocol.packets.interface_.ServerMessage;
import com.hypixel.hytale.server.core.command.system.CommandSender;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.logger.HytaleLogger;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import me.almana.messagesplus.config.ConfigManager;
import me.almana.messagesplus.utils.MessageUtils;

public class MessagesPlusCommand extends AbstractCommand {

    private final ConfigManager configManager;
    private final HytaleLogger logger;

    public MessagesPlusCommand(String name, ConfigManager configManager, HytaleLogger logger) {
        super(name, "/" + name + " <reload|schedule>");
        this.configManager = configManager;
        this.logger = logger;
        this.setAllowsExtraArguments(true); // Allow extra args
    }

    @Override
    protected CompletableFuture<Void> execute(CommandContext context) {
        String input = context.getInputString();
        String[] parts = input.trim().split("\\s+");

        String[] args;
        if (parts.length > 1) {
            args = new String[parts.length - 1];
            System.arraycopy(parts, 1, args, 0, parts.length - 1);
        } else {
            args = new String[0];
        }

        if (args.length == 0) {
            sendMessage(context.sender(), "&cUsage: /mp <reload|schedule>");
            return CompletableFuture.completedFuture(null);
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "reload" -> handleReload(context);
            case "schedule" -> handleSchedule(context, args);
            default -> sendMessage(context.sender(), "&cUnknown subcommand. Usage: /mp <reload|schedule>");
        }
        return CompletableFuture.completedFuture(null);
    }

    private void handleReload(CommandContext context) {
        try {
            configManager.reloadConfigs();
            sendMessage(context.sender(), "&aConfiguration reloaded successfully!");
        } catch (Exception e) {
            sendMessage(context.sender(), "&cFailed to reload config: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleSchedule(CommandContext context, String[] args) {
        if (args.length < 2) {
            sendMessage(context.sender(), "&cUsage: /mp schedule <list|add|remove|reload> [args...]");
            return;
        }
        String action = args[1].toLowerCase();

        switch (action) {
            case "list" -> {
                JsonArray messages = configManager.getScheduledConfig().getAsJsonArray("messages");
                sendMessage(context.sender(), "&eScheduled Messages:");
                for (int i = 0; i < messages.size(); i++) {
                    JsonObject obj = messages.get(i).getAsJsonObject();
                    int interval = obj.has("interval") ? obj.get("interval").getAsInt() : obj.get("delay").getAsInt();
                    sendMessage(context.sender(), String.format("&eID: &b%d &e| Interval: &b%ds &e| Text: &f%s",
                            obj.get("id").getAsInt(), interval, obj.get("text").getAsString()));
                }
            }
            case "add" -> {
                if (args.length < 4) {
                    sendMessage(context.sender(), "&cUsage: /mp schedule add <interval_seconds> <message>");
                    return;
                }
                try {
                    int interval = Integer.parseInt(args[2]);
                    StringBuilder msgBuilder = new StringBuilder();
                    for (int i = 3; i < args.length; i++) {
                        msgBuilder.append(args[i]).append(" ");
                    }
                    String text = msgBuilder.toString().trim();

                    JsonArray messages = configManager.getScheduledConfig().getAsJsonArray("messages");
                    int newId = 1;
                    if (messages.size() > 0) {
                        // Find maxID
                        int maxId = 0;
                        for (int i = 0; i < messages.size(); i++) {
                            int currentId = messages.get(i).getAsJsonObject().get("id").getAsInt();
                            if (currentId > maxId)
                                maxId = currentId;
                        }
                        newId = maxId + 1;
                    }

                    JsonObject newObj = new JsonObject();
                    newObj.addProperty("id", newId);
                    newObj.addProperty("interval", interval);
                    newObj.addProperty("lastSent", System.currentTimeMillis());
                    newObj.addProperty("text", text);
                    messages.add(newObj);

                    configManager.saveScheduled();
                    String msg = String.format(
                            "&b============\n&fAdded message: \"%s\"\n&fScheduled every &b%d &fseconds to run\n&fTask ID: &b%d\n&b============",
                            text, interval, newId);
                    sendMessage(context.sender(), msg);
                } catch (NumberFormatException e) {
                    sendMessage(context.sender(), "&cInvalid interval number.");
                }
            }
            case "remove" -> {
                if (args.length < 3) {
                    sendMessage(context.sender(), "&cUsage: /mp schedule remove <id>");
                    return;
                }
                try {
                    int id = Integer.parseInt(args[2]);
                    JsonArray messages = configManager.getScheduledConfig().getAsJsonArray("messages");
                    boolean found = false;
                    int removeIndex = -1;

                    for (int i = 0; i < messages.size(); i++) {
                        if (messages.get(i).getAsJsonObject().get("id").getAsInt() == id) {
                            removeIndex = i;
                            found = true;
                            break;
                        }
                    }

                    if (found) {
                        messages.remove(removeIndex);
                        // Reindex
                        for (int i = 0; i < messages.size(); i++) {
                            JsonObject obj = messages.get(i).getAsJsonObject();
                            obj.addProperty("id", i + 1);
                        }

                        configManager.saveScheduled();
                        sendMessage(context.sender(), "&aRemoved message ID " + id + " and reindexed list.");
                    } else {
                        sendMessage(context.sender(), "&cMessage ID not found.");
                    }
                } catch (NumberFormatException e) {
                    sendMessage(context.sender(), "&cInvalid ID.");
                }
            }
            case "reload" -> {
                configManager.reloadConfigs();
                sendMessage(context.sender(), "&aSchedule reloaded (via main config reload).");
            }
            default -> sendMessage(context.sender(), "&cUnknown action. Usage: /mp schedule <list|add|remove>");
        }
    }

    private void sendMessage(CommandSender sender, String text) {
        // Log console
        logger.at(Level.INFO).log(text.replaceAll("&[0-9a-fA-F]", ""));

        // Parse colors
        sender.sendMessage(new com.hypixel.hytale.server.core.Message(MessageUtils.parse(text)));
    }
}
