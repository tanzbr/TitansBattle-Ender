package me.roinujnosde.titansbattle.clans;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.managers.ConfigManager;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClanLockDisplayResolverTest {

    @Test
    void returnsStoredDisplayWhenPresent() {
        TitansBattle plugin = mock(TitansBattle.class);
        assertEquals("[OneBlock] OB",
                ClanLockDisplayResolver.resolve(plugin, "[OneBlock] OB", "oneblock:59"));
    }

    @Test
    void returnsLegacyTagWhenLockKeyHasNoColon() {
        TitansBattle plugin = mock(TitansBattle.class);
        assertEquals("KoL", ClanLockDisplayResolver.resolve(plugin, null, "KoL"));
    }

    @Test
    void fallsBackToInstanceDisplayNameWhenLookupFails() {
        TitansBattle plugin = mock(TitansBattle.class);
        ConfigManager configManager = mock(ConfigManager.class);
        when(plugin.getConfigManager()).thenReturn(configManager);
        when(configManager.getClanInstances()).thenReturn(List.of(
                new ClanInstanceDefinition("oneblock", "OneBlock", "sc_", "localhost", 3306,
                        "sc_oneblock", "user", "pass")));

        assertEquals("[OneBlock]", ClanLockDisplayResolver.resolve(plugin, null, "oneblock:59"));
    }

    @Test
    void returnsRawLockKeyWhenInstanceIsUnknown() {
        TitansBattle plugin = mock(TitansBattle.class);
        ConfigManager configManager = mock(ConfigManager.class);
        when(plugin.getConfigManager()).thenReturn(configManager);
        when(configManager.getClanInstances()).thenReturn(List.of());

        assertEquals("unknown:59", ClanLockDisplayResolver.resolve(plugin, null, "unknown:59"));
    }
}
