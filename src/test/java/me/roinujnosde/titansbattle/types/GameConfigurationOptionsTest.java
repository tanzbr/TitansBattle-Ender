package me.roinujnosde.titansbattle.types;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameConfigurationOptionsTest {

    @Test
    void newFreeForAllOptionsDefaultToDisabledCompatibilityMode() {
        GameConfiguration config = new GameConfiguration();

        assertFalse(config.isCageEnabled());
        assertEquals(0, config.getCageCenterX());
        assertEquals(0, config.getCageCenterZ());
        assertEquals(20, config.getCageSize());
        assertEquals(4, config.getCageHeight());
        assertEquals(10, config.getCageYOffset());
        assertEquals("GLASS", config.getCageFloorMaterial());
        assertEquals("GLASS", config.getCageWallMaterial());
        assertEquals("GLASS", config.getCageCeilingMaterial());
        assertFalse(config.isRandomKitsEnabled());
        assertEquals(5, config.getRandomKitsAnimationSeconds());
        assertTrue(config.getRandomKits().isEmpty());
        assertFalse(config.isDeathmatchCageEnabled());
        assertEquals(20, config.getDeathmatchCageSize());
        assertEquals(15, config.getDeathmatchPreparationTime());
        assertFalse(config.isDropBrokenBlocks());
    }

    @Test
    void newFreeForAllOptionsDeserializeFromConfiguredPaths() {
        Map<String, Object> randomKits = new LinkedHashMap<>();
        Map<String, Object> data = new HashMap<>();
        data.put("cage.enabled", true);
        data.put("cage.center_x", 7);
        data.put("cage.center_z", -3);
        data.put("cage.size", 24);
        data.put("cage.height", 6);
        data.put("cage.y_offset", 12);
        data.put("cage.floor_material", "BARRIER");
        data.put("cage.wall_material", "GLASS");
        data.put("cage.ceiling_material", "WHITE_STAINED_GLASS");
        data.put("random_kits.enabled", true);
        data.put("random_kits.animation_seconds", 9);
        data.put("random_kits.kits", randomKits);
        data.put("deathmatch.cage.enabled", true);
        data.put("deathmatch.cage.size", 30);
        data.put("time.deathmatch_preparation", 18);
        data.put("drop_broken_blocks", true);

        GameConfiguration config = new GameConfiguration(data);

        assertTrue(config.isCageEnabled());
        assertEquals(7, config.getCageCenterX());
        assertEquals(-3, config.getCageCenterZ());
        assertEquals(24, config.getCageSize());
        assertEquals(6, config.getCageHeight());
        assertEquals(12, config.getCageYOffset());
        assertEquals("BARRIER", config.getCageFloorMaterial());
        assertEquals("GLASS", config.getCageWallMaterial());
        assertEquals("WHITE_STAINED_GLASS", config.getCageCeilingMaterial());
        assertTrue(config.isRandomKitsEnabled());
        assertEquals(9, config.getRandomKitsAnimationSeconds());
        assertSame(randomKits, config.getRandomKits());
        assertTrue(config.isDeathmatchCageEnabled());
        assertEquals(30, config.getDeathmatchCageSize());
        assertEquals(18, config.getDeathmatchPreparationTime());
        assertTrue(config.isDropBrokenBlocks());
    }
}
