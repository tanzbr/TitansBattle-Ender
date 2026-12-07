package me.roinujnosde.titansbattle.games;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.managers.GameManager;
import me.roinujnosde.titansbattle.types.GameConfiguration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FreeForAllGameDeathmatchCageTest {

    @Test
    void releasingDeathmatchCageStartsBattleButKeepsCageSpawnAndSnapshot() throws Exception {
        TestableFreeForAllGame game = newGame();
        Location cageBlock = new Location(null, 1.0, 64.0, 1.0);
        Location cageSpawn = new Location(null, 0.5, 65.0, 0.5);
        BlockState originalState = mock(BlockState.class);

        deathmatchCageSnapshot(game).put(cageBlock, originalState);
        deathmatchProtectedCageBlocks(game).add(cageBlock);
        setField(game, "deathmatchCageSpawn", cageSpawn);
        setField(game, "deathmatchStarted", true);

        releaseDeathmatchCage(game);

        assertTrue(game.isBattle());
        assertEquals("deathmatch_cage_released", game.lastBroadcastKey);
        assertTrue(deathmatchCageSnapshot(game).containsKey(cageBlock));
        assertTrue(deathmatchProtectedCageBlocks(game).contains(cageBlock));
        assertSame(cageSpawn, getField(game, "deathmatchCageSpawn"));
        verify(originalState, never()).update(true, false);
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

    @Test
    void createCageUsesBorderCenterYOffsetAndReplacesInteriorBlocks() throws Exception {
        World world = mock(World.class);
        GameConfiguration config = cageConfig(world);
        TestableFreeForAllGame game = newGame(config);
        Map<String, Block> blocks = new HashMap<>();

        when(world.getBlockAt(anyInt(), anyInt(), anyInt()))
                .thenAnswer(invocation -> blockAt(world, blocks, invocation.getArgument(0),
                        invocation.getArgument(1), invocation.getArgument(2)));

        Map<Location, BlockState> snapshot = new HashMap<>();
        Set<Location> protectedBlocks = new HashSet<>();
        Location spawn = createCage(game, snapshot, protectedBlocks, 3);

        assertEquals(new Location(world, 10.5, 67.0, -3.5), spawn);
        assertEquals(27, snapshot.size());
        verify(blocks.get(key(10, 66, -4))).setType(Material.GLASS);
        verify(blocks.get(key(9, 67, -4))).setType(Material.GLASS);
        verify(blocks.get(key(10, 67, -4))).setType(Material.AIR);
        assertTrue(protectedBlocks.contains(new Location(world, 10, 66, -4)));
        assertFalse(protectedBlocks.contains(new Location(world, 10, 67, -4)));
    }

    @Test
    void restoreCageRestoresSnapshotAndRemovesTrackedPlayerBlocks() throws Exception {
        TestableFreeForAllGame game = newGame();
        Location location = new Location(null, 1, 64, 1);
        BlockState originalState = mock(BlockState.class);
        Map<Location, BlockState> snapshot = new HashMap<>();
        Set<Location> protectedBlocks = new HashSet<>();

        snapshot.put(location, originalState);
        protectedBlocks.add(location);
        game.addPlacedBlock(location);

        restoreCage(game, snapshot, protectedBlocks);

        verify(originalState).update(true, false);
        assertFalse(game.isPlacedBlock(location));
        assertTrue(snapshot.isEmpty());
        assertTrue(protectedBlocks.isEmpty());
    }

    private TestableFreeForAllGame newGame() {
        TitansBattle plugin = mock(TitansBattle.class);
        when(plugin.getGameManager()).thenReturn(mock(GameManager.class));
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        return new TestableFreeForAllGame(plugin, new GameConfiguration());
    }

    private TestableFreeForAllGame newGame(GameConfiguration config) {
        TitansBattle plugin = mock(TitansBattle.class);
        when(plugin.getGameManager()).thenReturn(mock(GameManager.class));
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        return new TestableFreeForAllGame(plugin, config);
    }

    private GameConfiguration cageConfig(World world) {
        GameConfiguration config = mock(GameConfiguration.class);
        when(config.isGroupMode()).thenReturn(false);
        when(config.getName()).thenReturn("test");
        when(config.getBorderCenter()).thenReturn(new Location(world, 10, 64, -4));
        when(config.getCageYOffset()).thenReturn(2);
        when(config.getCageHeight()).thenReturn(3);
        when(config.getCageFloorMaterial()).thenReturn(null);
        when(config.getCageWallMaterial()).thenReturn(null);
        when(config.getCageCeilingMaterial()).thenReturn(null);
        when(world.getMinHeight()).thenReturn(0);
        when(world.getMaxHeight()).thenReturn(320);
        return config;
    }

    private Block blockAt(World world, Map<String, Block> blocks, int x, int y, int z) {
        return blocks.computeIfAbsent(key(x, y, z), ignored -> {
            Block block = mock(Block.class);
            when(block.getLocation()).thenReturn(new Location(world, x, y, z));
            when(block.getState()).thenReturn(mock(BlockState.class));
            return block;
        });
    }

    private String key(int x, int y, int z) {
        return x + ":" + y + ":" + z;
    }

    @SuppressWarnings("unchecked")
    private Map<Location, BlockState> deathmatchCageSnapshot(FreeForAllGame game) throws Exception {
        return (Map<Location, BlockState>) getField(game, "deathmatchCageSnapshot");
    }

    @SuppressWarnings("unchecked")
    private Set<Location> deathmatchProtectedCageBlocks(FreeForAllGame game) throws Exception {
        return (Set<Location>) getField(game, "deathmatchProtectedCageBlocks");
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

    @SuppressWarnings("unchecked")
    private Location createCage(FreeForAllGame game, Map<Location, BlockState> snapshot,
            Set<Location> protectedBlocks, int size) throws Exception {
        Method method = FreeForAllGame.class.getDeclaredMethod("createCage", Map.class, Set.class, int.class);
        method.setAccessible(true);
        return (Location) method.invoke(game, snapshot, protectedBlocks, size);
    }

    private void restoreCage(FreeForAllGame game, Map<Location, BlockState> snapshot,
            Set<Location> protectedBlocks) throws Exception {
        Method method = FreeForAllGame.class.getDeclaredMethod("restoreCage", Map.class, Set.class);
        method.setAccessible(true);
        method.invoke(game, snapshot, protectedBlocks);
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
