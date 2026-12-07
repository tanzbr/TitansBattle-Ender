package me.roinujnosde.titansbattle.managers;

import me.roinujnosde.titansbattle.clans.ClanInstanceDefinition;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ConfigManagerClanInstancesTest {
    @Test
    void loadsClanInstancesFromConfig() throws Exception {
        ConfigManager manager = new ConfigManager();
        YamlConfiguration config = new YamlConfiguration();
        config.set("clan-instances.survival.display-name", "Survival");
        config.set("clan-instances.survival.table-prefix", "sc_");
        config.set("clan-instances.survival.mysql.host", "db.example");
        config.set("clan-instances.survival.mysql.port", 3307);
        config.set("clan-instances.survival.mysql.database", "sc_survival");
        config.set("clan-instances.survival.mysql.username", "ro");
        config.set("clan-instances.survival.mysql.password", "secret");
        config.set("clan-instances.oneblock.display-name", "OneBlock");
        config.set("clan-instances.oneblock.table-prefix", "sc_");
        config.set("clan-instances.oneblock.mysql.host", "localhost");
        config.set("clan-instances.oneblock.mysql.port", 3306);
        config.set("clan-instances.oneblock.mysql.database", "sc_oneblock");
        config.set("clan-instances.oneblock.mysql.username", "ro");
        config.set("clan-instances.oneblock.mysql.password", "");
        Field field = ConfigManager.class.getDeclaredField("config");
        field.setAccessible(true);
        field.set(manager, config);
        manager.loadClanInstances();

        List<ClanInstanceDefinition> list = manager.getClanInstances();
        assertEquals(2, list.size());
        ClanInstanceDefinition survival = list.stream().filter(i -> i.getGroupId().equals("survival")).findFirst().orElseThrow();
        assertEquals("Survival", survival.getDisplayName());
        assertEquals("sc_", survival.getTablePrefix());
        assertEquals("db.example", survival.getHost());
        assertEquals(3307, survival.getPort());
        assertEquals("sc_survival", survival.getDatabase());
        assertEquals("ro", survival.getUsername());
        assertEquals("secret", survival.getPassword());
    }
}
