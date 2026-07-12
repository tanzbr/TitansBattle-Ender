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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TBExpansionPlaceholderTest {

    @Test
    void gladiadorPlaceholdersShowRunningEventState() {
        Game game = mock(Game.class);
        when(game.getParticipants()).thenReturn(Collections.nCopies(3, mock(Warrior.class)));
        when(game.isBattle()).thenReturn(true);

        TBExpansion expansion = expansionWith(Optional.of(game), Collections.emptyList());

        assertEquals("<yellow>3 jogadores", expansion.onRequest(null, "gladiador_next"));
        assertEquals("\u1d07\u1d0d \u1d00\u0274\u1d05\u1d00\u1d0d\u1d07\u0274\u1d1b\u1d0f",
                expansion.onRequest(null, "gladiador_status"));
    }

    @Test
    void gladiadorStatusIsEmptyWithoutRunningEvent() {
        TBExpansion expansion = expansionWith(Optional.empty(), Collections.emptyList());

        assertEquals("", expansion.onRequest(null, "gladiador_status"));
    }

    @Test
    void gladiadorStatusShowsStartingWhenBattleIsNotActive() {
        Game game = mock(Game.class);

        assertEquals("\u026a\u0274\u026a\u1d04\u026a\u1d00\u0274\u1d05\u1d0f", TBExpansion.getGladiadorStatus(game));
    }

    @Test
    void gladiadorStatusShowsInProgressWhenBattleIsActive() {
        Game game = mock(Game.class);
        when(game.isBattle()).thenReturn(true);

        assertEquals("\u1d07\u1d0d \u1d00\u0274\u1d05\u1d00\u1d0d\u1d07\u0274\u1d1b\u1d0f", TBExpansion.getGladiadorStatus(game));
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
