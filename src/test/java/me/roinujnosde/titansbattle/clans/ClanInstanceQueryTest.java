package me.roinujnosde.titansbattle.clans;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ClanInstanceQueryTest {

    @Test
    void sqlMatchesUuidWithAndWithoutDashes() {
        String sql = ClanInstanceQuery.sql("sc_", false);
        assertTrue(sql.contains("WHERE (p.uuid = ? OR p.uuid = ?)"));
        assertFalse(sql.contains("WHERE p.uuid = ?"));
    }

    @Test
    void sqlWithClanIdFilterAddsThirdPlaceholder() {
        String sql = ClanInstanceQuery.sql("sc_", true);
        assertTrue(sql.contains("AND c.id = ?"));
    }

    @Test
    void uuidWithoutDashesRemovesHyphens() {
        UUID uuid = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        assertEquals("550e8400e29b41d4a716446655440000", ClanInstanceQuery.uuidWithoutDashes(uuid));
    }

    @Test
    void findByClanIdSqlQueriesClansTableById() {
        String sql = ClanInstanceQuery.findByClanIdSql("sc_");
        assertTrue(sql.contains("FROM `sc_clans` c"));
        assertTrue(sql.contains("WHERE c.id = ?"));
    }
}
