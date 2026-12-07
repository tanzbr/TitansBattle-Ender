package me.roinujnosde.titansbattle.clans;

import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.games.Game;
import me.roinujnosde.titansbattle.managers.DatabaseManager;
import me.roinujnosde.titansbattle.managers.GameManager;
import me.roinujnosde.titansbattle.types.Warrior;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClanJoinContinuationServiceTest {

    private final UUID playerUuid = UUID.randomUUID();

    @AfterEach
    void clearPendingJoins() throws Exception {
        pendingJoins().clear();
    }

    @Test
    void scheduleAndConsumeRoundTrip() {
        BaseGame game = mock(BaseGame.class);
        ClanJoinContinuationService.schedule(playerUuid, game);

        Optional<BaseGame> consumed = ClanJoinContinuationService.consume(playerUuid);

        assertTrue(consumed.isPresent());
        assertEquals(game, consumed.get());
        assertTrue(ClanJoinContinuationService.consume(playerUuid).isEmpty());
    }

    @Test
    void clearRemovesPendingJoin() {
        BaseGame game = mock(BaseGame.class);
        ClanJoinContinuationService.schedule(playerUuid, game);

        ClanJoinContinuationService.clear(playerUuid);

        assertTrue(ClanJoinContinuationService.consume(playerUuid).isEmpty());
    }

    @Test
    void tryCompleteJoinJoinsWhenGameIsStillActive() {
        TitansBattle plugin = mock(TitansBattle.class);
        GameManager gameManager = mock(GameManager.class);
        DatabaseManager databaseManager = mock(DatabaseManager.class);
        Game game = mock(Game.class);
        Player player = mock(Player.class);
        Warrior warrior = mock(Warrior.class);

        when(player.getUniqueId()).thenReturn(playerUuid);
        when(player.isOnline()).thenReturn(true);
        when(plugin.getGameManager()).thenReturn(gameManager);
        when(gameManager.getCurrentGame()).thenReturn(Optional.of(game));
        when(plugin.getDatabaseManager()).thenReturn(databaseManager);
        when(databaseManager.getWarrior(player)).thenReturn(warrior);

        ClanJoinContinuationService.schedule(playerUuid, game);
        ClanJoinContinuationService.tryCompleteJoin(plugin, player);

        verify(game).onJoin(warrior);
    }

    @Test
    void tryCompleteJoinDoesNothingWhenNoPendingJoin() {
        TitansBattle plugin = mock(TitansBattle.class);
        GameManager gameManager = mock(GameManager.class);
        Game game = mock(Game.class);
        Player player = mock(Player.class);

        when(player.getUniqueId()).thenReturn(playerUuid);
        when(plugin.getGameManager()).thenReturn(gameManager);
        when(gameManager.getCurrentGame()).thenReturn(Optional.of(game));

        ClanJoinContinuationService.tryCompleteJoin(plugin, player);

        verify(game, never()).onJoin(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void tryCompleteJoinRejectsWhenGameIsNoLongerActive() {
        TitansBattle plugin = mock(TitansBattle.class);
        GameManager gameManager = mock(GameManager.class);
        BaseGame game = mock(BaseGame.class);
        Player player = mock(Player.class);

        when(player.getUniqueId()).thenReturn(playerUuid);
        when(player.isOnline()).thenReturn(true);
        when(plugin.getGameManager()).thenReturn(gameManager);
        when(gameManager.getCurrentGame()).thenReturn(Optional.empty());
        when(plugin.getLang("not-starting-or-started")).thenReturn("not active");

        ClanJoinContinuationService.schedule(playerUuid, game);
        ClanJoinContinuationService.tryCompleteJoin(plugin, player);

        verify(game, never()).onJoin(org.mockito.ArgumentMatchers.any());
        verify(player).sendMessage("not active");
    }

    @SuppressWarnings("unchecked")
    private static ConcurrentMap<UUID, BaseGame> pendingJoins() throws Exception {
        Field field = ClanJoinContinuationService.class.getDeclaredField("PENDING_JOINS");
        field.setAccessible(true);
        return (ConcurrentMap<UUID, BaseGame>) field.get(null);
    }
}
