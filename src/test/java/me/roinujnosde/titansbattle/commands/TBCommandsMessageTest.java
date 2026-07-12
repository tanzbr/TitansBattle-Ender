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
        String source = readCommandsSource();

        assertFalse(source.contains("\"\u00C2\u00A7cPara sair, use /gladiador sair\""),
                "Spectator actionbar must not include the mojibake prefix before the color code");
        assertTrue(source.contains("\"\u00A7cPara sair, use /gladiador sair\""),
                "Spectator actionbar should start directly with the red color code");
    }

    @Test
    void leaveCommandHandlesPlayersOutsideGames() throws IOException {
        String source = readCommandsSource();

        assertTrue(source.contains("BaseGame game = plugin.getBaseGameFrom(sender);"),
                "Leave command should keep the game lookup nullable");
        assertTrue(source.contains("if (game == null)"),
                "Leave command should handle players that are not participating");
        assertTrue(source.contains("sender.sendMessage(plugin.getLang(\"not_participating\"));"),
                "Leave command should tell the player they are not participating");
    }

    @Test
    void eligibleCacheAndAsyncPathsJoinAfterEligibilityCheck() throws IOException {
        String source = readCommandsSource();

        assertTrue(source.contains("joinIfRegisteredLongEnough("),
                "Join must go through eligibility check");
        assertTrue(source.contains("PlayerEventEligibilityService.getCachedEligibility"),
                "Join must consult eligibility cache");
        assertTrue(source.contains("requestedGame.onJoin(databaseManager.getWarrior(player))"),
                "Eligible async path must join after eligibility lookup");
        assertTrue(source.contains("game.onJoin(databaseManager.getWarrior(player))"),
                "Cached eligible path must join directly");
    }

    private String readCommandsSource() throws IOException {
        return Files.readString(Path.of(
                "src/main/java/me/roinujnosde/titansbattle/commands/TBCommands.java"),
                StandardCharsets.UTF_8);
    }
}
