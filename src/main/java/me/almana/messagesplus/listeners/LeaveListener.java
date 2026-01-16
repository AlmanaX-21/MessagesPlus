package me.almana.messagesplus.listeners;

import com.hypixel.hytale.protocol.packets.interface_.ChatType;
import com.hypixel.hytale.protocol.packets.interface_.ServerMessage;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import java.util.function.Consumer;
import me.almana.messagesplus.config.ConfigManager;
import me.almana.messagesplus.utils.MessageUtils;

public class LeaveListener implements Consumer<PlayerDisconnectEvent> {

    private final ConfigManager configManager;

    public LeaveListener(ConfigManager configManager) {
        this.configManager = configManager;
    }

    @Override
    public void accept(PlayerDisconnectEvent event) {
        PlayerRef player = event.getPlayerRef(); // Get player

        String goodbyeFormat = configManager.getLeaveMessage();

        // Broadcast
        Universe.get().getPlayers().forEach(p -> {
            p.getPacketHandler()
                    .writeNoCache(new ServerMessage(ChatType.Chat, MessageUtils.parse(goodbyeFormat, player)));
        });
    }
}
