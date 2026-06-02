package me.roinujnosde.titansbattle.hooks.papi;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.games.Game;
import me.roinujnosde.titansbattle.managers.ConfigManager;
import me.roinujnosde.titansbattle.managers.GameManager;
import me.roinujnosde.titansbattle.types.Event;
import me.roinujnosde.titansbattle.types.Warrior;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TBExpansionPlaceholderTest {

    @Test
    void gladiadorPlaceholdersShowRunningEventState() {
        Game game = mock(Game.class);
        when(game.getParticipants()).thenReturn(Collections.nCopies(3, mock(Warrior.class)));

        TBExpansion expansion = expansionWith(Optional.of(game), Collections.emptyList());

        assertEquals("<gray>3 jogadores", expansion.onRequest(null, "gladiador_next"));
        assertTrue(List.of(
                "<yellow>ᴇᴍ ᴀɴᴅᴀᴍᴇɴᴛᴏ",
                "<aqua>ᴇᴍ ᴀɴᴅᴀᴍᴇɴᴛᴏ",
                "<light_purple>ᴇᴍ ᴀɴᴅᴀᴍᴇɴᴛᴏ").contains(expansion.onRequest(null, "gladiador_status")));
    }

    @Test
    void gladiadorStatusIsEmptyWithoutRunningEvent() {
        TBExpansion expansion = expansionWith(Optional.empty(), Collections.emptyList());

        assertEquals("", expansion.onRequest(null, "gladiador_status"));
    }

    @Test
    void gladiadorStatusColorAlternatesEverySecond() {
        assertEquals("<yellow>ᴇᴍ ᴀɴᴅᴀᴍᴇɴᴛᴏ", TBExpansion.getGladiadorStatus(0));
        assertEquals("<aqua>ᴇᴍ ᴀɴᴅᴀᴍᴇɴᴛᴏ", TBExpansion.getGladiadorStatus(1000));
        assertEquals("<light_purple>ᴇᴍ ᴀɴᴅᴀᴍᴇɴᴛᴏ", TBExpansion.getGladiadorStatus(2000));
        assertEquals("<yellow>ᴇᴍ ᴀɴᴅᴀᴍᴇɴᴛᴏ", TBExpansion.getGladiadorStatus(3000));
    }

    @Test
    void gladiadorNextUsesNearestScheduledEventAndFormatsDuration() {
        TBExpansion expansion = expansionWith(Optional.empty(), List.of(
                event("MiniGlad-Nethpot", 10_930_000L),
                event("Gladiador-Nethpot", 10_930_000L),
                event("gladiador-cpvp", 18_000_000L)));

        assertEquals("<gray>Próximo em 3h 2m 10s", expansion.onRequest(null, "gladiador_next"));
    }

    @Test
    void gladiadorNextUsesMiniGladWhenItIsTheNextScheduledEvent() {
        TBExpansion expansion = expansionWith(Optional.empty(), List.of(
                event("MiniGlad-Maces", 10_000L),
                event("Gladiador-SMP", 97L * 60L * 60L * 1000L)));

        assertEquals("<gray>Próximo em 10s", expansion.onRequest(null, "gladiador_next"));
    }

    @Test
    void gladiadorNextOmitsZeroHourAndMinuteButKeepsSeconds() {
        TBExpansion expansion = expansionWith(Optional.empty(), List.of(event("gladiador", 10_000L)));

        assertEquals("<gray>Próximo em 10s", expansion.onRequest(null, "gladiador_next"));
    }

    @Test
    void gladiadorNextIsEmptyWhenNoEventIsScheduled() {
        TBExpansion expansion = expansionWith(Optional.empty(), Collections.emptyList());

        assertEquals("", expansion.onRequest(null, "gladiador_next"));
    }

    private static TBExpansion expansionWith(Optional<Game> currentGame, List<Event> events) {
        TitansBattle plugin = mock(TitansBattle.class);
        GameManager gameManager = mock(GameManager.class);
        ConfigManager configManager = new ConfigManager();
        configManager.getEvents().addAll(events);

        when(plugin.getGameManager()).thenReturn(gameManager);
        when(plugin.getConfigManager()).thenReturn(configManager);
        when(gameManager.getCurrentGame()).thenReturn(currentGame);

        return new TBExpansion(plugin);
    }

    private static Event event(String gameName, long delay) {
        return new Event(gameName, Event.Frequency.DAILY, 0, 0, 0) {
            @Override
            public long getDelay() {
                return delay;
            }
        };
    }
}
