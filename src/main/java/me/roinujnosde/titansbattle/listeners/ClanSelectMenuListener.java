package me.roinujnosde.titansbattle.listeners;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.ClanSelectMenu;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jetbrains.annotations.NotNull;

public final class ClanSelectMenuListener extends TBListener {

    public ClanSelectMenuListener(@NotNull TitansBattle plugin) {
        super(plugin);
    }

    @EventHandler
    public void onInventoryClick(@NotNull InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof ClanSelectMenu.Holder holder)) {
            return;
        }
        event.setCancelled(true);
        ClanSelectMenu menu = plugin.getClanSelectMenu();
        if (menu == null || !holder.getPlayerUuid().equals(player.getUniqueId())) {
            return;
        }
        if (event.getClickedInventory() == null
                || event.getClickedInventory().getHolder() != holder) {
            return;
        }
        RemoteClanRef ref = holder.getClanAt(event.getSlot());
        if (ref == null) {
            return;
        }
        menu.getStore().set(player.getUniqueId(), ref);
        player.closeInventory();
        player.sendMessage(plugin.getLang("clan-select-selected", ref.getName(), ref.getTag()));
    }
}
