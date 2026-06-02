package me.roinujnosde.titansbattle.listeners;

import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.BaseGameConfiguration;
import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.events.PlayerJoinGameEvent;
import me.roinujnosde.titansbattle.managers.ConfigManager;
import me.roinujnosde.titansbattle.types.Warrior;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JoinGameListenerTest {

    private TitansBattle previousInstance;

    @AfterEach
    void restorePluginInstance() {
        setPluginInstance(previousInstance);
    }

    @Test
    void allowsPlayerWithItemsWhenWorldSkipsEmptyInventoryCheck() {
        JoinGameListener listener = new JoinGameListener(pluginWithSkippedWorlds(List.of("spawn")));
        PlayerJoinGameEvent event = joinEvent(true, "spawn", true);

        listener.inventoryCheck(event);

        assertFalse(event.isCancelled());
    }

    @Test
    void cancelsPlayerWithItemsWhenWorldIsNotConfiguredToSkipEmptyInventoryCheck() {
        JoinGameListener listener = new JoinGameListener(pluginWithSkippedWorlds(List.of("spawn")));
        PlayerJoinGameEvent event = joinEvent(true, "world", true);

        listener.inventoryCheck(event);

        assertTrue(event.isCancelled());
    }

    @Test
    void emptySkippedWorldListPreservesInventoryCheck() {
        JoinGameListener listener = new JoinGameListener(pluginWithSkippedWorlds(Collections.emptyList()));
        PlayerJoinGameEvent event = joinEvent(true, "spawn", true);

        listener.inventoryCheck(event);

        assertTrue(event.isCancelled());
    }

    private TitansBattle pluginWithSkippedWorlds(List<String> skippedWorlds) {
        TitansBattle plugin = mock(TitansBattle.class);
        ConfigManager configManager = mock(ConfigManager.class);
        when(configManager.isDebug()).thenReturn(false);
        when(configManager.getSkipEmptyInventoryCheckWorlds()).thenReturn(skippedWorlds);
        when(plugin.getConfigManager()).thenReturn(configManager);
        previousInstance = getPluginInstance();
        setPluginInstance(plugin);
        return plugin;
    }

    private PlayerJoinGameEvent joinEvent(boolean useKits, String worldName, boolean inventoryHasItems) {
        BaseGame game = mock(BaseGame.class);
        BaseGameConfiguration config = mock(BaseGameConfiguration.class);
        when(config.isUseKits()).thenReturn(useKits);
        when(game.getConfig()).thenReturn(config);
        return new PlayerJoinGameEvent(mock(Warrior.class), player(worldName, inventoryHasItems), game);
    }

    private Player player(String worldName, boolean inventoryHasItems) {
        Player player = mock(Player.class);
        PlayerInventory inventory = mock(PlayerInventory.class);
        World world = mock(World.class);
        when(world.getName()).thenReturn(worldName);
        when(player.getWorld()).thenReturn(world);
        when(player.getInventory()).thenReturn(inventory);
        when(inventory.getArmorContents()).thenReturn(new ItemStack[0]);
        ItemStack[] contents = inventoryHasItems
                ? new ItemStack[] { item(Material.STONE) }
                : new ItemStack[0];
        when(inventory.getContents()).thenReturn(contents);
        return player;
    }

    private ItemStack item(Material material) {
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(material);
        return item;
    }

    private TitansBattle getPluginInstance() {
        try {
            Field field = TitansBattle.class.getDeclaredField("instance");
            field.setAccessible(true);
            return (TitansBattle) field.get(null);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void setPluginInstance(TitansBattle plugin) {
        try {
            Field field = TitansBattle.class.getDeclaredField("instance");
            field.setAccessible(true);
            field.set(null, plugin);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
