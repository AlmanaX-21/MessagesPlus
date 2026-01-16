package me.almana.messagesplus.utils;

import com.hypixel.hytale.protocol.FormattedMessage;
import com.hypixel.hytale.protocol.MaybeBool;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nonnull;

public class MessageUtils {

    public static boolean hasPermission(PlayerRef player, String permission) {
        return PermissionsModule.get().hasPermission(player.getUuid(), permission);
    }

    private static final Pattern COLOR_PATTERN = Pattern.compile("(?i)&([0-9a-f])");
    private static final Pattern HEX_PATTERN = Pattern.compile("(?i)&(#(?:[0-9a-fA-F]{3}){1,2})");
    // Combined pattern for parsing
    private static final Pattern FORMAT_PATTERN = Pattern.compile("(?i)&([0-9a-fk-or]|#[0-9a-f]{6})");

    public static FormattedMessage parse(String format, PlayerRef player, String content) {
        String processedFormat = format;
        if (player != null) {
            processedFormat = processedFormat.replace("%playername%", player.getUsername());
            processedFormat = processedFormat.replace("%uuid%", player.getUuid().toString());
        }

        // State tracking
        StyleState state = new StyleState();
        List<FormattedMessage> children = new ArrayList<>();

        if (content != null && processedFormat.contains("%message%")) {
            String[] parts = processedFormat.split("%message%", -1);

            // Parse first part
            parseSegment(parts[0], state, children);

            // Add content as literal (inheriting current state)
            // We do NOT parse colors in content
            if (!content.isEmpty()) {
                children.add(createNode(content, state));
            }

            // Parse remaining parts (if any) - usually just one suffix
            for (int i = 1; i < parts.length; i++) {
                parseSegment(parts[i], state, children);
                // If there are multiple %message% tokens, we might want to insert content
                // again?
                // For now, let's assume standard behavior of just continuing.
                // If we wanted to support multiple %message% we'd add content between every
                // part.
                if (i < parts.length - 1) {
                    if (!content.isEmpty()) {
                        children.add(createNode(content, state));
                    }
                }
            }
        } else {
            // No content placeholder, just parse the whole thing (or content is null)
            String textToParse = processedFormat;
            if (content != null) {
                // If content exists but %message% matches nothing, maybe we should just append
                // it?
                // Or maybe the user didn't want the message shown?
                // ColorFormat usually mandates %message%. If missing, we assume it's
                // intentional.
                // But for safety, let's just parse the format.
            }
            parseSegment(textToParse, state, children);
        }

        FormattedMessage root = new FormattedMessage();
        root.rawText = "";
        root.children = children.toArray(new FormattedMessage[0]);
        return root;
    }

    public static FormattedMessage parse(String text, PlayerRef player) {
        return parse(text, player, null);
    }

    public static FormattedMessage parse(String text) {
        return parse(text, null, null);
    }

    private static void parseSegment(String text, StyleState state, List<FormattedMessage> children) {
        Matcher matcher = FORMAT_PATTERN.matcher(text);
        int lastIndex = 0;

        while (matcher.find()) {
            if (matcher.start() > lastIndex) {
                String segment = text.substring(lastIndex, matcher.start());
                children.add(createNode(segment, state));
            }

            String code = matcher.group(1).toLowerCase();
            updateState(state, code);
            lastIndex = matcher.end();
        }

        if (lastIndex < text.length()) {
            children.add(createNode(text.substring(lastIndex), state));
        }
    }

    private static void updateState(StyleState state, String code) {
        if (code.startsWith("#")) {
            state.color = code;
        } else {
            char c = code.charAt(0);
            if (isColor(c)) {
                state.color = mapLegacyColorToHex(c);
                state.resetStyles();
            } else if (isFormat(c)) {
                switch (c) {
                    case 'l' -> state.bold = MaybeBool.True;
                    case 'o' -> state.italic = MaybeBool.True;
                    case 'n' -> state.underlined = MaybeBool.True;
                    case 'r' -> state.reset();
                }
            }
        }
    }

    private static FormattedMessage createNode(String text, StyleState state) {
        FormattedMessage node = new FormattedMessage();
        node.rawText = text;
        node.color = state.color;
        node.bold = state.bold;
        node.italic = state.italic;
        node.underlined = state.underlined;
        node.monospace = state.monospace;
        return node;
    }

    private static class StyleState {
        String color = null;
        MaybeBool bold = MaybeBool.Null;
        MaybeBool italic = MaybeBool.Null;
        MaybeBool underlined = MaybeBool.Null;
        MaybeBool monospace = MaybeBool.Null;

        void resetStyles() {
            bold = MaybeBool.Null;
            italic = MaybeBool.Null;
            underlined = MaybeBool.Null;
            monospace = MaybeBool.Null;
        }

        void reset() {
            color = null;
            resetStyles();
        }
    }

    private static boolean isColor(char c) {
        return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f');
    }

    private static boolean isFormat(char c) {
        return (c >= 'k' && c <= 'o') || c == 'r';
    }

    private static String mapLegacyColorToHex(char code) {
        return switch (code) {
            case '0' -> "#000000";
            case '1' -> "#0000AA";
            case '2' -> "#00AA00";
            case '3' -> "#00AAAA";
            case '4' -> "#AA0000";
            case '5' -> "#AA00AA";
            case '6' -> "#FFAA00";
            case '7' -> "#AAAAAA";
            case '8' -> "#555555";
            case '9' -> "#5555FF";
            case 'a' -> "#55FF55";
            case 'b' -> "#55FFFF";
            case 'c' -> "#FF5555";
            case 'd' -> "#FF55FF";
            case 'e' -> "#FFFF55";
            case 'f' -> "#FFFFFF";
            default -> null;
        };
    }
}
