package me.almana.messagesplus.placeholders;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

public class PlaceholderRegistry {

    private final Map<String, BiFunction<PlayerRef, String, String>> placeholders = new HashMap<>();

    public PlaceholderRegistry() {
        registerDefaults();
    }

    public void register(String identifier, BiFunction<PlayerRef, String, String> provider) {
        placeholders.put(identifier, provider);
    }

    public String parse(String text, PlayerRef player) {
        if (text == null)
            return "";
        String processed = text;

        // Parse placeholders
        for (Map.Entry<String, BiFunction<PlayerRef, String, String>> entry : placeholders.entrySet()) {
            String placeholder = entry.getKey();
            if (processed.contains(placeholder)) {
                String value = entry.getValue().apply(player, processed);
                processed = processed.replace(placeholder, value);
            }
        }
        return processed;
    }

    private void registerDefaults() {
        register("%playername%", (player, text) -> player != null ? player.getUsername() : "Unknown");
        register("%uuid%", (player, text) -> player != null ? player.getUuid().toString() : "");
        register("%world%", (player, text) -> {
            if (player == null || player.getWorldUuid() == null)
                return "Unknown";
            com.hypixel.hytale.server.core.universe.world.World world = com.hypixel.hytale.server.core.universe.Universe
                    .get().getWorld(player.getWorldUuid());
            return world != null ? world.getName() : "Unknown";
        });
        register("%health%", (player, text) -> "N/A"); // Fallback
    }

}
