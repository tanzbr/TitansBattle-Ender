package me.roinujnosde.titansbattle.listeners;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.games.FreeForAllGame;
import me.roinujnosde.titansbattle.managers.DatabaseManager;
import me.roinujnosde.titansbattle.managers.GameManager;
import me.roinujnosde.titansbattle.types.GameConfiguration;
import me.roinujnosde.titansbattle.types.Warrior;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BlockUpdateListenerTest {

    @Test
    void cancelsBreakOfProtectedCageBlockEvenWhenBlockBreakIsAllowed() {
        Player player = mock(Player.class);
        Warrior warrior = mock(Warrior.class);
        Location location = new Location(null, 1, 64, 1);
        Block block = blockAt(location);
        FreeForAllGame game = mock(FreeForAllGame.class);
        GameConfiguration config = mock(GameConfiguration.class);
        TitansBattle plugin = pluginFor(player, warrior, game);
        BlockUpdateListener listener = new BlockUpdateListener(plugin);

        when(game.isInBattle(warrior)).thenReturn(true);
        when(game.isProtectedCageBlock(location)).thenReturn(true);
        when(game.getConfig()).thenReturn(config);
        when(config.isAllowBlockBreak()).thenReturn(true);

        BlockBreakEvent event = new BlockBreakEvent(block, player);
        listener.onBreak(event);

        assertTrue(event.isCancelled());
    }

    @Test
    void cancelsWaterBucketDuringPreparationWhenBuildIsEnabled() {
        Player player = mock(Player.class);
        Warrior warrior = mock(Warrior.class);
        FreeForAllGame game = mock(FreeForAllGame.class);
        GameConfiguration config = mock(GameConfiguration.class);
        TitansBattle plugin = pluginFor(player, warrior, game);
        BlockUpdateListener listener = new BlockUpdateListener(plugin);
        PlayerBucketEmptyEvent event = mock(PlayerBucketEmptyEvent.class);

        when(event.getPlayer()).thenReturn(player);
        when(event.getBucket()).thenReturn(Material.WATER_BUCKET);
        when(game.isLobby()).thenReturn(false);
        when(game.isBattle()).thenReturn(false);
        when(game.isParticipant(warrior)).thenReturn(true);
        when(game.getConfig()).thenReturn(config);
        when(config.isAllowBlockPlace()).thenReturn(true);

        listener.onBucketEmpty(event);

        verify(event).setCancelled(true);
    }

    @Test
    void allowsWaterBucketWhenBattleHasStarted() {
        Player player = mock(Player.class);
        Warrior warrior = mock(Warrior.class);
        FreeForAllGame game = mock(FreeForAllGame.class);
        GameConfiguration config = mock(GameConfiguration.class);
        TitansBattle plugin = pluginFor(player, warrior, game);
        BlockUpdateListener listener = new BlockUpdateListener(plugin);
        PlayerBucketEmptyEvent event = mock(PlayerBucketEmptyEvent.class);

        when(event.getPlayer()).thenReturn(player);
        when(event.getBucket()).thenReturn(Material.WATER_BUCKET);
        when(game.isLobby()).thenReturn(false);
        when(game.isBattle()).thenReturn(true);
        when(game.isParticipant(warrior)).thenReturn(true);
        when(game.getConfig()).thenReturn(config);
        when(config.isAllowBlockPlace()).thenReturn(true);

        listener.onBucketEmpty(event);

        verify(event, never()).setCancelled(true);
    }

    @Test
    void cancelsLavaBlockPlaceDuringPreparationWhenBuildIsEnabled() {
        Player player = mock(Player.class);
        Warrior warrior = mock(Warrior.class);
        Location location = new Location(null, 1, 64, 1);
        Block block = blockAt(location, Material.LAVA);
        FreeForAllGame game = mock(FreeForAllGame.class);
        GameConfiguration config = mock(GameConfiguration.class);
        TitansBattle plugin = pluginFor(player, warrior, game);
        BlockUpdateListener listener = new BlockUpdateListener(plugin);
        BlockPlaceEvent event = mock(BlockPlaceEvent.class);

        when(event.getPlayer()).thenReturn(player);
        when(event.getBlock()).thenReturn(block);
        when(event.isCancelled()).thenReturn(false);
        when(game.isLobby()).thenReturn(false);
        when(game.isBattle()).thenReturn(false);
        when(game.isInBattle(warrior)).thenReturn(false);
        when(game.isParticipant(warrior)).thenReturn(true);
        when(game.getConfig()).thenReturn(config);
        when(config.isAllowBlockPlace()).thenReturn(true);

        listener.onPlace(event);

        verify(event).setCancelled(true);
    }

    @Test
    void allowsSolidBlockPlaceDuringPreparationWhenBuildIsEnabled() {
        Player player = mock(Player.class);
        Warrior warrior = mock(Warrior.class);
        Location location = new Location(null, 1, 64, 1);
        Block block = blockAt(location, Material.STONE);
        FreeForAllGame game = mock(FreeForAllGame.class);
        GameConfiguration config = mock(GameConfiguration.class);
        TitansBattle plugin = pluginFor(player, warrior, game);
        BlockUpdateListener listener = new BlockUpdateListener(plugin);
        BlockPlaceEvent event = mock(BlockPlaceEvent.class);

        when(event.getPlayer()).thenReturn(player);
        when(event.getBlock()).thenReturn(block);
        when(event.isCancelled()).thenReturn(false);
        when(game.isLobby()).thenReturn(false);
        when(game.isBattle()).thenReturn(false);
        when(game.isInBattle(warrior)).thenReturn(false);
        when(game.isParticipant(warrior)).thenReturn(true);
        when(game.getConfig()).thenReturn(config);
        when(config.isAllowBlockPlace()).thenReturn(true);

        listener.onPlace(event);

        verify(event, never()).setCancelled(true);
        verify(game).addPlacedBlock(location);
    }

    @Test
    void explosionCannotBreakProtectedCageBlocks() throws Exception {
        Location protectedLocation = new Location(null, 1, 64, 1);
        Location normalLocation = new Location(null, 2, 64, 1);
        Block protectedBlock = blockAt(protectedLocation);
        Block normalBlock = blockAt(normalLocation);
        FreeForAllGame game = mock(FreeForAllGame.class);
        GameConfiguration config = mock(GameConfiguration.class);
        TitansBattle plugin = pluginFor(game);
        BlockUpdateListener listener = new BlockUpdateListener(plugin);
        List<Block> blockList = new ArrayList<>();
        blockList.add(protectedBlock);
        blockList.add(normalBlock);

        when(game.getConfig()).thenReturn(config);
        when(config.isAllowBlockBreak()).thenReturn(false);
        when(game.isProtectedCageBlock(protectedLocation)).thenReturn(true);

        processExplosion(listener, blockList);

        assertFalse(blockList.contains(protectedBlock));
        assertTrue(blockList.contains(normalBlock));
    }

    private TitansBattle pluginFor(Player player, Warrior warrior, FreeForAllGame game) {
        TitansBattle plugin = pluginFor(game);
        DatabaseManager databaseManager = mock(DatabaseManager.class);
        when(plugin.getBaseGameFrom(player)).thenReturn(game);
        when(plugin.getDatabaseManager()).thenReturn(databaseManager);
        when(databaseManager.getWarrior(player)).thenReturn(warrior);
        return plugin;
    }

    private TitansBattle pluginFor(FreeForAllGame game) {
        TitansBattle plugin = mock(TitansBattle.class);
        GameManager gameManager = mock(GameManager.class);
        when(plugin.getGameManager()).thenReturn(gameManager);
        when(gameManager.getCurrentGame()).thenReturn(Optional.of(game));
        return plugin;
    }

    private Block blockAt(Location location) {
        return blockAt(location, Material.STONE);
    }

    private Block blockAt(Location location, Material type) {
        Block block = mock(Block.class);
        when(block.getLocation()).thenReturn(location);
        when(block.getType()).thenReturn(type);
        org.bukkit.block.BlockState state = mock(org.bukkit.block.BlockState.class);
        when(block.getState()).thenReturn(state);
        when(state.getBlock()).thenReturn(block);
        return block;
    }

    private void processExplosion(BlockUpdateListener listener, List<Block> blocks) throws Exception {
        Method method = BlockUpdateListener.class.getDeclaredMethod("processExplosion", List.class);
        method.setAccessible(true);
        method.invoke(listener, blocks);
    }
}
