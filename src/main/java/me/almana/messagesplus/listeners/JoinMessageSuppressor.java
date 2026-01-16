package me.almana.messagesplus.listeners;

import com.hypixel.hytale.server.core.event.events.player.AddPlayerToWorldEvent;
import java.util.function.Consumer;

public class JoinMessageSuppressor implements Consumer<AddPlayerToWorldEvent> {

    @Override
    public void accept(AddPlayerToWorldEvent event) {
        // Suppress default
        event.setBroadcastJoinMessage(false);
    }
}
