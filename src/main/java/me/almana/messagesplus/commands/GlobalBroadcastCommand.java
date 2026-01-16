package me.almana.messagesplus.commands;

import com.hypixel.hytale.protocol.packets.interface_.ChatType;
import com.hypixel.hytale.protocol.packets.interface_.ServerMessage;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.universe.Universe;
import java.util.concurrent.CompletableFuture;
import me.almana.messagesplus.config.ConfigManager;
import me.almana.messagesplus.utils.MessageUtils;

public class GlobalBroadcastCommand extends AbstractCommand {

    private final ConfigManager configManager;

    public GlobalBroadcastCommand(ConfigManager configManager) {
        super("globalmsg", "Broadcast a global message.");
        this.configManager = configManager;
        setAllowsExtraArguments(true); // Allow extra args
    }

    public CompletableFuture<Void> execute(CommandContext context) {
        String input = context.getInputString();
        // Parse input
        int firstSpace = input.indexOf(' ');
        if (firstSpace == -1) {
            context.sender().sendMessage(com.hypixel.hytale.server.core.Message.raw("Usage: /globalmsg <message>"));
            return CompletableFuture.completedFuture(null);
        }

        String message = input.substring(firstSpace + 1);

        String format = configManager.getWelcomeLeaveConfig().has("global_broadcast_format")
                ? configManager.getWelcomeLeaveConfig().get("global_broadcast_format").getAsString()
                : "&8[&cBroadcast&8] &f%message%";

        String finalMsg = format.replace("%message%", message);

        // Broadcast
        Universe.get().getPlayers().forEach(p -> {
            p.getPacketHandler().writeNoCache(new ServerMessage(ChatType.Chat, MessageUtils.parse(finalMsg, p)));
        });

        return CompletableFuture.completedFuture(null);
    }
}
