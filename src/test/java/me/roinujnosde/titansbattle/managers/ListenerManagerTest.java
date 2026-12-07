package me.roinujnosde.titansbattle.managers;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.ClanSelectMenu;
import me.roinujnosde.titansbattle.listeners.ClanSelectMenuListener;
import me.roinujnosde.titansbattle.listeners.JoinGameListener;
import me.roinujnosde.titansbattle.listeners.TBListener;
import me.roinujnosde.titansbattle.managers.ConfigManager;
import org.bukkit.Server;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListenerManagerTest {

    private final Set<TBListener> registeredDuringTest = new HashSet<>();

    @AfterEach
    void tearDown() {
        for (TBListener listener : registeredDuringTest) {
            HandlerList.unregisterAll(listener);
        }
        registeredDuringTest.clear();
    }

    @Test
    void permanentListenersRemainRegisteredAfterUnregisteringBattleListeners() throws Exception {
        TitansBattle plugin = mock(TitansBattle.class);
        Server server = mock(Server.class);
        PluginManager pluginManager = mock(PluginManager.class);
        GameManager gameManager = mock(GameManager.class);
        ChallengeManager challengeManager = mock(ChallengeManager.class);
        ClanSelectMenu clanSelectMenu = mock(ClanSelectMenu.class);

        when(plugin.getServer()).thenReturn(server);
        when(server.getPluginManager()).thenReturn(pluginManager);
        when(plugin.getGameManager()).thenReturn(gameManager);
        when(plugin.getChallengeManager()).thenReturn(challengeManager);
        when(gameManager.getCurrentGame()).thenReturn(Optional.empty());
        when(challengeManager.getChallenges()).thenReturn(Collections.emptySet());
        when(plugin.getClanSelectMenu()).thenReturn(clanSelectMenu);
        ConfigManager configManager = mock(ConfigManager.class);
        when(configManager.isDebug()).thenReturn(false);
        when(plugin.getConfigManager()).thenReturn(configManager);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("TitansBattleTest"));
        doAnswer(invocation -> {
            TBListener listener = invocation.getArgument(0);
            registeredDuringTest.add(listener);
            return null;
        }).when(pluginManager).registerEvents(any(), eq(plugin));

        ListenerManager listenerManager = new ListenerManager(plugin);
        listenerManager.registerGeneralListeners();
        listenerManager.registerBattleListeners();

        assertTrue(containsListenerType(listenerManager, "permanentListeners", ClanSelectMenuListener.class));
        assertTrue(containsListenerType(listenerManager, "battleListeners", JoinGameListener.class));

        listenerManager.unregisterBattleListeners();

        Set<TBListener> permanentListeners = listeners(listenerManager, "permanentListeners");
        Set<TBListener> battleListeners = listeners(listenerManager, "battleListeners");

        assertFalse(permanentListeners.isEmpty());
        assertTrue(battleListeners.isEmpty());
        assertTrue(containsListenerType(listenerManager, "permanentListeners", ClanSelectMenuListener.class));
        assertFalse(containsListenerType(listenerManager, "battleListeners", JoinGameListener.class));
    }

    private static Set<TBListener> listeners(ListenerManager listenerManager, String fieldName) throws Exception {
        Field field = ListenerManager.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        Set<TBListener> listenerSet = (Set<TBListener>) field.get(listenerManager);
        return listenerSet;
    }

    private static boolean containsListenerType(ListenerManager listenerManager, String fieldName,
                                                Class<?> listenerClass) throws Exception {
        return listeners(listenerManager, fieldName).stream()
                .anyMatch(listener -> listener.getClass().equals(listenerClass));
    }
}
