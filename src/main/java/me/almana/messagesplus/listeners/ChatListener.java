package me.almana.messagesplus.listeners;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hypixel.hytale.protocol.FormattedMessage;
import com.hypixel.hytale.protocol.packets.interface_.ChatType;
import com.hypixel.hytale.protocol.packets.interface_.ServerMessage;
import com.hypixel.hytale.server.core.event.events.player.PlayerChatEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import java.util.Map;
import java.util.function.Consumer;
import me.almana.messagesplus.config.ConfigManager;
import me.almana.messagesplus.placeholders.PlaceholderRegistry;
import me.almana.messagesplus.utils.MessageUtils;

public class ChatListener implements Consumer<PlayerChatEvent> {

    private final ConfigManager configManager;
    private final PlaceholderRegistry placeholders;

    public ChatListener(ConfigManager configManager, PlaceholderRegistry placeholders) {
        this.configManager = configManager;
        this.placeholders = placeholders;
    }

    @Override
    public void accept(PlayerChatEvent event) {
        if (event.isCancelled())
            return;

        event.setCancelled(true);

        PlayerRef sender = event.getSender();
        String format = resolveFormat(sender);
        String rawMessage = event.getContent();

        // Parse placeholders
        String withPlaceholders = placeholders.parse(format, sender);

        // Parse format

        FormattedMessage formatted = MessageUtils.parse(withPlaceholders, sender, rawMessage);

        for (PlayerRef target : event.getTargets()) {
            target.getPacketHandler().writeNoCache(new ServerMessage(ChatType.Chat, formatted));
        }
    }

    private String resolveFormat(PlayerRef player) {
        JsonObject formats = configManager.getChatFormatConfig();
        boolean debug = configManager.isDebugMode();

        // Default fallback
        String bestFormat = "&7%playername%: &f%message%";
        String selectedGroup = "none";
        boolean found = false;

        // Iterate formats
        for (Map.Entry<String, JsonElement> entry : formats.entrySet()) {
            String groupName = entry.getKey();
            if (!entry.getValue().isJsonObject())
                continue;

            JsonObject groupObj = entry.getValue().getAsJsonObject();
            String permission = groupObj.has("permission") ? groupObj.get("permission").getAsString() : null;

            // Check perm

            boolean hasPerm = false;
            if (permission != null) {
                if (me.almana.messagesplus.utils.MessageUtils.hasPermission(player, permission)) {
                    hasPerm = true;
                }
            } else {
                // Public group
                hasPerm = true;
            }

            if (hasPerm) {
                if (groupObj.has("format")) {
                    bestFormat = groupObj.get("format").getAsString();
                    selectedGroup = groupName;
                    found = true;
                    // Stop
                }
            }
        }

        if (debug) {
            System.out.printf("[MessagesPlus Debug] Player: %s | Group: %s | Format: %s%n",
                    player.getUsername(), selectedGroup, bestFormat);
        }

        return bestFormat;
    }
}
