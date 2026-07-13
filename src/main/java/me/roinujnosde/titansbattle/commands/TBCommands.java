package me.roinujnosde.titansbattle.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.CommandHelp;
import co.aikar.commands.annotation.*;
import co.aikar.commands.bukkit.contexts.OnlinePlayer;
import me.roinujnosde.titansbattle.BaseGameConfiguration;
import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.challenges.ArenaConfiguration;
import me.roinujnosde.titansbattle.clans.ClanInstanceQueryResult;
import me.roinujnosde.titansbattle.clans.ClanInstanceRegistry;
import me.roinujnosde.titansbattle.clans.ClanSyncResult;
import me.roinujnosde.titansbattle.clans.ClanSyncService;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import me.roinujnosde.titansbattle.clans.SelectedClanStore;
import me.roinujnosde.titansbattle.dao.ConfigurationDao;
import me.roinujnosde.titansbattle.exceptions.CommandNotSupportedException;
import me.roinujnosde.titansbattle.games.FreeForAllGame;
import me.roinujnosde.titansbattle.games.Game;
import me.roinujnosde.titansbattle.managers.ClanLockManager;
import me.roinujnosde.titansbattle.managers.ConfigManager;
import me.roinujnosde.titansbattle.managers.DatabaseManager;
import me.roinujnosde.titansbattle.managers.GameManager;
import me.roinujnosde.titansbattle.managers.TaskManager;
import me.roinujnosde.titansbattle.playerdata.PlayerEventEligibilityService;
import me.roinujnosde.titansbattle.types.GameConfiguration;
import me.roinujnosde.titansbattle.types.Warrior;
import me.roinujnosde.titansbattle.types.Winners;
import me.roinujnosde.titansbattle.utils.Helper;
import me.roinujnosde.titansbattle.utils.SoundUtils;
import me.roinujnosde.titansbattle.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@CommandAlias("%titansbattle|tb")
public class TBCommands extends BaseCommand {

    @Dependency
    private TitansBattle plugin;
    @Dependency
    private GameManager gameManager;
    @Dependency
    private TaskManager taskManager;
    @Dependency
    private ConfigManager configManager;
    @Dependency
    private DatabaseManager databaseManager;
    @Dependency
    private ConfigurationDao configDao;

    // Spectator tracking
    private static final Set<UUID> SPECTATORS = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static final ConcurrentHashMap<UUID, Integer> SPECTATOR_TASKS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<UUID, Location> PENDING_SPECTATOR_RESPAWNS = new ConcurrentHashMap<>();

    public static void savePendingSpectatorRespawnLocation(@NotNull UUID uuid, @NotNull Location location) {
        PENDING_SPECTATOR_RESPAWNS.put(uuid, location.clone());
    }

    public static @Nullable Location getPendingSpectatorRespawnLocation(@NotNull UUID uuid) {
        Location location = PENDING_SPECTATOR_RESPAWNS.get(uuid);
        return location != null ? location.clone() : null;
    }

    public static @Nullable Location consumePendingSpectatorRespawnLocation(@NotNull UUID uuid) {
        Location location = PENDING_SPECTATOR_RESPAWNS.remove(uuid);
        return location != null ? location.clone() : null;
    }

    public static void clearPendingSpectatorRespawnLocation(@NotNull UUID uuid) {
        PENDING_SPECTATOR_RESPAWNS.remove(uuid);
    }

    public static void enterSpectator(@NotNull TitansBattle plugin, @NotNull Player player,
            @NotNull Location location) {
        player.teleport(location);
        player.setGameMode(GameMode.SPECTATOR);
        player.setAllowFlight(true);
        player.setFlying(true);
        player.getInventory().clear();
        SoundUtils.playSound(SoundUtils.Type.WATCH, plugin.getConfig(), player);

        UUID uuid = player.getUniqueId();
        clearPendingSpectatorRespawnLocation(uuid);
        SPECTATORS.add(uuid);
        cancelSpectatorTask(uuid);
        int taskId = new BukkitRunnable() {
            @Override
            public void run() {
                if (!SPECTATORS.contains(uuid) || !player.isOnline() || player.getGameMode() != GameMode.SPECTATOR) {
                    this.cancel();
                    SPECTATOR_TASKS.remove(uuid);
                    return;
                }
                MessageUtils.sendActionBar(player, "§cPara sair, use /gladiador sair");
            }
        }.runTaskTimer(plugin, 0L, 20L).getTaskId();
        SPECTATOR_TASKS.put(uuid, taskId);
    }

    public static void stopSpectating(@NotNull Player player) {
        UUID uuid = player.getUniqueId();
        SPECTATORS.remove(uuid);
        clearPendingSpectatorRespawnLocation(uuid);
        cancelSpectatorTask(uuid);
    }

    private static void cancelSpectatorTask(@NotNull UUID uuid) {
        Integer taskId = SPECTATOR_TASKS.remove(uuid);
        if (taskId != null) {
            Bukkit.getScheduler().cancelTask(taskId);
        }
    }

    @Subcommand("%start|start")
    @CommandPermission("titansbattle.start")
    @CommandCompletion("@games")
    @Description("{@@command.description.start}")
    public void start(CommandSender sender, @Values("@games") @Conditions("ready") GameConfiguration game) {
        java.util.Optional<Game> currentGame = gameManager.getCurrentGame();
        if (currentGame.isPresent()) {
            sender.sendMessage(plugin.getLang("starting-or-started", currentGame.orElse(null)));
            return;
        }
        gameManager.start(game);
    }

    @Subcommand("%forcestart|force-start")
    @CommandPermission("titansbattle.start")
    @Description("{@@command.description.force-start}")
    public void forceStart(CommandSender sender) {
        java.util.Optional<Game> currentGame = gameManager.getCurrentGame();
        if (!currentGame.isPresent()) {
            sender.sendMessage(plugin.getLang("not-starting-or-started"));
            return;
        }

        Game game = currentGame.get();
        if (!game.isLobby()) {
            sender.sendMessage(plugin.getLang("force-start-not-in-lobby", game));
            return;
        }

        if (game.forceStartBattle()) {
            sender.sendMessage(plugin.getLang("force-start-success", game));
        } else {
            sender.sendMessage(plugin.getLang("force-start-failed", game));
        }
    }

    @Subcommand("%forcedeathmatch|force-deathmatch")
    @CommandPermission("titansbattle.deathmatch")
    @Description("{@@command.description.force-deathmatch}")
    public void forceDeathmatch(CommandSender sender) {
        java.util.Optional<Game> currentGame = gameManager.getCurrentGame();
        if (!currentGame.isPresent()) {
            sender.sendMessage(plugin.getLang("not-starting-or-started"));
            return;
        }

        Game current = currentGame.get();
        if (!(current instanceof FreeForAllGame)) {
            sender.sendMessage(plugin.getLang("force-deathmatch-not-supported", current));
            return;
        }

        FreeForAllGame game = (FreeForAllGame) current;
        if (game.isDeathmatchStarted()) {
            sender.sendMessage(plugin.getLang("force-deathmatch-already-started", game));
            return;
        }

        if (!game.isBattle()) {
            sender.sendMessage(plugin.getLang("force-deathmatch-not-in-battle", game));
            return;
        }

        if (game.forceDeathmatch()) {
            sender.sendMessage(plugin.getLang("force-deathmatch-success", game));
        } else {
            sender.sendMessage(plugin.getLang("force-deathmatch-failed", game));
        }
    }

    @Subcommand("%setwinner|setwinner")
    @CommandPermission("titansbattle.setwinner")
    @CommandCompletion("@players")
    @Description("{@@command.description.setwinner}")
    @Conditions("happening")
    public void setWinner(CommandSender sender, Game game, @Conditions("participant") OnlinePlayer winner) {
        Warrior warrior = databaseManager.getWarrior(winner.player);
        try {
            game.setWinner(warrior);
        } catch (CommandNotSupportedException e) {
            sender.sendMessage(plugin.getLang("command-not-supported-by-game", game));
        }
    }

    @Subcommand("%kick|kick")
    @CommandPermission("titansbattle.kick")
    @Conditions("happening")
    @Description("{@@command.description.kick}")
    public void kick(CommandSender sender, Game game, OnlinePlayer player) {
        Warrior warrior = databaseManager.getWarrior(player.getPlayer());
        String wName = warrior.getName();
        if (!game.isParticipant(warrior)) {
            sender.sendMessage(MessageFormat.format(plugin.getLang("player_not_participating", game), wName));
            return;
        }
        game.onKick(warrior);
        sender.sendMessage(MessageFormat.format(plugin.getLang("has_been_kicked"), wName));
    }

    @Subcommand("re-add|re-add-player")
    @CommandPermission("titansbattle.kick")
    @Conditions("happening")
    @Description("{@@command.description.readd}")
    public void readd(CommandSender sender, OnlinePlayer target) {
        java.util.Optional<Game> optGame = gameManager.getCurrentGame();
        if (!optGame.isPresent()) {
            return;
        }

        Game currentGame = optGame.get();
        if (!(currentGame instanceof FreeForAllGame)) {
            sender.sendMessage(plugin.getLang("readd_not_supported"));
            return;
        }

        FreeForAllGame game = (FreeForAllGame) currentGame;
        Warrior warrior = databaseManager.getWarrior(target.getPlayer());
        String playerName = warrior.getName();

        if (!game.canReadd(warrior)) {
            sender.sendMessage(MessageFormat.format(plugin.getLang("no_saved_inventory"), playerName));
            return;
        }

        if (game.readd(warrior)) {
            // Global broadcast
            String broadcastMsg = MessageFormat.format(plugin.getLang("player_readded"), playerName, sender.getName());
            Bukkit.broadcastMessage(broadcastMsg);

            // Message to the player
            target.getPlayer().sendMessage(plugin.getLang("player_readded_by_staff"));
        } else {
            sender.sendMessage(plugin.getLang("cannot_readd"));
        }
    }

    @Subcommand("%addplayer|add-player|addplayer")
    @CommandPermission("titansbattle.addplayer")
    @CommandCompletion("@players")
    @Description("{@@command.description.addplayer}")
    public void addPlayer(CommandSender sender, OnlinePlayer target) {
        java.util.Optional<Game> optGame = gameManager.getCurrentGame();
        if (!optGame.isPresent()) {
            sender.sendMessage(plugin.getLang("not-starting-or-started"));
            return;
        }

        Game currentGame = optGame.get();
        if (currentGame.isLobby()) {
            sender.sendMessage(plugin.getLang("late_join_lobby"));
            return;
        }

        if (!(currentGame instanceof FreeForAllGame)) {
            sender.sendMessage(plugin.getLang("late_join_not_supported"));
            return;
        }

        FreeForAllGame game = (FreeForAllGame) currentGame;
        Warrior warrior = databaseManager.getWarrior(target.getPlayer());
        String playerName = warrior.getName();

        if (game.addLateParticipant(warrior)) {
            String broadcastMsg = MessageFormat.format(plugin.getLang("player_late_added"), playerName, sender.getName());
            Bukkit.broadcastMessage(broadcastMsg);
            target.getPlayer().sendMessage(plugin.getLang("player_late_added_by_staff"));
        } else {
            sender.sendMessage(MessageFormat.format(plugin.getLang("cannot_add_player_late"), playerName));
        }
    }

    @Subcommand("%cancel|cancel")
    @CommandPermission("titansbattle.cancel")
    @Conditions("happening")
    @Description("{@@command.description.cancel}")
    public void cancel(CommandSender sender, Game game, @Default("false") boolean awardKillPoints) {
        game.cancel(sender, awardKillPoints);
    }

    @Subcommand("%reload|reload")
    @CommandPermission("titansbattle.reload")
    @Description("{@@command.description.reload}")
    public void reload(CommandSender sender) {
        gameManager.getCurrentGame().ifPresent(game -> game.cancel(sender));
        plugin.saveDefaultConfig();
        configManager.load();
        plugin.wireClanInfrastructure();
        plugin.getLanguageManager().reload();
        configDao.loadConfigurations();
        taskManager.setupScheduler();
        sender.sendMessage(plugin.getLang("configuration-reloaded"));
    }

    @Subcommand("%join|join")
    @CommandPermission("titansbattle.join")
    @Conditions("happening")
    @Description("{@@command.description.join}")
    public void join(Player sender) {
        plugin.debug(String.format("%s used /tb join", sender.getName()));
        java.util.Optional<Game> currentGame = gameManager.getCurrentGame();
        if (!currentGame.isPresent()) {
            return;
        }
        joinIfRegisteredLongEnough(sender, currentGame.get());
    }

    private void joinIfRegisteredLongEnough(@NotNull Player player, @NotNull Game game) {
        UUID uuid = player.getUniqueId();
        java.util.Optional<Boolean> cachedEligibility = PlayerEventEligibilityService.getCachedEligibility(uuid);
        if (cachedEligibility.isPresent()) {
            if (cachedEligibility.get()) {
                game.onJoin(databaseManager.getWarrior(player));
            } else {
                player.sendMessage(plugin.getLang("event-registration-required"));
            }
            return;
        }

        if (!PlayerEventEligibilityService.markLookupPending(uuid)) {
            player.sendMessage(plugin.getLang("event-registration-checking"));
            return;
        }

        player.sendMessage(plugin.getLang("event-registration-checking"));
        PlayerEventEligibilityService.loadEligibility(uuid).thenAccept(eligible ->
                Bukkit.getScheduler().runTask(plugin, () -> completeJoinAfterEligibilityLookup(uuid, game, eligible)));
    }

    private void completeJoinAfterEligibilityLookup(@NotNull UUID uuid, @NotNull Game requestedGame, boolean eligible) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null || !player.isOnline()) {
            return;
        }

        java.util.Optional<Game> currentGame = gameManager.getCurrentGame();
        if (!currentGame.isPresent() || currentGame.get() != requestedGame) {
            player.sendMessage(plugin.getLang("not-starting-or-started"));
            return;
        }

        if (!eligible) {
            player.sendMessage(plugin.getLang("event-registration-required"));
            return;
        }

        requestedGame.onJoin(databaseManager.getWarrior(player));
    }

    @Subcommand("%exit|exit|leave")
    @CommandPermission("titansbattle.exit")
    @Description("{@@command.description.exit}")
    public void leave(Player sender) {
        UUID uuid = sender.getUniqueId();
        if (SPECTATORS.contains(uuid)) {
            stopSpectating(sender);
            // Teleport to spawn or general exit
            Location exit = plugin.getConfigManager().getGeneralExit();
            if (exit == null) {
                exit = sender.getWorld().getSpawnLocation();
            }
            sender.teleport(exit);
            sender.setGameMode(GameMode.SURVIVAL);
            sender.setAllowFlight(false);
            sender.setFlying(false);
            sender.sendMessage("§aVocê saiu do modo espectador do evento.");
            return;
        }
        Warrior warrior = databaseManager.getWarrior(sender);
        BaseGame game = plugin.getBaseGameFrom(sender);
        if (game == null) {
            sender.sendMessage(plugin.getLang("not_participating"));
            return;
        }
        game.onLeave(warrior);
    }

    @Subcommand("%help|help")
    @CatchUnknown
    @Default
    @Description("{@@command.description.help}")
    public void doHelp(CommandHelp help) {
        help.showHelp();
    }

    @Subcommand("%winners|winners")
    @CommandPermission("titansbattle.winners")
    @CommandCompletion("@games @winners_dates")
    @Description("{@@command.description.winners}")
    public void winners(CommandSender sender, @Values("@games") GameConfiguration game, @Optional @Nullable Date date) {
        Winners winners = databaseManager.getLatestWinners();
        if (date != null) {
            winners = databaseManager.getWinners(date);
        }
        date = winners.getDate();

        List<UUID> playerWinners = winners.getPlayerWinners(game.getName());
        String members;
        if (playerWinners == null) {
            members = plugin.getLang("winners-no-player-winners", game);
        } else {
            members = Helper.buildStringFrom(Helper.uuidListToPlayerNameList(playerWinners));
        }
        UUID uuid = winners.getKiller(game.getName());
        String name;
        if (uuid == null) {
            name = plugin.getLang("winners-no-killer", game);
        } else {
            name = databaseManager.getWarrior(uuid).getName();
        }

        String group = winners.getWinnerGroup(game.getName());
        if (group == null) {
            group = plugin.getLang("winners-no-winner-group", game);
        }
        String dateFormat = plugin.getConfigManager().getDateFormat();
        sender.sendMessage(MessageFormat.format(plugin.getLang("winners", game),
                new SimpleDateFormat(dateFormat).format(date), name, group, members));
    }

    @Subcommand("%watch|watch")
    @CommandPermission("titansbattle.watch")
    @CommandCompletion("@arenas:in_use")
    @Description("{@@command.description.watch}")
    public void watch(Player sender, Game game, @Optional ArenaConfiguration arena) {
        BaseGameConfiguration config;
        if (arena == null && game == null) {
            sender.sendMessage(plugin.getLang("not-starting-or-started"));
            return;
        }
        config = (arena == null) ? game.getConfig() : arena;

        BaseGame currentBaseGame = plugin.getBaseGameFrom(sender);
        if (currentBaseGame != null) {
            currentBaseGame.onLeave(plugin.getDatabaseManager().getWarrior(sender));
        }

        enterSpectator(plugin, sender, config.getWatchroom());

        // Send list of current spectators
        String list = SPECTATORS.stream()
                .map(Bukkit::getPlayer)
                .filter(p -> p != null && p.isOnline())
                .map(Player::getName)
                .reduce((a, b) -> a + ", " + b)
                .orElse("(nenhum)");
        sender.sendMessage("§eEspectadores atuais: " + list);
    }

    @Subcommand("clan|selectclan")
    @CommandPermission("titansbattle.clan")
    @Description("{@@command.description.clan}")
    public void selectClan(@NotNull Player sender) {
        if (plugin.getClanSelectMenu() == null) {
            sender.sendMessage(plugin.getLang("clan-select-unavailable"));
            return;
        }
        plugin.getClanSelectMenu().open(sender);
    }

    @Subcommand("forceclan|openclan")
    @CommandPermission("titansbattle.forceclan")
    @CommandCompletion("@players")
    @Description("{@@command.description.forceclan}")
    public void forceClan(CommandSender sender, OnlinePlayer target) {
        if (plugin.getClanSelectMenu() == null) {
            sender.sendMessage(plugin.getLang("clan-select-unavailable"));
            return;
        }
        Player player = target.getPlayer();
        plugin.getClanSelectMenu().open(player);
        sender.sendMessage(plugin.getLang("forceclan-opened", player.getName()));
    }

    @Subcommand("clansync|syncclan")
    @CommandPermission("titansbattle.clansync")
    @CommandCompletion("@players")
    @Description("{@@command.description.clansync}")
    public void clanSync(CommandSender sender, OnlinePlayer target) {
        ClanInstanceRegistry registry = plugin.getClanInstanceRegistry();
        SelectedClanStore store = plugin.getSelectedClanStore().orElse(null);
        if (registry == null || store == null) {
            sender.sendMessage(plugin.getLang("clan-sync-unavailable"));
            return;
        }

        Player player = target.getPlayer();
        UUID uuid = player.getUniqueId();
        String playerName = player.getName();
        ClanSyncService service = new ClanSyncService(registry, store);

        sender.sendMessage(plugin.getLang("clan-sync-running", playerName));
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            ClanSyncResult result = service.resync(uuid, playerName);
            Bukkit.getScheduler().runTask(plugin, () -> sendClanSyncReport(sender, player, result));
        });
    }

    private void sendClanSyncReport(@NotNull CommandSender sender,
                                    @NotNull Player target,
                                    @NotNull ClanSyncResult result) {
        sender.sendMessage(plugin.getLang("clan-sync-header", result.getPlayerName(), result.getPlayerUuid()));
        for (ClanInstanceQueryResult instanceResult : result.getInstanceResults()) {
            if (instanceResult.isSuccess()) {
                String tags = instanceResult.getClans().stream()
                        .map(RemoteClanRef::getTag)
                        .collect(Collectors.joining(", "));
                if (tags.isEmpty()) {
                    tags = "-";
                }
                sender.sendMessage(plugin.getLang(
                        "clan-sync-instance-ok",
                        instanceResult.getGroupId(),
                        instanceResult.getClans().size(),
                        tags));
            } else {
                sender.sendMessage(plugin.getLang(
                        "clan-sync-instance-error",
                        instanceResult.getGroupId(),
                        instanceResult.getErrorMessage()));
            }
        }

        switch (result.getOutcome()) {
            case CLEARED:
                sender.sendMessage(plugin.getLang("clan-sync-result-cleared"));
                break;
            case AUTO_SELECTED:
            case SELECTED:
                RemoteClanRef selected = result.getCurrentSelection().orElseThrow();
                sender.sendMessage(plugin.getLang(
                        "clan-sync-result-selected",
                        selected.getName(),
                        selected.getGroupId(),
                        selected.getClanId()));
                if (target.isOnline()) {
                    target.sendMessage(plugin.getLang(
                            "clan-select-selected",
                            selected.getName(),
                            selected.getTag()));
                }
                break;
            case UNCHANGED:
                RemoteClanRef unchanged = result.getCurrentSelection().orElseThrow();
                sender.sendMessage(plugin.getLang(
                        "clan-sync-result-unchanged",
                        unchanged.getName(),
                        unchanged.getGroupId(),
                        unchanged.getClanId()));
                break;
            case PENDING:
                sender.sendMessage(plugin.getLang("clan-sync-result-pending", result.getTotalRemoteClans()));
                break;
            case NONE:
            default:
                sender.sendMessage(plugin.getLang("clan-sync-result-none"));
                break;
        }
    }

    @Subcommand("clearclanhistory|cch")
    @CommandPermission("titansbattle.clearclanhistory")
    @CommandCompletion("@players")
    @Description("{@@command.description.clearclanhistory}")
    public void clearClanHistory(CommandSender sender, OnlinePlayer target) {
        ClanLockManager clm = databaseManager.getClanLockManager();
        if (clm == null) {
            sender.sendMessage(plugin.getLang("clan-lock-unavailable"));
            return;
        }
        clm.clearHistory(target.getPlayer().getUniqueId());
        sender.sendMessage(plugin.getLang("clan-lock-cleared", target.getPlayer().getName()));
    }

}
