package me.roinujnosde.titansbattle.listeners;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.ClanJoinContinuationService;
import me.roinujnosde.titansbattle.clans.ClanSelectMenu;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

public final class ClanSelectMenuListener extends TBListener {

    public ClanSelectMenuListener(@NotNull TitansBattle plugin) {
        super(plugin);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryClick(@NotNull InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        Inventory topInventory = event.getView().getTopInventory();
        if (!(topInventory.getHolder() instanceof ClanSelectMenu.Holder holder)) {
            return;
        }
        event.setCancelled(true);
        ClanSelectMenu menu = plugin.getClanSelectMenu();
        if (menu == null || !holder.getPlayerUuid().equals(player.getUniqueId())) {
            return;
        }
        if (event.getClickedInventory() != topInventory) {
            return;
        }
        RemoteClanRef ref = holder.getClanAt(event.getRawSlot());
        if (ref == null) {
            return;
        }
        menu.getStore().set(player.getUniqueId(), ref);
        player.closeInventory();
        player.sendMessage(plugin.getLangComponent("clan-select-selected", ref.getName(), ref.getTag()));
        ClanJoinContinuationService.tryCompleteJoin(plugin, player);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryDrag(@NotNull InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof ClanSelectMenu.Holder) {
            event.setCancelled(true);
        }
    }
}
