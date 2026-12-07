package me.roinujnosde.titansbattle.games;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.commands.TBCommands;
import me.roinujnosde.titansbattle.events.GroupWinEvent;
import me.roinujnosde.titansbattle.events.PlayerWinEvent;
import me.roinujnosde.titansbattle.hooks.discord.DiscordAnnounces;
import me.roinujnosde.titansbattle.league.LeaguePointsBridge;
import me.roinujnosde.titansbattle.managers.GroupManager;
import me.roinujnosde.titansbattle.types.*;
import me.roinujnosde.titansbattle.util.MessageUtil;
import me.roinujnosde.titansbattle.utils.Helper;
import me.roinujnosde.titansbattle.utils.SoundUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.ChatColor;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static me.roinujnosde.titansbattle.BaseGameConfiguration.Prize.FIRST;
import static me.roinujnosde.titansbattle.BaseGameConfiguration.Prize.SECOND;
import static me.roinujnosde.titansbattle.BaseGameConfiguration.Prize.THIRD;
import static me.roinujnosde.titansbattle.BaseGameConfiguration.Prize.KILLER;
import static me.roinujnosde.titansbattle.utils.SoundUtils.Type.VICTORY;

public class FreeForAllGame extends Game {

    private @Nullable Group winnerGroup;
    private @Nullable Group secondPlaceGroup;
    private @Nullable Group thirdPlaceGroup;
    private @Nullable Warrior killer;
    private @NotNull List<Warrior> winners = new ArrayList<>();
    private @Nullable List<Warrior> secondPlaceWinners;
    private @Nullable List<Warrior> thirdPlaceWinners;
    private final List<EliminationRecord> eliminationOrder = new ArrayList<>();
    private long startTime;
    private @Nullable BukkitTask deathmatchTask;
    private boolean deathmatchStarted;

    // Saved inventories for readd functionality
    private final Map<UUID, ItemStack[]> savedInventories = new HashMap<>();
    private final Map<UUID, ItemStack[]> savedArmor = new HashMap<>();
    private final Map<UUID, Integer> savedKillsBackup = new HashMap<>();
    private final Map<UUID, Location> spectatorRespawnLocations = new HashMap<>();

    private @Nullable BossBar deathmatchBossBar;
    private final Map<Warrior, Integer> earlyKillsCount = new HashMap<>();
    private final Map<Location, BlockState> lobbyCageSnapshot = new HashMap<>();
    private final Map<Location, BlockState> deathmatchCageSnapshot = new HashMap<>();
    private final Set<Location> lobbyProtectedCageBlocks = new HashSet<>();
    private final Set<Location> deathmatchProtectedCageBlocks = new HashSet<>();
    private @Nullable Location lobbyCageSpawn;
    private @Nullable Location deathmatchCageSpawn;
    private @Nullable Kit selectedRandomKit;

    private static class EliminationRecord {
        final Group group;
        final List<Warrior> members;
        final long timestamp;

        EliminationRecord(Group group, List<Warrior> members) {
            this.group = group;
            this.members = new ArrayList<>(members);
            this.timestamp = System.currentTimeMillis();
        }
    }

    public FreeForAllGame(TitansBattle plugin, GameConfiguration config) {
        super(plugin, config);
    }

    @Override
    public void start() {
        super.start();
        if (lobby && getConfig().isCageEnabled()) {
            createLobbyCage();
        }
    }

    @Override
    public void onDeath(@NotNull Warrior victim, @Nullable Warrior killer) {
        // Save inventory before processing death
        saveInventoryAsync(victim);
        saveKillCount(victim);
        Player victimPlayer = victim.toOnlinePlayer();
        if (!isLobby() && victimPlayer != null) {
            saveSpectatorRespawnLocation(victim, victimPlayer.getLocation());
        }

        if (!deathmatchStarted && killer != null) {
            earlyKillsCount.put(killer, earlyKillsCount.getOrDefault(killer, 0) + 1);
        }

        super.onDeath(victim, killer);
    }

    public void saveSpectatorRespawnLocation(@NotNull Warrior warrior, @NotNull Location location) {
        spectatorRespawnLocations.put(warrior.getUniqueId(), location.clone());
        TBCommands.savePendingSpectatorRespawnLocation(warrior.getUniqueId(), location);
    }

    public @Nullable Location getSpectatorRespawnLocation(@NotNull Warrior warrior) {
        Location location = spectatorRespawnLocations.get(warrior.getUniqueId());
        return location != null ? location.clone() : null;
    }

    public @Nullable Location consumeSpectatorRespawnLocation(@NotNull Warrior warrior) {
        TBCommands.clearPendingSpectatorRespawnLocation(warrior.getUniqueId());
        return spectatorRespawnLocations.remove(warrior.getUniqueId());
    }

    public void enterDeathSpectator(@NotNull Warrior warrior) {
        Player player = warrior.toOnlinePlayer();
        Location location = consumeSpectatorRespawnLocation(warrior);
        if (player == null || location == null) {
            return;
        }
        casualtiesWatching.add(warrior);
        TBCommands.enterSpectator(plugin, player, location);
    }

    private void saveInventoryAsync(@NotNull Warrior warrior) {
        Player player = warrior.toOnlinePlayer();
        if (player == null)
            return;

        // Copy inventory on main thread (Bukkit requires this)
        ItemStack[] inventory = player.getInventory().getContents().clone();
        ItemStack[] armor = player.getInventory().getArmorContents().clone();
        UUID uuid = warrior.getUniqueId();

        // Clone items asynchronously
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            ItemStack[] invCopy = Arrays.stream(inventory)
                    .map(item -> item != null ? item.clone() : null)
                    .toArray(ItemStack[]::new);
            ItemStack[] armorCopy = Arrays.stream(armor)
                    .map(item -> item != null ? item.clone() : null)
                    .toArray(ItemStack[]::new);

            // Store on main thread
            Bukkit.getScheduler().runTask(plugin, () -> {
                savedInventories.put(uuid, invCopy);
                savedArmor.put(uuid, armorCopy);
            });
        });
    }

    private void saveKillCount(@NotNull Warrior warrior) {
        int kills = killsCount.getOrDefault(warrior, 0);
        savedKillsBackup.put(warrior.getUniqueId(), kills);
    }

    /**
     * Re-adds a player to the game with their saved inventory.
     * 
     * @param warrior The warrior to re-add
     * @return true if the player was successfully re-added, false otherwise
     */
    public boolean readd(@NotNull Warrior warrior) {
        Player player = warrior.toOnlinePlayer();
        if (player == null)
            return false;

        UUID uuid = warrior.getUniqueId();
        if (!savedInventories.containsKey(uuid)) {
            return false;
        }

        TBCommands.stopSpectating(player);
        spectatorRespawnLocations.remove(uuid);
        TBCommands.clearPendingSpectatorRespawnLocation(uuid);

        // Remove from casualties and casualtiesWatching
        casualties.remove(warrior);
        casualtiesWatching.remove(warrior);

        // Re-add to participants
        if (!participants.contains(warrior)) {
            participants.add(warrior);
        }

        // Restore group
        if (!groups.containsKey(warrior)) {
            groups.put(warrior, warrior.getGroup());
        }
        removeEliminationRecordForGroup(getGroup(warrior));

        // Restore kills
        Integer savedKills = savedKillsBackup.get(uuid);
        if (savedKills != null) {
            killsCount.put(warrior, savedKills);
        }

        // Teleport to arena center
        Location destination = getReaddDestination();
        if (destination != null) {
            teleport(warrior, destination);
        }

        // Restore inventory
        ItemStack[] inv = savedInventories.get(uuid);
        ItemStack[] armor = savedArmor.get(uuid);
        if (inv != null) {
            player.getInventory().setContents(inv);
        }
        if (armor != null) {
            player.getInventory().setArmorContents(armor);
        }

        // Heal and set game mode
        healAndClearEffects(warrior);
        player.setGameMode(GameMode.SURVIVAL);
        player.setAllowFlight(false);
        player.setFlying(false);

        if (deathmatchStarted) {
            applyDeathmatchEffects(Collections.singletonList(warrior));
            if (deathmatchBossBar != null && player != null) {
                deathmatchBossBar.addPlayer(player);
            }
        }

        return true;
    }

    /**
     * Checks if a player can be re-added to the game.
     * 
     * @param warrior The warrior to check
     * @return true if the player has a saved inventory and can be re-added
     */
    public boolean canReadd(@NotNull Warrior warrior) {
        return savedInventories.containsKey(warrior.getUniqueId());
    }

    public boolean isDeathmatchStarted() {
        return deathmatchStarted;
    }

    public boolean isDeathmatchCageActive() {
        return deathmatchStarted && deathmatchCageSpawn != null;
    }

    public boolean isProtectedCageBlock(@NotNull Location location) {
        return lobbyProtectedCageBlocks.contains(location) || deathmatchProtectedCageBlocks.contains(location);
    }

    public boolean forceDeathmatch() {
        if (cancelled || deathmatchStarted || !battle) {
            return false;
        }

        cancelDeathmatchTask();
        startDeathmatch();
        return deathmatchStarted;
    }

    public boolean addLateParticipant(@NotNull Warrior warrior) {
        if (lobby || !canJoin(warrior, true)) {
            return false;
        }

        Player player = warrior.toOnlinePlayer();
        if (player == null) {
            return false;
        }

        Location destination = getLateJoinDestination();
        if (destination == null || !teleport(warrior, destination)) {
            player.sendMessage(getLang("teleport.error"));
            return false;
        }

        casualties.remove(warrior);
        casualtiesWatching.remove(warrior);
        if (!participants.contains(warrior)) {
            participants.add(warrior);
        }
        removeEliminationRecordForGroup(getGroup(warrior));
        lastCombatTime.put(warrior, System.currentTimeMillis());

        setKit(warrior);
        healAndClearEffects(warrior);
        SoundUtils.playSound(SoundUtils.Type.JOIN_GAME, plugin.getConfig(), player);
        player.setGameMode(GameMode.SURVIVAL);
        player.setAllowFlight(false);
        player.setFlying(false);
        player.sendMessage(getLang("objective"));

        if (deathmatchStarted) {
            applyDeathmatchEffects(Collections.singletonList(warrior));
            if (deathmatchBossBar != null) {
                deathmatchBossBar.addPlayer(player);
            }
        }

        if (gameLogger != null) {
            gameLogger.logLine("[+] " + warrior.getName() + " entrou no evento por comando da staff.");
        }
        return true;
    }

    @Override
    public boolean isInBattle(@NotNull Warrior warrior) {
        return battle && participants.contains(warrior);
    }

    @Override
    public @NotNull Collection<Warrior> getCurrentFighters() {
        return participants;
    }

    @Override
    protected @Nullable Location getLobbyJoinDestination() {
        if (getConfig().isCageEnabled()) {
            if (lobbyCageSpawn == null) {
                createLobbyCage();
            }
            if (lobbyCageSpawn != null) {
                return lobbyCageSpawn;
            }
        }
        return super.getLobbyJoinDestination();
    }

    @Override
    protected void processRemainingPlayers(@NotNull Warrior warrior) {
        if (cancelled) {
            return;
        }
        // Track elimination BEFORE checking remaining players
        trackEliminationIfNecessary(warrior);

        if (getConfig().isGroupMode()) {
            if (getGroupParticipants().size() == 1) {
                determinePodiumFromEliminations();
                killer = findKiller();
                getGroupParticipants().keySet().stream().findAny().ifPresent(g -> {
                    winnerGroup = g;
                    getParticipants().stream().filter(p -> sameEventGroup(g, p)).forEach(winners::add);
                });
                finish(false);
            }
        } else if (participants.size() == 1) {
            determinePodiumFromEliminations();
            killer = findKiller();
            winners = getParticipants();
            finish(false);
        }
    }

    private void trackEliminationIfNecessary(@NotNull Warrior warrior) {
        if (getConfig().isGroupMode()) {
            Group group = getGroup(warrior);
            // Check if this group will be eliminated after this warrior dies
            if (group != null) {
                // Count remaining alive members in this group after this warrior is removed
                long remainingMembers = getParticipants().stream()
                        .filter(p -> sameEventGroup(group, p) && !p.equals(warrior))
                        .count();

                // If no members left, this group is being eliminated
                if (remainingMembers == 0) {
                    List<Warrior> allGroupMembers = getCasualties().stream()
                            .filter(p -> sameEventGroup(group, p))
                            .collect(Collectors.toList());
                    allGroupMembers.add(warrior); // Include the current dying warrior
                    recordElimination(group, allGroupMembers);
                }
            }
        } else {
            // In individual mode, each warrior elimination is tracked individually
            eliminationOrder.add(new EliminationRecord(null, Collections.singletonList(warrior)));
        }
    }

    private boolean sameEventGroup(@Nullable Group group, @NotNull Warrior warrior) {
        return group != null && group.equals(getGroup(warrior));
    }

    private void recordElimination(@Nullable Group group, @NotNull List<Warrior> members) {
        removeEliminationRecordForGroup(group);
        List<Warrior> uniqueMembers = members.stream().distinct().collect(Collectors.toList());
        eliminationOrder.add(new EliminationRecord(group, uniqueMembers));
    }

    private void removeEliminationRecordForGroup(@Nullable Group group) {
        if (group == null) {
            return;
        }
        eliminationOrder.removeIf(record -> group.equals(record.group));
    }

    @Override
    protected void onLobbyEnd() {
        super.onLobbyEnd();
        this.startTime = System.currentTimeMillis();
        String clans = getParticipantClans();
        String players = getParticipantPlayers();
        int clanCount = getParticipantClanCount();
        int playerCount = getParticipants().size();
        broadcastKey("game_started", getConfig().getPreparationTime(), clans, clanCount, playerCount);

        DiscordAnnounces.announceStarted(getConfig().getName(), clans, players);

        if (getConfig().isCageEnabled() && lobbyCageSpawn != null) {
            processLobbyCageEnd();
            return;
        }

        teleportToArena(getParticipants());
        startPreparationAndDeathmatchSchedule();
    }

    private void processLobbyCageEnd() {
        if (getConfig().isRandomKitsEnabled()) {
            runRandomKitSelection(this::releaseLobbyCageAndStartPreparation);
            return;
        }
        releaseLobbyCageAndStartPreparation();
    }

    private void releaseLobbyCageAndStartPreparation() {
        restoreCage(lobbyCageSnapshot, lobbyProtectedCageBlocks);
        lobbyCageSpawn = null;
        startPreparationAndDeathmatchSchedule();
    }

    private void startPreparationAndDeathmatchSchedule() {
        startPreparation();
        scheduleDeathmatch();
    }

    private void runRandomKitSelection(@NotNull Runnable afterSelection) {
        Map<String, Kit> kits = getConfig().getRandomKits();
        if (kits.isEmpty()) {
            plugin.getLogger().warning(String.format("Game %s has random_kits.enabled but no random kits configured.",
                    getConfig().getName()));
            broadcastKey("random_kit_not_configured");
            afterSelection.run();
            return;
        }

        List<Map.Entry<String, Kit>> entries = new ArrayList<>(kits.entrySet());
        int animationTicks = Math.max(0, getConfig().getRandomKitsAnimationSeconds()) * 20;
        if (animationTicks <= 0) {
            Map.Entry<String, Kit> selected = randomKit(entries);
            applyRandomKit(selected.getValue());
            broadcastKey("random_kit_selected", selected.getKey());
            afterSelection.run();
            return;
        }

        BukkitTask task = new BukkitRunnable() {
            private int elapsedTicks;
            private Map.Entry<String, Kit> selected = randomKit(entries);

            @Override
            public void run() {
                if (cancelled) {
                    cancel();
                    return;
                }
                if (elapsedTicks >= animationTicks) {
                    applyRandomKit(selected.getValue());
                    broadcastKey("random_kit_selected", selected.getKey());
                    cancel();
                    afterSelection.run();
                    return;
                }
                selected = randomKit(entries);
                showRandomKitTitle(selected.getKey());
                elapsedTicks += 5;
            }
        }.runTaskTimer(plugin, 0L, 5L);
        addTask(task);
    }

    private @NotNull Map.Entry<String, Kit> randomKit(@NotNull List<Map.Entry<String, Kit>> entries) {
        return entries.get(ThreadLocalRandom.current().nextInt(entries.size()));
    }

    private void showRandomKitTitle(@NotNull String kitName) {
        String title = getLang("random_kit_rolling_title");
        String subtitle = getLang("random_kit_rolling_subtitle", kitName);
        getPlayerParticipantsStream().forEach(player -> player.sendTitle(title, subtitle, 0, 10, 0));
    }

    @Override
    protected void setKit(@NotNull Warrior warrior) {
        if (getConfig().isRandomKitsEnabled() && selectedRandomKit != null) {
            Player player = warrior.toOnlinePlayer();
            if (player != null) {
                Kit.clearInventory(player);
                selectedRandomKit.set(player);
            }
            return;
        }
        super.setKit(warrior);
    }

    private void applyRandomKit(@NotNull Kit kit) {
        selectedRandomKit = kit;
        for (Warrior warrior : getCurrentFighters()) {
            Player player = warrior.toOnlinePlayer();
            if (player == null) {
                continue;
            }
            Kit.clearInventory(player);
            kit.set(player);
        }
    }

    private void createLobbyCage() {
        lobbyCageSpawn = createCage(lobbyCageSnapshot, lobbyProtectedCageBlocks, getConfig().getCageSize());
    }

    private @Nullable Location createCage(@NotNull Map<Location, BlockState> cageSnapshot,
            @NotNull Set<Location> protectedBlocks, int configuredSize) {
        restoreCage(cageSnapshot, protectedBlocks);

        Location center = getConfig().getBorderCenter();
        if (center == null || center.getWorld() == null) {
            plugin.getLogger().warning(String.format("Could not create cage for game %s: no border center configured.",
                    getConfig().getName()));
            return null;
        }

        World world = center.getWorld();
        int size = Math.max(3, configuredSize);
        int height = Math.max(3, getConfig().getCageHeight());
        int centerX = center.getBlockX();
        int centerZ = center.getBlockZ();
        int minX = centerX - (size / 2);
        int minZ = centerZ - (size / 2);
        int maxX = minX + size - 1;
        int maxZ = minZ + size - 1;
        int floorY = clampCageFloorY(world, center.getBlockY() + Math.max(0, getConfig().getCageYOffset()), height);
        int ceilingY = floorY + height - 1;

        Material floorMaterial = getCageMaterial(getConfig().getCageFloorMaterial(), "floor");
        Material wallMaterial = getCageMaterial(getConfig().getCageWallMaterial(), "wall");
        Material ceilingMaterial = getCageMaterial(getConfig().getCageCeilingMaterial(), "ceiling");

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                boolean edge = x == minX || x == maxX || z == minZ || z == maxZ;
                for (int y = floorY; y <= ceilingY; y++) {
                    Material material = Material.AIR;
                    if (y == floorY) {
                        material = floorMaterial;
                    } else if (y == ceilingY) {
                        material = ceilingMaterial;
                    } else if (edge) {
                        material = wallMaterial;
                    }

                    Block block = world.getBlockAt(x, y, z);
                    Location location = block.getLocation();
                    cageSnapshot.put(location, block.getState());
                    block.setType(material);
                    placedBlocks.remove(location);
                    if (material != Material.AIR) {
                        protectedBlocks.add(location);
                    }
                }
            }
        }

        return new Location(world, centerX + 0.5, floorY + 1, centerZ + 0.5);
    }

    private int clampCageFloorY(@NotNull World world, int configuredFloorY, int height) {
        int maxFloorY = world.getMaxHeight() - height;
        int floorY = Math.min(configuredFloorY, maxFloorY);
        return Math.max(world.getMinHeight(), floorY);
    }

    private @NotNull Material getCageMaterial(@Nullable String configuredMaterial, @NotNull String part) {
        Material material = configuredMaterial != null ? Material.matchMaterial(configuredMaterial) : null;
        if (material == null || !material.isBlock()) {
            plugin.getLogger().warning(String.format("Invalid cage %s material '%s' in game %s. Using GLASS.",
                    part, configuredMaterial, getConfig().getName()));
            return Material.GLASS;
        }
        return material;
    }

    private void restoreCage(@NotNull Map<Location, BlockState> cageSnapshot,
            @NotNull Set<Location> protectedBlocks) {
        for (Map.Entry<Location, BlockState> entry : cageSnapshot.entrySet()) {
            placedBlocks.remove(entry.getKey());
            entry.getValue().update(true, false);
        }
        cageSnapshot.clear();
        protectedBlocks.clear();
    }

    private void determinePodiumFromEliminations() {
        // Second place: last eliminated team (lost in finals)
        if (eliminationOrder.size() >= 1) {
            EliminationRecord secondPlace = eliminationOrder.get(eliminationOrder.size() - 1);
            secondPlaceGroup = secondPlace.group;
            secondPlaceWinners = new ArrayList<>(secondPlace.members);
        }

        // Third place: second-to-last eliminated team (lost in semifinals)
        if (eliminationOrder.size() >= 2) {
            EliminationRecord thirdPlace = eliminationOrder.get(eliminationOrder.size() - 2);
            thirdPlaceGroup = thirdPlace.group;
            thirdPlaceWinners = new ArrayList<>(thirdPlace.members);
        }
    }

    @Override
    protected void processWinners(boolean awardAllPrizes) {
        String gameName = getConfig().getName();
        Winners today = databaseManager.getTodaysWinners();
        if (getConfig().isUseKits() || getConfig().isRandomKitsEnabled()) {
            winners.forEach(Kit::clearInventory);
            if (secondPlaceWinners != null) {
                secondPlaceWinners.forEach(Kit::clearInventory);
            }
            if (thirdPlaceWinners != null) {
                thirdPlaceWinners.forEach(Kit::clearInventory);
            }
        }
        if (winnerGroup != null) {
            Bukkit.getPluginManager().callEvent(new GroupWinEvent(winnerGroup));
            winnerGroup.getData().increaseVictories(gameName);
            today.setWinnerGroup(gameName, winnerGroup.getName());
            getCasualties().stream().filter(p -> sameEventGroup(winnerGroup, p)).forEach(winners::add);
        }

        SoundUtils.playSound(VICTORY, plugin.getConfig(), winners, secondPlaceWinners, thirdPlaceWinners);
        PlayerWinEvent event = new PlayerWinEvent(this, winners);
        Bukkit.getPluginManager().callEvent(event);

        if (killer != null) {
            plugin.getGameManager().setKiller(getConfig(), killer, null);
            SoundUtils.playSound(VICTORY, plugin.getConfig(), killer.toOnlinePlayer());
            discordAnnounce("discord_who_won_killer", killer.getName(), killsCount.get(killer));
            givePrizes(KILLER, null, Collections.singletonList(killer));
            today.setKiller(gameName, killer.getUniqueId());
        }

        today.setWinners(gameName, Helper.warriorListToUuidList(winners));
        if (secondPlaceWinners != null) {
            today.setSecondPlaceWinners(gameName, Helper.warriorListToUuidList(secondPlaceWinners));
            if (secondPlaceGroup != null) {
                today.setSecondPlaceGroup(gameName, secondPlaceGroup.getName());
            }
        }
        if (thirdPlaceWinners != null) {
            today.setThirdPlaceWinners(gameName, Helper.warriorListToUuidList(thirdPlaceWinners));
            if (thirdPlaceGroup != null) {
                today.setThirdPlaceGroup(gameName, thirdPlaceGroup.getName());
            }
        }

        String winnerName = getWinnerName(winnerGroup, winners);
        String secondPlaceName = getWinnerName(secondPlaceGroup, secondPlaceWinners);
        String thirdPlaceName = getWinnerName(thirdPlaceGroup, thirdPlaceWinners);
        long duration = getEventDurationMinutes();

        if (secondPlaceWinners != null || thirdPlaceWinners != null) {
            int winnerPlayersCount = winners != null ? winners.size() : 0;
            int winnerKillsCount = getWinnerGroupTotalKills();
            int secondPlacePlayersCount = secondPlaceWinners != null ? secondPlaceWinners.size() : 0;
            int secondPlaceKillsCount = getGroupKills(secondPlaceGroup, secondPlaceWinners);
            int thirdPlacePlayersCount = thirdPlaceWinners != null ? thirdPlaceWinners.size() : 0;
            int thirdPlaceKillsCount = getGroupKills(thirdPlaceGroup, thirdPlaceWinners);

            int winnerPoints = getConfig().getLeaguePointsFirst();
            int winnerKillsPoints = winnerKillsCount * getConfig().getLeaguePointsKill();
            int secondPlacePoints = getConfig().getLeaguePointsSecond();
            int secondPlaceKillsPoints = secondPlaceKillsCount * getConfig().getLeaguePointsKill();
            int thirdPlacePoints = getConfig().getLeaguePointsThird();
            int thirdPlaceKillsPoints = thirdPlaceKillsCount * getConfig().getLeaguePointsKill();

            killer = findKiller();
            int killerKillsCount = killer != null && killsCount.containsKey(killer) ? killsCount.get(killer) : 0;
            broadcastKey("who_won_freeforall_podium",
                    winnerName, winnerPoints, winnerPlayersCount, winnerKillsCount, winnerKillsPoints,
                    secondPlaceName, secondPlacePoints, secondPlacePlayersCount, secondPlaceKillsCount,
                    secondPlaceKillsPoints,
                    thirdPlaceName, thirdPlacePoints, thirdPlacePlayersCount, thirdPlaceKillsCount,
                    thirdPlaceKillsPoints,
                    duration,
                    killer.getName(), killerKillsCount);

            if (gameLogger != null) {
                gameLogger.logLine("==== CLASSIFICACAO FINAL ====");

                int killPoints = getConfig().getLeaguePointsKill();
                int earlyBonus = getConfig().getEarlyKillPointsBonus();

                int winnerEarlyKills = getGroupEarlyKills(winnerGroup, winners);
                int winnerDMKills = winnerKillsCount - winnerEarlyKills;
                gameLogger.logLine("🏆 1º LUGAR: " + winnerName + " (" + winnerPoints + " pts)");
                gameLogger.logLine("   | Participantes: " + winnerPlayersCount);
                gameLogger.logLine("   | Kills antes Deathmatch: " + winnerEarlyKills + " ("
                        + (winnerEarlyKills * (killPoints + earlyBonus)) + " pts)");
                gameLogger.logLine("   | Kills depois Deathmatch: " + winnerDMKills + " ("
                        + (winnerDMKills * killPoints) + " pts)");
                gameLogger.logLine("   | Kills Totais: " + winnerKillsCount + " ("
                        + ((winnerEarlyKills * (killPoints + earlyBonus)) + (winnerDMKills * killPoints)) + " pts)");

                int secondEarlyKills = getGroupEarlyKills(secondPlaceGroup, secondPlaceWinners);
                int secondDMKills = secondPlaceKillsCount - secondEarlyKills;
                gameLogger.logLine("🥈 2º LUGAR: " + secondPlaceName + " (" + secondPlacePoints + " pts)");
                gameLogger.logLine("   | Participantes: " + secondPlacePlayersCount);
                gameLogger.logLine("   | Kills antes Deathmatch: " + secondEarlyKills + " ("
                        + (secondEarlyKills * (killPoints + earlyBonus)) + " pts)");
                gameLogger.logLine("   | Kills depois Deathmatch: " + secondDMKills + " ("
                        + (secondDMKills * killPoints) + " pts)");
                gameLogger.logLine("   | Kills Totais: " + secondPlaceKillsCount + " ("
                        + ((secondEarlyKills * (killPoints + earlyBonus)) + (secondDMKills * killPoints)) + " pts)");

                int thirdEarlyKills = getGroupEarlyKills(thirdPlaceGroup, thirdPlaceWinners);
                int thirdDMKills = thirdPlaceKillsCount - thirdEarlyKills;
                gameLogger.logLine("🥉 3º LUGAR: " + thirdPlaceName + " (" + thirdPlacePoints + " pts)");
                gameLogger.logLine("   | Participantes: " + thirdPlacePlayersCount);
                gameLogger.logLine("   | Kills antes Deathmatch: " + thirdEarlyKills + " ("
                        + (thirdEarlyKills * (killPoints + earlyBonus)) + " pts)");
                gameLogger.logLine(
                        "   | Kills depois Deathmatch: " + thirdDMKills + " (" + (thirdDMKills * killPoints) + " pts)");
                gameLogger.logLine("   | Kills Totais: " + thirdPlaceKillsCount + " ("
                        + ((thirdEarlyKills * (killPoints + earlyBonus)) + (thirdDMKills * killPoints)) + " pts)");

                gameLogger.logLine("==================================");
                gameLogger.logLine("⭐ MVP (Mais Abates): " + (killer != null ? killer.getName() : "N/A") + " com "
                        + killerKillsCount + " eliminações");
                gameLogger.logLine("⏱️ Tempo de Evento: " + duration + " minutos");

                gameLogger.logLine("==== Outros Participantes ====");
                List<Group> allGroups = getParticipants().stream()
                        .map(this::getGroup)
                        .filter(java.util.Objects::nonNull)
                        .distinct()
                        .collect(Collectors.toList());

                for (Group g : allGroups) {
                    if (g.equals(winnerGroup) || g.equals(secondPlaceGroup) || g.equals(thirdPlaceGroup))
                        continue;
                    List<Warrior> groupWarriors = getParticipants().stream().filter(w -> sameEventGroup(g, w))
                            .collect(Collectors.toList());
                    int gTotalKills = getGroupKills(g, groupWarriors);
                    int gEarlyKills = getGroupEarlyKills(g, groupWarriors);
                    int gDMKills = gTotalKills - gEarlyKills;
                    gameLogger.logLine("🔸 " + g.getName());
                    gameLogger.logLine("   | Participantes: " + groupWarriors.size());
                    gameLogger.logLine("   | Kills antes Deathmatch: " + gEarlyKills + " ("
                            + (gEarlyKills * (killPoints + earlyBonus)) + " pts)");
                    gameLogger.logLine(
                            "   | Kills depois Deathmatch: " + gDMKills + " (" + (gDMKills * killPoints) + " pts)");
                    gameLogger.logLine("   | Kills Totais: " + gTotalKills + " ("
                            + ((gEarlyKills * (killPoints + earlyBonus)) + (gDMKills * killPoints)) + " pts)");
                }

                gameLogger.logLine("==================================");
                gameLogger.logLine("==== RELATÓRIO DE DANO ====");

                List<Map.Entry<Warrior, Double>> dmgList = new ArrayList<>(getDamageDealtMap().entrySet());
                dmgList.sort((a, b) -> b.getValue().compareTo(a.getValue()));

                for (Map.Entry<Warrior, Double> entry : dmgList) {
                    Warrior w = entry.getKey();
                    int kills = killsCount.getOrDefault(w, 0);
                    gameLogger.logLine("⚔️ " + w.getName() + " -> Dano Causado: "
                            + String.format(Locale.US, "%.2f", entry.getValue()) + " | Eliminações: " + kills);
                }
            }
            DiscordAnnounces.announceEnded(
                    gameName, winnerName, winnerPoints, winnerPlayersCount, winnerKillsCount, winnerKillsPoints,
                    secondPlaceName, secondPlacePoints, secondPlacePlayersCount, secondPlaceKillsCount,
                    secondPlaceKillsPoints,
                    thirdPlaceName, thirdPlacePoints, thirdPlacePlayersCount, thirdPlaceKillsCount,
                    thirdPlaceKillsPoints,
                    duration,
                    killer.getName(), killerKillsCount,
                    gameLogger != null ? gameLogger.getLogFile() : null);
            discordAnnounce("discord_who_won_freeforall_podium",
                    winnerName, winnerPoints, winnerPlayersCount, winnerKillsCount, winnerKillsPoints,
                    secondPlaceName, secondPlacePoints, secondPlacePlayersCount, secondPlaceKillsCount,
                    secondPlaceKillsPoints,
                    thirdPlaceName, thirdPlacePoints, thirdPlacePlayersCount, thirdPlaceKillsCount,
                    thirdPlaceKillsPoints,
                    duration,
                    killer.getName(), killerKillsCount);
        } else {
            int totalKills = getWinnerGroupTotalKills();
            int totalPlayers = getWinnerGroupTotalPlayers();
            broadcastKey("who_won", winnerName, totalKills, totalPlayers, duration);
            discordAnnounce("discord_who_won", winnerName);
        }

        winners.forEach(w -> w.increaseVictories(gameName));
        givePrizes(FIRST, winnerGroup, winners);
        givePrizes(SECOND, secondPlaceGroup, secondPlaceWinners);
        givePrizes(THIRD, thirdPlaceGroup, thirdPlaceWinners);
        // Schedule sync command after 5 seconds
        Bukkit.getScheduler().runTaskLater(plugin,
                () -> Bukkit.getServer().dispatchCommand(Bukkit.getConsoleSender(), "sync all uclan reload addons"),
                100L);

        // League points integration
        GameConfiguration config = getConfig();
        String eventName = getEventNameForLeague();
        LeaguePointsBridge bridge = plugin.getLeaguePointsBridge();
        String game = config.getName();
        String date = LeaguePointsBridge.leagueDate();
        if (awardAllPrizes) {
            if (winnerGroup != null && config.getLeaguePointsFirst() > 0) {
                if (winnerGroup instanceof SelectedClanGroup selected) {
                    var ref = selected.getRemoteClanRef();
                    bridge.award(ref, config.getLeaguePointsFirst(), "1º Lugar - " + eventName,
                            LeaguePointsBridge.placeKey(game, date, 1, ref.getGroupId(), ref.getClanId()));
                } else {
                    plugin.getLogger().warning(
                            "Skipping league points for non-selected-clan group: " + winnerGroup.getName());
                }
            }
            if (secondPlaceGroup != null && config.getLeaguePointsSecond() > 0) {
                if (secondPlaceGroup instanceof SelectedClanGroup selected) {
                    var ref = selected.getRemoteClanRef();
                    bridge.award(ref, config.getLeaguePointsSecond(), "2º Lugar - " + eventName,
                            LeaguePointsBridge.placeKey(game, date, 2, ref.getGroupId(), ref.getClanId()));
                } else {
                    plugin.getLogger().warning(
                            "Skipping league points for non-selected-clan group: " + secondPlaceGroup.getName());
                }
            }
            if (thirdPlaceGroup != null && config.getLeaguePointsThird() > 0) {
                if (thirdPlaceGroup instanceof SelectedClanGroup selected) {
                    var ref = selected.getRemoteClanRef();
                    bridge.award(ref, config.getLeaguePointsThird(), "3º Lugar - " + eventName,
                            LeaguePointsBridge.placeKey(game, date, 3, ref.getGroupId(), ref.getClanId()));
                } else {
                    plugin.getLogger().warning(
                            "Skipping league points for non-selected-clan group: " + thirdPlaceGroup.getName());
                }
            }
        }

        // Award kill points to all participants who got kills
        int killPoints = config.getLeaguePointsKill();
        int earlyBonus = config.getEarlyKillPointsBonus();
        if (killPoints > 0 || earlyBonus > 0) {
            for (Map.Entry<Warrior, Integer> entry : getKillsCount().entrySet()) {
                Warrior killerPlayer = entry.getKey();
                int kills = entry.getValue();
                if (kills > 0) {
                    Group killerGroup = getGroup(killerPlayer);
                    if (killerGroup != null) {
                        int earlyKills = earlyKillsCount.getOrDefault(killerPlayer, 0);
                        int totalPoints = (killPoints * kills) + (earlyBonus * earlyKills);

                        String reason = "Kills (" + kills + "x)";
                        if (earlyKills > 0) {
                            reason += " + Early Game Bonus (" + earlyKills + "x)";
                        }
                        reason += " - " + eventName;

                        if (killerGroup instanceof SelectedClanGroup selected) {
                            var ref = selected.getRemoteClanRef();
                            bridge.award(ref, totalPoints, reason,
                                    LeaguePointsBridge.killKey(game, date, ref.getGroupId(), ref.getClanId(),
                                            killerPlayer.getUniqueId(), LeaguePointsBridge.BATCH_KILL_VICTIM));
                        } else {
                            plugin.getLogger().warning(
                                    "Skipping league points for non-selected-clan group: " + killerGroup.getName());
                        }

                        if (gameLogger != null) {
                            int dmKills = kills - earlyKills;
                            String logMsg = String.format("%d Eliminações [%d na Fase Inicial (+%d pts)", kills,
                                    earlyKills,
                                    earlyKills * earlyBonus);
                            if (dmKills > 0) {
                                logMsg += String.format(" e %d no DM", dmKills);
                            }
                            logMsg += "]";
                            gameLogger.logLine("📊 Pontuação: " + killerPlayer.getName() + " (Clã "
                                    + killerGroup.getName() + ") gerou " + totalPoints + " pts -> " + logMsg);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void setWinner(@NotNull Warrior warrior) {
        if (!isParticipant(warrior)) {
            return;
        }
        determinePodiumFromEliminations();
        killer = findKiller();
        if (getConfig().isGroupMode()) {
            winnerGroup = getGroup(warrior);
            if (winnerGroup != null) {
                winners = getParticipants().stream().filter(p -> sameEventGroup(winnerGroup, p))
                        .collect(Collectors.toList());
            } else {
                winners.add(warrior);
            }
        } else {
            winners.add(warrior);
        }
        finish(false);
    }

    @Override
    protected @NotNull String getGameInfoMessage() {
        String groupsText = "";
        GroupManager groupManager = plugin.getGroupManager();
        if (groupManager != null && getConfig().isGroupMode()) {
            groupsText = groupManager.buildStringFrom(getGroupParticipants().keySet());
        }
        return MessageFormat.format(getLang("game_info"),
                getParticipants().size(), getGroupParticipants().size(), groupsText, getEventDurationMinutes());
    }

    @NotNull
    private String getWinnerName(@Nullable Group group, @Nullable List<Warrior> warriors) {
        String name = getLang("no_winner_tournament");
        if (getConfig().isGroupMode()) {
            if (group != null) {
                name = group.getName();
            }
        } else if (warriors != null && !warriors.isEmpty()) {
            name = warriors.get(0).getName();
        }
        return name;
    }

    private int getWinnerGroupTotalKills() {
        if (winnerGroup == null) {
            return 0;
        }
        return killsCount.entrySet().stream()
                .filter(entry -> sameEventGroup(winnerGroup, entry.getKey()))
                .mapToInt(Map.Entry::getValue)
                .sum();
    }

    private int getWinnerGroupTotalPlayers() {
        if (winnerGroup == null) {
            return 0;
        }
        // Count participants who are members of the winnerGroup
        return (int) getParticipants().stream().filter(p -> sameEventGroup(winnerGroup, p)).count();
    }

    private long getEventDurationMinutes() {
        if (startTime == 0) {
            return 0;
        }
        return (System.currentTimeMillis() - startTime) / 60000;
    }

    private String getParticipantClans() {
        return getParticipants().stream()
                .map(this::getGroup)
                .filter(g -> g != null)
                .map(Group::getName)
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private String getParticipantPlayers() {
        return getParticipants().stream()
                .map(warrior -> warrior.getName())
                .filter(g -> g != null)
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private int getParticipantClanCount() {
        return (int) getParticipants().stream()
                .map(this::getGroup)
                .filter(g -> g != null)
                .map(Group::getName)
                .distinct()
                .count();
    }

    private int getGroupEarlyKills(@Nullable Group group, @Nullable List<Warrior> warriors) {
        if (group == null || warriors == null) {
            return 0;
        }
        return earlyKillsCount.entrySet().stream()
                .filter(entry -> sameEventGroup(group, entry.getKey()))
                .mapToInt(Map.Entry::getValue)
                .sum();
    }

    private int getGroupKills(@Nullable Group group, @Nullable List<Warrior> warriors) {
        if (group == null || warriors == null) {
            return 0;
        }
        return killsCount.entrySet().stream()
                .filter(entry -> sameEventGroup(group, entry.getKey()))
                .mapToInt(Map.Entry::getValue)
                .sum();
    }

    @Override
    public void finish(boolean cancelled) {
        // Clear saved inventories when game ends
        savedInventories.clear();
        savedArmor.clear();
        savedKillsBackup.clear();
        spectatorRespawnLocations.clear();
        cancelDeathmatchTask();
        clearDeathmatchEffects();
        restoreCage(lobbyCageSnapshot, lobbyProtectedCageBlocks);
        restoreCage(deathmatchCageSnapshot, deathmatchProtectedCageBlocks);
        lobbyCageSpawn = null;
        deathmatchCageSpawn = null;
        deathmatchStarted = false;
        selectedRandomKit = null;
        if (getConfig().isRandomKitsEnabled()) {
            getPlayerParticipantsStream().forEach(Kit::clearInventory);
        }

        if (deathmatchBossBar != null) {
            deathmatchBossBar.removeAll();
            deathmatchBossBar = null;
        }

        super.finish(cancelled);
        earlyKillsCount.clear();
    }

    @Override
    public void finish(boolean cancelled, boolean awardKillPoints) {
        // Clear saved inventories when game ends
        savedInventories.clear();
        savedArmor.clear();
        savedKillsBackup.clear();
        spectatorRespawnLocations.clear();
        cancelDeathmatchTask();
        clearDeathmatchEffects();
        restoreCage(lobbyCageSnapshot, lobbyProtectedCageBlocks);
        restoreCage(deathmatchCageSnapshot, deathmatchProtectedCageBlocks);
        lobbyCageSpawn = null;
        deathmatchCageSpawn = null;
        deathmatchStarted = false;
        selectedRandomKit = null;
        if (getConfig().isRandomKitsEnabled()) {
            getPlayerParticipantsStream().forEach(Kit::clearInventory);
        }

        if (deathmatchBossBar != null) {
            deathmatchBossBar.removeAll();
            deathmatchBossBar = null;
        }

        super.finish(cancelled, awardKillPoints);
        earlyKillsCount.clear();
    }

    private void scheduleDeathmatch() {
        Integer minutes = getConfig().getDeathmatchAfterMinutes();
        if (minutes == null || minutes <= 0) {
            return;
        }

        long delayTicks = (getConfig().getPreparationTime() + (minutes * 60L)) * 20L;
        deathmatchTask = Bukkit.getScheduler().runTaskLater(plugin, this::startDeathmatch, delayTicks);
        addTask(deathmatchTask);
    }

    private void startDeathmatch() {
        if (cancelled || deathmatchStarted || !battle) {
            return;
        }
        deathmatchStarted = true;

        List<Warrior> targets = new ArrayList<>(getParticipants());
        if (targets.isEmpty()) {
            return;
        }

        applyDeathmatchEffects(targets);

        String title = getConfig().getDeathmatchBossbarTitle();
        if (title != null && !title.isEmpty()) {
            deathmatchBossBar = Bukkit.createBossBar(
                    MessageUtil.toLegacy(MessageUtil.parse(title)),
                    BarColor.RED,
                    BarStyle.SOLID);
            for (Warrior warrior : targets) {
                Player p = warrior.toOnlinePlayer();
                if (p != null) {
                    deathmatchBossBar.addPlayer(p);
                }
            }
        }
        broadcastKey("deathmatch_started", title != null ? title : "&c&lDEATHMATCH INICIOU!");

        if (getConfig().isDeathmatchCageEnabled()) {
            startDeathmatchCagePreparation(targets);
        }
    }

    private void startDeathmatchCagePreparation(@NotNull List<Warrior> targets) {
        deathmatchCageSpawn = createCage(deathmatchCageSnapshot, deathmatchProtectedCageBlocks,
                getConfig().getDeathmatchCageSize());
        if (deathmatchCageSpawn == null) {
            return;
        }

        cancelBorderTask();
        resetWorldBorderToInitialSize();
        teleport(targets, deathmatchCageSpawn);
        battle = false;

        int preparationSeconds = Math.max(0, getConfig().getDeathmatchPreparationTime());
        if (preparationSeconds <= 0) {
            releaseDeathmatchCage();
            return;
        }

        addTask(new CountdownTitleTask(targets, preparationSeconds).runTaskTimer(plugin, 0L, 20L));
        addTask(Bukkit.getScheduler().runTaskLater(plugin, this::releaseDeathmatchCage, preparationSeconds * 20L));
    }

    private void releaseDeathmatchCage() {
        if (!cancelled && deathmatchStarted) {
            battle = true;
            broadcastKey("deathmatch_cage_released");
        }
    }

    private void applyDeathmatchEffects(@NotNull Collection<Warrior> warriors) {
        for (Warrior warrior : warriors) {
            Player player = warrior.toOnlinePlayer();
            if (player == null) {
                continue;
            }
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1, false, true));
            player.addPotionEffect(
                    new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 1, false, true));
        }
    }

    private void clearDeathmatchEffects() {
        Collection<Warrior> warriors = new ArrayList<>(getParticipants());
        warriors.addAll(getCasualties());
        for (Warrior warrior : warriors) {
            Player player = warrior.toOnlinePlayer();
            if (player == null) {
                continue;
            }
            player.removePotionEffect(PotionEffectType.SPEED);
            player.removePotionEffect(PotionEffectType.STRENGTH);
        }
    }

    private void cancelDeathmatchTask() {
        if (deathmatchTask != null) {
            deathmatchTask.cancel();
            deathmatchTask = null;
        }
    }

    private @Nullable Location getReaddDestination() {
        if (deathmatchStarted) {
            if (deathmatchCageSpawn != null) {
                return deathmatchCageSpawn;
            }
            Location entrance = getRandomDeathmatchEntrance();
            if (entrance != null) {
                return entrance;
            }
        }

        Location center = getConfig().getBorderCenter();
        if (center != null) {
            return center;
        }

        Map<Integer, Location> entrances = getConfig().getArenaEntrances();
        if (!entrances.isEmpty()) {
            return entrances.values().iterator().next();
        }
        return null;
    }

    private @Nullable Location getLateJoinDestination() {
        if (deathmatchStarted) {
            if (deathmatchCageSpawn != null) {
                return deathmatchCageSpawn;
            }
            Location deathmatchEntrance = getRandomDeathmatchEntrance();
            if (deathmatchEntrance != null) {
                return deathmatchEntrance;
            }
        }

        Map<Integer, Location> entrances = getConfig().getArenaEntrances();
        if (!entrances.isEmpty()) {
            List<Location> locations = new ArrayList<>(entrances.values());
            return locations.get(ThreadLocalRandom.current().nextInt(locations.size()));
        }
        return getConfig().getBorderCenter();
    }

    private @Nullable Location getRandomDeathmatchEntrance() {
        Map<Integer, Location> entrances = getConfig().getDeathmatchEntrances();
        if (entrances.isEmpty()) {
            return null;
        }
        List<Location> locations = new ArrayList<>(entrances.values());
        return locations.get(ThreadLocalRandom.current().nextInt(locations.size()));
    }
}
