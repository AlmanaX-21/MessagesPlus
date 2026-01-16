package me.almana.messagesplus.listeners;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.ChatType;
import com.hypixel.hytale.protocol.packets.interface_.ServerMessage;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import java.util.function.Consumer;
import java.util.logging.Level;
import me.almana.messagesplus.config.ConfigManager;
import me.almana.messagesplus.utils.MessageUtils;

public class JoinListener implements Consumer<PlayerConnectEvent> {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private final ConfigManager configManager;

    public JoinListener(ConfigManager configManager) {
        this.configManager = configManager;
    }

    @Override
    public void accept(PlayerConnectEvent event) {
        PlayerRef player = event.getPlayerRef();
        String uuid = player.getUuid().toString();

        JsonArray joinedUUIDs = configManager.getJoinedPlayersConfig().getAsJsonArray("uuids");
        boolean isFirstJoin = true;

        for (var element : joinedUUIDs) {
            if (element.getAsString().equals(uuid)) {
                isFirstJoin = false;
                break;
            }
        }

        if (isFirstJoin) {
            LOGGER.at(Level.INFO).log("First join for %s", player.getUsername());
            joinedUUIDs.add(new JsonPrimitive(uuid));
            configManager.saveJoinedPlayers();

            String welcomeMsg = configManager.getFirstJoinMessage();

            // Broadcast
            Universe.get().getPlayers().forEach(p -> {
                p.getPacketHandler()
                        .writeNoCache(new ServerMessage(ChatType.Chat, MessageUtils.parse(welcomeMsg, player)));
            });
        } else {
            String joinMsg = configManager.getJoinMessage();
            Universe.get().getPlayers().forEach(p -> {
                p.getPacketHandler()
                        .writeNoCache(new ServerMessage(ChatType.Chat, MessageUtils.parse(joinMsg, player)));
            });
        }
    }
}
