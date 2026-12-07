package me.roinujnosde.titansbattle.managers;

import me.roinujnosde.titansbattle.TitansBattle;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClanLockManagerTest {

    private TitansBattle previousInstance;
    private Connection connection;
    private ClanLockManager clanLockManager;

    @BeforeEach
    void setUp() throws Exception {
        previousInstance = TitansBattle.getInstance();
        connection = DriverManager.getConnection("jdbc:h2:mem:clan_lock_test;MODE=MySQL;DB_CLOSE_DELAY=-1");

        TitansBattle plugin = mock(TitansBattle.class);
        YamlConfiguration config = new YamlConfiguration();
        config.set("clan-lock-by-ip", true);
        when(plugin.getConfig()).thenReturn(config);
        setPluginInstance(plugin);

        DatabaseManager databaseManager = mock(DatabaseManager.class);
        when(databaseManager.getConnection()).thenReturn(connection);

        clanLockManager = new ClanLockManager(plugin, databaseManager);
        clanLockManager.setup();
    }

    @AfterEach
    void tearDown() throws Exception {
        setPluginInstance(previousInstance);
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }

    @Test
    void ipBlocksDifferentAccountOnSameIp() {
        UUID accountA = UUID.randomUUID();
        UUID accountB = UUID.randomUUID();
        String ip = "203.0.113.10";

        clanLockManager.recordParticipation(accountA, "clan-a", "Clan A", ip);

        assertTrue(clanLockManager.isBlocked(accountB, "clan-b", ip));
        assertEquals("clan-a", clanLockManager.getLastClanId(accountB, ip, "clan-b"));
        assertEquals("Clan A", clanLockManager.getLastClanDisplay(accountB, ip, "clan-b"));
    }

    @Test
    void sameClanOnSameIpDoesNotBlock() {
        UUID accountA = UUID.randomUUID();
        UUID accountB = UUID.randomUUID();
        String ip = "203.0.113.11";

        clanLockManager.recordParticipation(accountA, "clan-a", "Clan A", ip);

        assertFalse(clanLockManager.isBlocked(accountB, "clan-a", ip));
        assertEquals(0, clanLockManager.getHoursRemaining(accountB, "clan-a", ip));
    }

    @Test
    void clearHistoryRemovesUuidAndAssociatedIpRecords() {
        UUID accountA = UUID.randomUUID();
        UUID accountB = UUID.randomUUID();
        String ip = "203.0.113.12";

        clanLockManager.recordParticipation(accountA, "clan-a", "Clan A", ip);
        assertTrue(clanLockManager.isBlocked(accountB, "clan-b", ip));

        clanLockManager.clearHistory(accountA);

        assertFalse(clanLockManager.isBlocked(accountB, "clan-b", ip));
        assertFalse(clanLockManager.isBlocked(accountA, "clan-b", ip));
    }

    @Test
    void nullIpDoesNotBreakVerification() {
        UUID account = UUID.randomUUID();
        UUID otherAccount = UUID.randomUUID();

        clanLockManager.recordParticipation(account, "clan-a", "Clan A", null);

        assertTrue(clanLockManager.isBlocked(account, "clan-b", null));
        assertFalse(clanLockManager.isBlocked(otherAccount, "clan-b", null));
        assertFalse(clanLockManager.isBlocked(otherAccount, "clan-b", "203.0.113.13"));
    }

    @Test
    void ipLockDisabledSkipsIpCheck() throws Exception {
        TitansBattle plugin = mock(TitansBattle.class);
        YamlConfiguration config = new YamlConfiguration();
        config.set("clan-lock-by-ip", false);
        when(plugin.getConfig()).thenReturn(config);
        setPluginInstance(plugin);

        DatabaseManager databaseManager = mock(DatabaseManager.class);
        when(databaseManager.getConnection()).thenReturn(connection);

        ClanLockManager manager = new ClanLockManager(plugin, databaseManager);

        UUID accountA = UUID.randomUUID();
        UUID accountB = UUID.randomUUID();
        String ip = "203.0.113.14";

        manager.recordParticipation(accountA, "clan-a", "Clan A", ip);

        assertFalse(manager.isBlocked(accountB, "clan-b", ip));
        assertTrue(manager.isBlocked(accountA, "clan-b", ip));
    }

    private static void setPluginInstance(TitansBattle instance) throws Exception {
        Field field = TitansBattle.class.getDeclaredField("instance");
        field.setAccessible(true);
        field.set(null, instance);
    }
}
