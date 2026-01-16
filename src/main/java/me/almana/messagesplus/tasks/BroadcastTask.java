package me.almana.messagesplus.tasks;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hypixel.hytale.protocol.packets.interface_.ChatType;
import com.hypixel.hytale.protocol.packets.interface_.ServerMessage;
import com.hypixel.hytale.server.core.universe.Universe;
import java.util.HashMap;
import java.util.Map;
import me.almana.messagesplus.config.ConfigManager;
import me.almana.messagesplus.utils.MessageUtils;

public class BroadcastTask implements Runnable {

    private final ConfigManager configManager;

    public BroadcastTask(ConfigManager configManager) {
        this.configManager = configManager;
    }

    @Override
    public void run() {
        if (configManager.getScheduledConfig() == null)
            return;
        JsonArray messages = configManager.getScheduledConfig().getAsJsonArray("messages");
        boolean changed = false;
        long now = System.currentTimeMillis();

        for (int i = 0; i < messages.size(); i++) {
            JsonObject msgObj = messages.get(i).getAsJsonObject();
            int interval = msgObj.has("interval") ? msgObj.get("interval").getAsInt() : msgObj.get("delay").getAsInt(); // Fallback
            long lastSent = msgObj.has("lastSent") ? msgObj.get("lastSent").getAsLong() : 0;
            String message = msgObj.get("text").getAsString();

            if (now - lastSent >= interval * 1000L) {
                // Broadcast
                Universe.get().getPlayers().forEach(p -> {
                    p.getPacketHandler().writeNoCache(new ServerMessage(ChatType.Chat, MessageUtils.parse(message, p)));
                });

                // Update time
                msgObj.addProperty("lastSent", now);
                // Ensure interval
                if (!msgObj.has("interval")) {
                    msgObj.remove("delay");
                    msgObj.addProperty("interval", interval);
                }
                changed = true;

            }
        }

        if (changed) {
            configManager.saveScheduled();
        }
    }
}
