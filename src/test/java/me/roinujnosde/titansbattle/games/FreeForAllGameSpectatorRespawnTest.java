package me.roinujnosde.titansbattle.games;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.commands.TBCommands;
import me.roinujnosde.titansbattle.managers.GameManager;
import me.roinujnosde.titansbattle.types.GameConfiguration;
import me.roinujnosde.titansbattle.types.Warrior;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FreeForAllGameSpectatorRespawnTest {

    @Test
    void spectatorRespawnLocationIsClonedAndConsumed() {
        FreeForAllGame game = newGame();
        Warrior warrior = mock(Warrior.class);
        when(warrior.getUniqueId()).thenReturn(UUID.randomUUID());

        Location deathLocation = new Location(null, 10.5, 64.0, -2.5, 90.0f, 20.0f);

        game.saveSpectatorRespawnLocation(warrior, deathLocation);
        deathLocation.setX(99.0);

        Location savedLocation = game.getSpectatorRespawnLocation(warrior);
        assertEquals(10.5, savedLocation.getX());
        assertEquals(64.0, savedLocation.getY());
        assertEquals(-2.5, savedLocation.getZ());
        assertEquals(90.0f, savedLocation.getYaw());
        assertEquals(20.0f, savedLocation.getPitch());

        Location consumedLocation = game.consumeSpectatorRespawnLocation(warrior);
        assertEquals(10.5, consumedLocation.getX());
        assertNull(game.getSpectatorRespawnLocation(warrior));
    }

    @Test
    void spectatorRespawnLocationIsAvailableAfterGameStateIsCleared() {
        FreeForAllGame game = newGame();
        Warrior warrior = mock(Warrior.class);
        UUID uuid = UUID.randomUUID();
        when(warrior.getUniqueId()).thenReturn(uuid);

        Location deathLocation = new Location(null, 20.0, 70.0, 5.0, 180.0f, 0.0f);

        game.saveSpectatorRespawnLocation(warrior, deathLocation);
        deathLocation.setZ(99.0);

        Location pendingLocation = TBCommands.consumePendingSpectatorRespawnLocation(uuid);
        assertNotNull(pendingLocation);
        assertEquals(20.0, pendingLocation.getX());
        assertEquals(70.0, pendingLocation.getY());
        assertEquals(5.0, pendingLocation.getZ());
        assertEquals(180.0f, pendingLocation.getYaw());
        assertEquals(0.0f, pendingLocation.getPitch());
        assertNull(TBCommands.consumePendingSpectatorRespawnLocation(uuid));
    }

    private FreeForAllGame newGame() {
        TitansBattle plugin = mock(TitansBattle.class);
        when(plugin.getGameManager()).thenReturn(mock(GameManager.class));
        return new FreeForAllGame(plugin, new GameConfiguration());
    }
}
