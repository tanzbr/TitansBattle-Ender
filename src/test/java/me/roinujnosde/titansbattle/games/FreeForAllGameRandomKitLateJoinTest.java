package me.roinujnosde.titansbattle.games;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.managers.GameManager;
import me.roinujnosde.titansbattle.types.GameConfiguration;
import me.roinujnosde.titansbattle.types.Kit;
import me.roinujnosde.titansbattle.types.Warrior;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FreeForAllGameRandomKitLateJoinTest {

    @Test
    void setKitAppliesSelectedRandomKitWhenUseKitsIsDisabled() throws Exception {
        GameConfiguration config = mock(GameConfiguration.class);
        when(config.isRandomKitsEnabled()).thenReturn(true);
        when(config.isUseKits()).thenReturn(false);

        TestableFreeForAllGame game = newGame(config);
        Kit selectedKit = mock(Kit.class);
        setField(game, "selectedRandomKit", selectedKit);

        Player player = mock(Player.class);
        when(player.getInventory()).thenReturn(mock(PlayerInventory.class));
        Warrior warrior = mock(Warrior.class);
        when(warrior.toOnlinePlayer()).thenReturn(player);

        invokeSetKit(game, warrior);

        verify(selectedKit).set(player);
    }

    @Test
    void applyRandomKitStoresSelectedKitForLateJoiners() throws Exception {
        GameConfiguration config = mock(GameConfiguration.class);
        when(config.isRandomKitsEnabled()).thenReturn(true);

        TestableFreeForAllGame game = newGame(config);
        Kit selectedKit = mock(Kit.class);

        invokeApplyRandomKit(game, selectedKit);

        assertSame(selectedKit, getField(game, "selectedRandomKit"));
    }

    private TestableFreeForAllGame newGame(GameConfiguration config) {
        TitansBattle plugin = mock(TitansBattle.class);
        when(plugin.getGameManager()).thenReturn(mock(GameManager.class));
        return new TestableFreeForAllGame(plugin, config);
    }

    private void invokeSetKit(FreeForAllGame game, Warrior warrior) throws Exception {
        Method method = FreeForAllGame.class.getDeclaredMethod("setKit", Warrior.class);
        method.setAccessible(true);
        method.invoke(game, warrior);
    }

    private void invokeApplyRandomKit(FreeForAllGame game, Kit kit) throws Exception {
        Method method = FreeForAllGame.class.getDeclaredMethod("applyRandomKit", Kit.class);
        method.setAccessible(true);
        method.invoke(game, kit);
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

    private static class TestableFreeForAllGame extends FreeForAllGame {

        private TestableFreeForAllGame(TitansBattle plugin, GameConfiguration config) {
            super(plugin, config);
        }
    }
}
