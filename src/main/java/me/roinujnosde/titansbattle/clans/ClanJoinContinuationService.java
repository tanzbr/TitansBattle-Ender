package me.roinujnosde.titansbattle.clans;

import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.games.Game;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class ClanJoinContinuationService {

    private static final ConcurrentMap<UUID, BaseGame> PENDING_JOINS = new ConcurrentHashMap<>();

    private ClanJoinContinuationService() {
    }

    public static void schedule(@NotNull UUID playerUuid, @NotNull BaseGame game) {
        PENDING_JOINS.put(playerUuid, game);
    }

    public static @NotNull Optional<BaseGame> consume(@NotNull UUID playerUuid) {
        return Optional.ofNullable(PENDING_JOINS.remove(playerUuid));
    }

    public static void clear(@NotNull UUID playerUuid) {
        PENDING_JOINS.remove(playerUuid);
    }

    public static void tryCompleteJoin(@NotNull TitansBattle plugin, @NotNull Player player) {
        Optional<BaseGame> pendingGame = consume(player.getUniqueId());
        if (pendingGame.isEmpty()) {
            return;
        }
        if (!player.isOnline()) {
            return;
        }

        BaseGame requestedGame = pendingGame.get();
        Optional<Game> currentGame = plugin.getGameManager().getCurrentGame();
        if (currentGame.isEmpty() || currentGame.get() != requestedGame) {
            player.sendMessage(plugin.getLang("not-starting-or-started"));
            return;
        }

        requestedGame.onJoin(plugin.getDatabaseManager().getWarrior(player));
    }
}
