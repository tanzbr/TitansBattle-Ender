package me.roinujnosde.titansbattle.games;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.managers.GameManager;
import me.roinujnosde.titansbattle.types.GameConfiguration;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FreeForAllGameDeathmatchCageTest {

    @Test
    void releasingDeathmatchCageStartsBattleButKeepsCageSpawnAndBlocks() throws Exception {
        TestableFreeForAllGame game = newGame();
        Location cageBlock = new Location(null, 1.0, 64.0, 1.0);
        Location cageSpawn = new Location(null, 0.5, 65.0, 0.5);

        deathmatchCageBlocks(game).add(cageBlock);
        setField(game, "deathmatchCageSpawn", cageSpawn);
        setField(game, "deathmatchStarted", true);

        releaseDeathmatchCage(game);

        assertTrue(game.isBattle());
        assertEquals("deathmatch_cage_released", game.lastBroadcastKey);
        assertTrue(deathmatchCageBlocks(game).contains(cageBlock));
        assertSame(cageSpawn, getField(game, "deathmatchCageSpawn"));
    }

    @Test
    void deathmatchCageIsActiveOnlyAfterDeathmatchStartsWithCageSpawn() throws Exception {
        TestableFreeForAllGame game = newGame();

        assertFalse(game.isDeathmatchCageActive());

        setField(game, "deathmatchStarted", true);
        assertFalse(game.isDeathmatchCageActive());

        setField(game, "deathmatchCageSpawn", new Location(null, 0.5, 65.0, 0.5));
        assertTrue(game.isDeathmatchCageActive());
    }

    private TestableFreeForAllGame newGame() {
        TitansBattle plugin = mock(TitansBattle.class);
        when(plugin.getGameManager()).thenReturn(mock(GameManager.class));
        return new TestableFreeForAllGame(plugin, new GameConfiguration());
    }

    @SuppressWarnings("unchecked")
    private Set<Location> deathmatchCageBlocks(FreeForAllGame game) throws Exception {
        return (Set<Location>) getField(game, "deathmatchCageBlocks");
    }

    private Object getField(FreeForAllGame game, String name) throws Exception {
        Field field = FreeForAllGame.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(game);
    }

    private void setField(FreeForAllGame game, String name, Object value) throws Exception {
        Field field = FreeForAllGame.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(game, value);
    }

    private void releaseDeathmatchCage(FreeForAllGame game) throws Exception {
        Method method = FreeForAllGame.class.getDeclaredMethod("releaseDeathmatchCage");
        method.setAccessible(true);
        method.invoke(game);
    }

    private static class TestableFreeForAllGame extends FreeForAllGame {

        private String lastBroadcastKey;

        private TestableFreeForAllGame(TitansBattle plugin, GameConfiguration config) {
            super(plugin, config);
        }

        @Override
        public void broadcastKey(String key, Object... args) {
            lastBroadcastKey = key;
        }
    }
}
