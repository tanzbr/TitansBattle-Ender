package me.roinujnosde.titansbattle.managers;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.listeners.*;
import org.bukkit.event.HandlerList;

import java.util.HashSet;
import java.util.Set;

public class ListenerManager {

    private final TitansBattle plugin;
    private final Set<TBListener> permanentListeners = new HashSet<>();
    private final Set<TBListener> battleListeners = new HashSet<>();

    public ListenerManager(TitansBattle plugin) {
        this.plugin = plugin;
    }

    public void registerGeneralListeners() {
        registerPermanentListener(new PlayerQuitListener(plugin));
        registerPermanentListener(new PlayerJoinListener(plugin));
        registerPermanentListener(new ItemsProtectionListener(plugin));
        registerClanListenersIfAbsent();
    }

    public void registerClanListenersIfAbsent() {
        if (plugin.getClanSelectMenu() == null) {
            return;
        }
        registerPermanentListenerIfAbsent(new ClanSelectMenuListener(plugin));
        registerPermanentListenerIfAbsent(new SelectedClanChatListener(plugin));
    }

    public void registerBattleListeners() {
        registerBattleListener(new PlayerRespawnListener(plugin));
        registerBattleListener(new PlayerCommandPreprocessListener(plugin));
        registerBattleListener(new PlayerDeathListener(plugin));
        registerBattleListener(new EntityDamageListener(plugin));
        // Disable teleport listener for now
        // registerBattleListener(new PlayerTeleportListener(plugin));
        registerBattleListener(new BlockUpdateListener(plugin));
        registerBattleListener(new JoinGameListener(plugin));
        plugin.getLogger().info("Registering battle listeners...");
    }

    public void unregisterBattleListeners() {
        if (plugin.getGameManager().getCurrentGame().isPresent()) {
            return;
        }
        if (!plugin.getChallengeManager().getChallenges().isEmpty()) {
            return;
        }
        for (TBListener listener : battleListeners) {
            HandlerList.unregisterAll(listener);
        }
        battleListeners.clear();
        plugin.getLogger().info("Unregistering battle listeners...");
    }

    public void registerPermanentListener(TBListener listener) {
        if (addIfAbsent(permanentListeners, listener)) {
            plugin.getServer().getPluginManager().registerEvents(listener, plugin);
            plugin.debug(String.format("Registering %s", listener.getClass().getName()));
        }
    }

    private void registerPermanentListenerIfAbsent(TBListener listener) {
        registerPermanentListener(listener);
    }

    private void registerBattleListener(TBListener listener) {
        if (addIfAbsent(battleListeners, listener)) {
            plugin.getServer().getPluginManager().registerEvents(listener, plugin);
            plugin.debug(String.format("Registering %s", listener.getClass().getName()));
        }
    }

    private boolean addIfAbsent(Set<TBListener> listeners, TBListener listener) {
        for (TBListener existing : listeners) {
            if (existing.getClass().equals(listener.getClass())) {
                return false;
            }
        }
        listeners.add(listener);
        return true;
    }
}
