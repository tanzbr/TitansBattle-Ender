package me.roinujnosde.titansbattle.listeners;

import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.games.FreeForAllGame;
import me.roinujnosde.titansbattle.types.Kit;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;

import static java.lang.String.format;

public class ItemsProtectionListener extends TBListener {

    public ItemsProtectionListener(@NotNull TitansBattle plugin) {
        super(plugin);
    }

    @EventHandler(ignoreCancelled = true)
    public void on(PlayerDropItemEvent event) {
        BaseGame game = plugin.getBaseGameFrom(event.getPlayer());
        if (game != null && game.isLobby()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void on(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();
            BaseGame game = plugin.getBaseGameFrom(player);
            if (game != null && game.isLobby()) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void on(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item != null && isLobbyUseBlocked(event.getPlayer(), item.getType())) {
            event.setCancelled(true);
            return;
        }
        if (item != null && item.getType() == Material.ENDER_PEARL && isDeathmatchCageActiveFor(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void on(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (item != null && item.getType() == Material.POTION && isLobbyFor(event.getPlayer())) {
            event.setCancelled(true);
            return;
        }
        if (item != null && item.getType() == Material.CHORUS_FRUIT && isDeathmatchCageActiveFor(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void on(InventoryCloseEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> clearItems(((Player) event.getPlayer())), 1L);
    }

    @EventHandler
    public void on(PlayerRespawnEvent event) {
        clearItems(event.getPlayer());
    }

    @EventHandler
    public void on(PlayerJoinEvent event) {
        clearItems(event.getPlayer());
    }

    private void clearItems(@NotNull Player player) {
        // Player is in a game, it's possible (and normal) that they have a kit
        if (plugin.getBaseGameFrom(player) != null) {
            return;
        }

        if (player.getGameMode().equals(GameMode.CREATIVE))
            return;

        PlayerInventory inventory = player.getInventory();
        for (ItemStack item : inventory.getContents()) {
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }
            if (Kit.isKitItem(item)) {
                plugin.debug(format("Removing kit item from %s's inventory", player.getName()));
                inventory.remove(item);
                item.setAmount(0); // needed for some Minecraft versions
            }
        }
    }

    private boolean isDeathmatchCageActiveFor(@NotNull Player player) {
        BaseGame game = plugin.getBaseGameFrom(player);
        return game instanceof FreeForAllGame && ((FreeForAllGame) game).isDeathmatchCageActive();
    }

    private boolean isLobbyUseBlocked(@NotNull Player player, @NotNull Material material) {
        if (!isLobbyFor(player)) {
            return false;
        }
        return material == Material.EXPERIENCE_BOTTLE
                || material == Material.POTION
                || material == Material.SPLASH_POTION
                || material == Material.LINGERING_POTION;
    }

    private boolean isLobbyFor(@NotNull Player player) {
        BaseGame game = plugin.getBaseGameFrom(player);
        return game != null && game.isLobby();
    }

    @EventHandler(ignoreCancelled = true)
    public void on(CraftItemEvent event) {
        CraftingInventory inventory = event.getInventory();
        ItemStack result = inventory.getResult();

        for (ItemStack item : inventory.getMatrix()) {
            if (item != null && Kit.isKitItem(item)) {
                Kit.applyNBTTag(result);
                return;
            }
        }
    }

}
