package me.roinujnosde.titansbattle.commands;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TBCommandsMessageTest {

    @Test
    void spectatorActionBarUsesSectionSignWithoutMojibakePrefix() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/me/roinujnosde/titansbattle/commands/TBCommands.java"),
                StandardCharsets.UTF_8);

        assertFalse(source.contains("\"\u00C2\u00A7cPara sair, use /gladiador sair\""),
                "Spectator actionbar must not include the mojibake prefix before the color code");
        assertTrue(source.contains("\"\u00A7cPara sair, use /gladiador sair\""),
                "Spectator actionbar should start directly with the red color code");
    }
}
