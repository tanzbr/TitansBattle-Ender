package me.roinujnosde.titansbattle.listeners;

import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.commands.TBCommands;
import me.roinujnosde.titansbattle.games.FreeForAllGame;
import me.roinujnosde.titansbattle.types.Warrior;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.jetbrains.annotations.NotNull;

public class PlayerRespawnListener extends TBListener {

    public PlayerRespawnListener(@NotNull TitansBattle plugin) {
        super(plugin);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        final Warrior warrior = plugin.getDatabaseManager().getWarrior(event.getPlayer());
        BaseGame currentGame = plugin.getGameManager().getCurrentGame().orElse(null);
        Location pendingSpectatorLocation = TBCommands.getPendingSpectatorRespawnLocation(warrior.getUniqueId());

        if (pendingSpectatorLocation != null && currentGame instanceof FreeForAllGame) {
            FreeForAllGame game = (FreeForAllGame) currentGame;
            Location spectatorLocation = game.getSpectatorRespawnLocation(warrior);
            if (spectatorLocation != null) {
                event.setRespawnLocation(spectatorLocation);
                Bukkit.getScheduler().runTask(plugin, () -> game.enterDeathSpectator(warrior));
                return;
            }
        }

        if (pendingSpectatorLocation != null) {
            Location spectatorLocation = TBCommands.consumePendingSpectatorRespawnLocation(warrior.getUniqueId());
            if (spectatorLocation != null) {
                event.setRespawnLocation(spectatorLocation);
                Bukkit.getScheduler().runTask(plugin,
                        () -> TBCommands.enterSpectator(plugin, event.getPlayer(), spectatorLocation));
                return;
            }
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            BaseGame game = plugin.getBaseGameFrom(event.getPlayer());
            if (game != null) {
                game.onRespawn(warrior);
            }
        });
    }
}
