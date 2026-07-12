package me.roinujnosde.titansbattle.listeners;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import me.roinujnosde.titansbattle.clans.SelectedClanChatShortcut;
import me.roinujnosde.titansbattle.clans.SelectedClanStore;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public final class SelectedClanChatListener extends TBListener {

    public SelectedClanChatListener(@NotNull TitansBattle plugin) {
        super(plugin);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAsyncPlayerChat(@NotNull AsyncPlayerChatEvent event) {
        String clanMessage = SelectedClanChatShortcut.getClanChatShortcutMessage(event.getMessage());
        if (clanMessage == null) {
            return;
        }
        Optional<SelectedClanStore> storeOpt = plugin.getSelectedClanStore();
        if (storeOpt.isEmpty()) {
            return;
        }
        Player sender = event.getPlayer();
        SelectedClanStore store = storeOpt.get();
        Optional<RemoteClanRef> senderRef = store.getValidated(sender.getUniqueId());
        if (senderRef.isEmpty()) {
            event.setCancelled(true);
            sender.sendMessage(plugin.getLang("selected-clan-chat-deny"));
            return;
        }
        event.setCancelled(true);
        RemoteClanRef ref = senderRef.get();
        String formatted = plugin.getLang("selected-clan-chat", ref.getColorTag(), sender.getName(), clanMessage);
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (store.get(online.getUniqueId()).filter(ref::equals).isPresent()) {
                online.sendMessage(formatted);
            }
        }
    }
}
