package me.roinujnosde.titansbattle.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.text.MessageFormat;
import java.util.regex.Pattern;

public final class MessageUtil {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY_AMPERSAND = LegacyComponentSerializer.legacyAmpersand();
    private static final LegacyComponentSerializer LEGACY_SECTION = LegacyComponentSerializer.legacySection();
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final Pattern MINI_MESSAGE_TAG = Pattern.compile("<[^<>]+>");
    private static final Pattern LEGACY_FORMATTING = Pattern.compile("(?i)[§&][0-9a-fk-orx]");

    private MessageUtil() {
    }

    public static @NotNull String format(@Nullable String template, Object... args) {
        if (template == null || template.isEmpty()) {
            return "";
        }
        return MessageFormat.format(template, args);
    }

    public static boolean looksLikeMiniMessage(@NotNull String text) {
        return MINI_MESSAGE_TAG.matcher(text).find();
    }

    public static @NotNull Component parse(@NotNull String text) {
        if (looksLikeMiniMessage(text)) {
            if (hasLegacyFormatting(text)) {
                text = convertLegacyFormattingToMiniMessage(text);
            }
            return MINI_MESSAGE.deserialize(text);
        }
        if (text.indexOf('§') >= 0) {
            return LEGACY_SECTION.deserialize(text);
        }
        return LEGACY_AMPERSAND.deserialize(text);
    }

    private static boolean hasLegacyFormatting(@NotNull String text) {
        return LEGACY_FORMATTING.matcher(text).find();
    }

    private static @NotNull String convertLegacyFormattingToMiniMessage(@NotNull String text) {
        StringBuilder result = new StringBuilder(text.length() + 32);
        for (int i = 0; i < text.length(); i++) {
            char marker = text.charAt(i);
            if (marker != '§' && marker != '&') {
                result.append(marker);
                continue;
            }
            if (i + 1 >= text.length()) {
                result.append(marker);
                continue;
            }
            char code = Character.toLowerCase(text.charAt(i + 1));
            if (code == 'x' && marker == '§') {
                String hexColor = tryReadHexColor(text, i);
                if (hexColor != null) {
                    result.append('<').append(hexColor).append('>');
                    i += 13;
                    continue;
                }
            }
            String tag = legacyCodeToMiniMessageTag(code);
            if (tag != null) {
                result.append(tag);
                i++;
                continue;
            }
            result.append(marker);
        }
        return result.toString();
    }

    private static @Nullable String tryReadHexColor(@NotNull String text, int markerIndex) {
        if (markerIndex + 13 >= text.length()) {
            return null;
        }
        StringBuilder hex = new StringBuilder("#");
        for (int offset = 2; offset <= 12; offset += 2) {
            if (text.charAt(markerIndex + offset) != '§') {
                return null;
            }
            hex.append(text.charAt(markerIndex + offset + 1));
        }
        return hex.length() == 7 ? hex.toString() : null;
    }

    private static @Nullable String legacyCodeToMiniMessageTag(char code) {
        return switch (code) {
            case '0' -> "<black>";
            case '1' -> "<dark_blue>";
            case '2' -> "<dark_green>";
            case '3' -> "<dark_aqua>";
            case '4' -> "<dark_red>";
            case '5' -> "<dark_purple>";
            case '6' -> "<gold>";
            case '7' -> "<gray>";
            case '8' -> "<dark_gray>";
            case '9' -> "<blue>";
            case 'a' -> "<green>";
            case 'b' -> "<aqua>";
            case 'c' -> "<red>";
            case 'd' -> "<light_purple>";
            case 'e' -> "<yellow>";
            case 'f' -> "<white>";
            case 'k' -> "<obfuscated>";
            case 'l' -> "<bold>";
            case 'm' -> "<strikethrough>";
            case 'n' -> "<underlined>";
            case 'o' -> "<italic>";
            case 'r' -> "<reset>";
            default -> null;
        };
    }

    public static @NotNull String toLegacy(@NotNull Component component) {
        return LEGACY_SECTION.serialize(component);
    }

    public static @NotNull String toPlain(@NotNull Component component) {
        return PLAIN.serialize(component);
    }

    public static @NotNull String formatAndToLegacy(@Nullable String template, Object... args) {
        return toLegacy(parse(format(template, args)));
    }

    public static @NotNull Component formatAndParse(@Nullable String template, Object... args) {
        return parse(format(template, args));
    }
}
