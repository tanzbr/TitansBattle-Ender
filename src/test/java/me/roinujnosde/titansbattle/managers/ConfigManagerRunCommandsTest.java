package me.roinujnosde.titansbattle.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfigManagerRunCommandsTest {

    @Test
    void readsGlobalLifecycleRunCommandHooksFromConfig() throws Exception {
        ConfigManager manager = new ConfigManager();
        YamlConfiguration config = new YamlConfiguration();
        config.set("run_commands.on_lobby_start", List.of("lobby start"));
        config.set("run_commands.on_lobby_finish", List.of("lobby finish"));
        config.set("run_commands.on_event_start", List.of("event start"));
        config.set("run_commands.on_event_finish", List.of("event finish"));
        setConfig(manager, config);

        assertEquals(List.of("lobby start"), manager.getCommandsOnLobbyStart());
        assertEquals(List.of("lobby finish"), manager.getCommandsOnLobbyFinish());
        assertEquals(List.of("event start"), manager.getCommandsOnEventStart());
        assertEquals(List.of("event finish"), manager.getCommandsOnEventFinish());
    }

    private static void setConfig(ConfigManager manager, YamlConfiguration config) throws Exception {
        Field field = ConfigManager.class.getDeclaredField("config");
        field.setAccessible(true);
        field.set(manager, config);
    }
}
