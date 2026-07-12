package me.roinujnosde.titansbattle.listeners;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.ClanSelectMenu;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ClanSelectMenuListener extends TBListener {

    private final @Nullable ClanSelectMenu menu;

    public ClanSelectMenuListener(@NotNull TitansBattle plugin) {
        super(plugin);
        this.menu = plugin.getClanSelectMenu();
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
