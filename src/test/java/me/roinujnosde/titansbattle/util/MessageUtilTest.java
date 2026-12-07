package me.roinujnosde.titansbattle.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageUtilTest {

    @Test
    void legacyAmpersandColorsAreParsed() {
        Component component = MessageUtil.parse("&aOnline &4Gladiador");

        assertFalse(MessageUtil.looksLikeMiniMessage("&aOnline"));
        assertTrue(MessageUtil.toLegacy(component).contains("Gladiador"));
    }

    @Test
    void miniMessageTagsAreParsed() {
        Component component = MessageUtil.parse("<dark_red><bold>Gladiador</bold></dark_red>");

        assertTrue(MessageUtil.looksLikeMiniMessage("<dark_red><bold>Gladiador</bold></dark_red>"));
        assertEquals(TextDecoration.State.TRUE, component.decorations().get(TextDecoration.BOLD));
    }

    @Test
    void miniGladRedAccentIsParsed() {
        Component component = MessageUtil.parse("<red><bold>MiniGlad</bold></red>");

        assertEquals(NamedTextColor.RED, component.color());
    }

    @Test
    void messageFormatRunsBeforeParsing() {
        String legacy = MessageUtil.formatAndToLegacy("<gray>Início em</gray> <white>{0}s</white>", 30);

        assertTrue(legacy.contains("30"));
        assertFalse(legacy.contains("{0}"));
    }

    @Test
    void plainTextStripsFormatting() {
        String plain = MessageUtil.toPlain(MessageUtil.parse("<dark_red><bold>Gladiador</bold></dark_red>"));

        assertEquals("Gladiador", plain);
    }

    @Test
    void legacyRoundTripUsesSectionCodes() {
        String legacy = MessageUtil.toLegacy(MessageUtil.parse("&4&lGLADIADOR"));

        assertTrue(legacy.contains("GLADIADOR"));
        assertTrue(legacy.contains("§"));
    }

    @Test
    void mixedLegacyAndMiniMessageTagsAreParsed() {
        String text = "§8»§r §7Clãs participando:§r §b(12)§r §8- XZX, "
                + "<b><gradient:#660101:#4D0000><b>HWL</b></gradient></b>, HAWE";

        Component component = MessageUtil.parse(text);

        assertTrue(MessageUtil.toPlain(component).contains("HWL"));
        assertTrue(MessageUtil.toPlain(component).contains("Clãs participando"));
    }

    @Test
    void mixedAmpersandLegacyAndMiniMessageTagsAreParsed() {
        String text = "&8» &7Clãs: &b(12) &8- Alpha, <red><bold>Beta</bold></red>";

        Component component = MessageUtil.parse(text);

        assertTrue(MessageUtil.toPlain(component).contains("Beta"));
        assertTrue(MessageUtil.toPlain(component).contains("Alpha"));
    }
}
