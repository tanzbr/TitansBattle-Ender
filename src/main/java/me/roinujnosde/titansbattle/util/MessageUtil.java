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
            return MINI_MESSAGE.deserialize(text);
        }
        return LEGACY_AMPERSAND.deserialize(text);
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
