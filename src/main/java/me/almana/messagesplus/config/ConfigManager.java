package me.almana.messagesplus.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.hypixel.hytale.logger.HytaleLogger;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Level;

public class ConfigManager {

    private final Path configDir;
    private JsonObject welcomeLeaveConfig;
    private JsonObject chatFormatConfig;
    private JsonObject scheduledConfig;
    private JsonObject joinedPlayersConfig;
    private String cachedFirstJoinMessage;
    private String cachedJoinMessage;
    private String cachedLeaveMessage;

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public ConfigManager(Path configDir) {
        this.configDir = configDir;
        try {
            Files.createDirectories(configDir); // Create dir
        } catch (IOException e) {
            LOGGER.at(Level.SEVERE).withCause(e).log("Failed to create config directory: %s", configDir);
        }
    }

    public void loadConfigs() {
        this.welcomeLeaveConfig = loadConfig("welcome-leave.json");
        this.chatFormatConfig = loadConfig("chat-format.json");
        this.scheduledConfig = loadConfig("scheduled.json");
        this.joinedPlayersConfig = loadConfig("joined_players.json");

        // Cache messages
        this.cachedFirstJoinMessage = this.welcomeLeaveConfig.has("first_join_message")
                ? this.welcomeLeaveConfig.get("first_join_message").getAsString()
                : (this.welcomeLeaveConfig.has("welcome") ? this.welcomeLeaveConfig.get("welcome").getAsString()
                        : "&eWelcome %playername% to the server for the first time!");

        this.cachedJoinMessage = this.welcomeLeaveConfig.has("join_message")
                ? this.welcomeLeaveConfig.get("join_message").getAsString()
                : "&e%playername% joined the game.";

        this.cachedLeaveMessage = this.welcomeLeaveConfig.has("leave_message")
                ? this.welcomeLeaveConfig.get("leave_message").getAsString()
                : (this.welcomeLeaveConfig.has("goodbye") ? this.welcomeLeaveConfig.get("goodbye").getAsString()
                        : "&e%playername% left the game.");
    }

    public void reloadConfigs() {
        loadConfigs();
    }

    private JsonObject loadConfig(String fileName) {
        Path file = configDir.resolve(fileName);
        if (!Files.exists(file)) {
            LOGGER.at(Level.INFO).log("Config " + fileName + " not found, creating default.");
            copyResource(fileName, file);
        }

        try (java.io.Reader reader = Files.newBufferedReader(file)) {
            return gson.fromJson(reader, JsonObject.class);
        } catch (IOException e) {
            LOGGER.at(Level.SEVERE).log("Failed to load config: " + fileName, e);
            return new JsonObject();
        }
    }

    private void copyResource(String resourceName, Path target) {
        try (java.io.InputStream in = getClass().getClassLoader().getResourceAsStream(resourceName)) {
            if (in == null) {
                LOGGER.at(Level.SEVERE).log("Resource " + resourceName + " not found!");
                return;
            }
            Files.copy(in, target);
        } catch (IOException e) {
            LOGGER.at(Level.SEVERE).log("Failed to copy resource: " + resourceName, e);
        }
    }

    public void saveScheduled() {
        saveConfig("scheduled.json", scheduledConfig);
    }

    public void saveJoinedPlayers() {
        saveConfig("joined_players.json", joinedPlayersConfig);
    }

    private void saveConfig(String fileName, JsonObject json) {
        Path file = configDir.resolve(fileName);
        try (java.io.Writer writer = Files.newBufferedWriter(file)) {
            gson.toJson(json, writer);
        } catch (IOException e) {
            LOGGER.at(Level.SEVERE).log("Failed to save config: " + fileName, e);
        }
    }

    public String getFirstJoinMessage() {
        return cachedFirstJoinMessage;
    }

    public String getJoinMessage() {
        return cachedJoinMessage;
    }

    public String getLeaveMessage() {
        return cachedLeaveMessage;
    }

    public JsonObject getWelcomeLeaveConfig() {
        return welcomeLeaveConfig;
    }

    public JsonObject getChatFormatConfig() {
        return chatFormatConfig;
    }

    public JsonObject getScheduledConfig() {
        return scheduledConfig;
    }

    public JsonObject getJoinedPlayersConfig() {
        return joinedPlayersConfig;
    }

    public boolean isDebugMode() {
        // Check debug
        return welcomeLeaveConfig != null && welcomeLeaveConfig.has("debug")
                && welcomeLeaveConfig.get("debug").getAsBoolean();
    }
}
