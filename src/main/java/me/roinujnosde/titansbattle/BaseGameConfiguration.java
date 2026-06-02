package me.roinujnosde.titansbattle;

import me.roinujnosde.titansbattle.serialization.ConfigUtils;
import me.roinujnosde.titansbattle.serialization.Path;
import me.roinujnosde.titansbattle.types.Kit;
import me.roinujnosde.titansbattle.types.Prizes;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.*;
import java.util.logging.Logger;

@SuppressWarnings("FieldMayBeFinal")
public abstract class BaseGameConfiguration implements ConfigurationSerializable {

    public enum Destination {
        EXIT, LOBBY, WATCHROOM, BORDER_CENTER
    }

    protected transient File file;
    protected transient FileConfiguration fileConfiguration;

    protected String name;
    protected Boolean groupMode = false;
    protected Boolean clearItemsOnDeath = false;
    protected Boolean keepExp = false;
    protected Boolean useKits = false;
    protected Kit kit;
    @Path("items.whitelist")
    protected List<String> whitelistedItems;
    @Path("items.blacklist")
    protected List<String> blacklistedItems;
    @Path("prizes")
    private Map<String, Prizes> prizesMap = createPrizesMap();

    protected Boolean pvp = true;
    @Path("damage-type.melee")
    protected Boolean meleeDamage = true;
    @Path("damage-type.ranged")
    protected Boolean rangedDamage = true;
    @Path("minimum.players")
    protected Integer minimumPlayers = 2;
    @Path("maximum.players")
    protected Integer maximumPlayers = 100;

    @Path("announcement.starting.times")
    protected Integer announcementStartingTimes = 5;
    @Path("announcement.starting.interval")
    protected Integer announcementStartingInterval = 20;

    @Path("destination.watchroom")
    protected Location watchroom;
    @Path("destination.exit")
    protected Location exit;
    @Path("destination.lobby")
    protected Location lobby;
    @Path("destination.arena_entrances")
    protected Map<Integer, Location> arenaEntrances = new HashMap<>();
    @Path("destination.deathmatch_entrances")
    protected Map<Integer, Location> deathmatchEntrances = new HashMap<>();
    @Path("destination.border_center")
    protected Location borderCenter;
    private static final String WATCHROOM_LOCATION = "watchroom";
    private static final String EXIT_LOCATION = "exit";
    private static final String LOBBY_LOCATION = "lobby";
    private static final String BORDER_CENTER_LOCATION = "borderCenter";
    private static final String ARENA_ENTRANCE_LOCATION_PREFIX = "arenaEntrances.";
    private static final String DEATHMATCH_ENTRANCE_LOCATION_PREFIX = "deathmatchEntrances.";
    private transient Map<String, String> locationWorldNames = new HashMap<>();
    @Path("teleport.to_arena_entrances")
    protected Boolean teleportToArenaEntrances = true;

    @Path("time.preparation")
    protected Integer preparationTime = 30;
    @Path("time.expiration")
    protected Integer expirationTime = 3600;
    @Path("time.deathmatch_after_minutes")
    protected Integer deathmatchAfterMinutes = 0;
    @Path("bossbar.deathmatch_title")
    protected String deathmatchBossbarTitle = "&c&lDEATHMATCH!";
    @Path("allow_block_place")
    protected Boolean allowBlockPlace = false;
    @Path("allow_block_break")
    protected Boolean allowBlockBreak = false;
    @Path("allow_break_only_placed_blocks")
    protected Boolean allowBreakOnlyPlacedBlocks = false;
    @Path("auto_remove_blocks")
    protected List<String> autoRemoveBlocks = new ArrayList<>();
    @Path("whitelisted_drop_materials")
    protected List<String> whitelistedDropMaterials;
    @Path("drop_broken_blocks")
    protected Boolean dropBrokenBlocks = false;
    @Path("points.early_kill_bonus")
    protected Integer earlyKillPointsBonus = 1;
    @Path("combat.anti_camp.enabled")
    protected Boolean antiCampEnabled = false;
    @Path("combat.anti_camp.minutes_inactive")
    protected Integer antiCampMinutesInactive = 3;

    @Path("run_commands.on_start")
    protected @Nullable List<String> commandsOnStart;
    @Path("run_commands.before_battle")
    protected @Nullable List<String> commandsBeforeBattle;
    @Path("run_commands.after_battle")
    protected @Nullable List<String> commandsAfterBattle;

    @Path("worldborder.enable")
    protected Boolean worldBorder = false;
    @Path("worldborder.initial_size")
    protected Integer borderInitialSize = 5000;
    @Path("worldborder.final_size")
    protected Integer borderFinalSize = 500;
    @Path("worldborder.shrink")
    protected Integer borderShrink = 25;
    @Path("worldborder.interval")
    protected Integer borderInterval = 120;
    @Path("worldborder.damage")
    protected Double borderDamage = 5.0;

    @Path("minigame.kill_the_killer.enabled")
    protected Boolean minigameKillTheKillerEnabled = false;
    @Path("minigame.kill_the_killer.chance")
    protected Double minigameKillTheKillerChance = 10.0;
    @Path("minigame.kill_the_killer.interval")
    protected Integer minigameKillTheKillerInterval = 300;
    @Path("minigame.kill_the_killer.duration")
    protected Integer minigameKillTheKillerDuration = 120;
    @Path("minigame.kill_the_killer.points")
    protected Integer minigameKillTheKillerPoints = 5;

    public @NotNull FileConfiguration getFileConfiguration() {
        if (fileConfiguration == null) {
            throw new IllegalStateException();
        }
        return fileConfiguration;
    }

    public void setFileConfiguration(@NotNull FileConfiguration fileConfiguration) {
        this.fileConfiguration = fileConfiguration;
    }

    public @NotNull File getFile() {
        if (file == null) {
            throw new IllegalStateException();
        }
        return file;
    }

    public void setFile(@NotNull File file) {
        this.file = file;
    }

    @Override
    public Map<String, Object> serialize() {
        return ConfigUtils.serialize(this);
    }

    @NotNull
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Boolean locationsSet() {
        return hasLoadedWorld(ARENA_ENTRANCE_LOCATION_PREFIX + 1, arenaEntrances.get(1))
                && hasLoadedWorld(EXIT_LOCATION, exit)
                && hasLoadedWorld(LOBBY_LOCATION, lobby)
                && hasLoadedWorld(WATCHROOM_LOCATION, watchroom)
                && (!worldBorder || hasLoadedWorld(BORDER_CENTER_LOCATION, borderCenter));
    }

    public abstract Integer getMinimumGroups();

    public abstract Integer getMaximumPlayersPerGroup();

    public abstract Integer getMaximumGroups();

    public Boolean isGroupMode() {
        return groupMode;
    }

    public Boolean isClearItemsOnDeath() {
        return clearItemsOnDeath;
    }

    public Boolean isKeepExp() {
        return keepExp;
    }

    public Boolean isUseKits() {
        return useKits;
    }

    public @Nullable Kit getKit() {
        return kit;
    }

    public @Nullable List<String> getWhitelistedItems() {
        return whitelistedItems;
    }

    public List<String> getBlacklistedItems() {
        return blacklistedItems;
    }

    public void setKit(Kit kit) {
        this.kit = kit;
    }

    public Boolean isPvP() {
        return pvp;
    }

    public Boolean isMeleeDamage() {
        return meleeDamage;
    }

    public Boolean isRangedDamage() {
        return rangedDamage;
    }

    public Integer getMinimumPlayers() {
        return minimumPlayers;
    }

    public Integer getMaximumPlayers() {
        return maximumPlayers;
    }

    public Integer getAnnouncementStartingInterval() {
        return announcementStartingInterval;
    }

    public Integer getAnnouncementStartingTimes() {
        return announcementStartingTimes;
    }

    public Location getWatchroom() {
        return resolveLocationWorld(WATCHROOM_LOCATION, watchroom);
    }

    public Location getExit() {
        return resolveLocationWorld(EXIT_LOCATION, exit);
    }

    public Location getLobby() {
        return resolveLocationWorld(LOBBY_LOCATION, lobby);
    }

    public Map<Integer, Location> getArenaEntrances() {
        refreshLocationWorlds(arenaEntrances, ARENA_ENTRANCE_LOCATION_PREFIX);
        return arenaEntrances;
    }

    public Map<Integer, Location> getDeathmatchEntrances() {
        refreshLocationWorlds(deathmatchEntrances, DEATHMATCH_ENTRANCE_LOCATION_PREFIX);
        return deathmatchEntrances;
    }

    public Location getBorderCenter() {
        return resolveLocationWorld(BORDER_CENTER_LOCATION, borderCenter);
    }

    public void setExit(Location exit) {
        this.exit = exit;
        rememberLocationWorld(EXIT_LOCATION, exit);
    }

    public void setLobby(Location lobby) {
        this.lobby = lobby;
        rememberLocationWorld(LOBBY_LOCATION, lobby);
    }

    public void setArenaEntrance(int index, Location entrance) {
        arenaEntrances.put(index, entrance);
        rememberLocationWorld(ARENA_ENTRANCE_LOCATION_PREFIX + index, entrance);
    }

    public void setWatchroom(Location watchroom) {
        this.watchroom = watchroom;
        rememberLocationWorld(WATCHROOM_LOCATION, watchroom);
    }

    public void setBorderCenter(Location borderCenter) {
        this.borderCenter = borderCenter;
        rememberLocationWorld(BORDER_CENTER_LOCATION, borderCenter);
    }

    protected void rememberConfiguredLocationWorlds() {
        rememberLocationWorld(WATCHROOM_LOCATION, watchroom);
        rememberLocationWorld(EXIT_LOCATION, exit);
        rememberLocationWorld(LOBBY_LOCATION, lobby);
        rememberLocationWorld(BORDER_CENTER_LOCATION, borderCenter);
        arenaEntrances.forEach((index, location) ->
                rememberLocationWorld(ARENA_ENTRANCE_LOCATION_PREFIX + index, location));
        deathmatchEntrances.forEach((index, location) ->
                rememberLocationWorld(DEATHMATCH_ENTRANCE_LOCATION_PREFIX + index, location));
    }

    private void refreshLocationWorlds(@NotNull Map<Integer, Location> locations, @NotNull String keyPrefix) {
        locations.forEach((index, location) -> resolveLocationWorld(keyPrefix + index, location));
    }

    private void rememberLocationWorld(@NotNull String key, @Nullable Location location) {
        World world = getLocationWorld(location);
        if (world != null) {
            locationWorldNames.put(key, world.getName());
        }
    }

    private @Nullable Location resolveLocationWorld(@NotNull String key, @Nullable Location location) {
        if (location == null) {
            return null;
        }

        String worldName = locationWorldNames.get(key);
        if (worldName == null) {
            World world = getLocationWorld(location);
            if (world == null) {
                return location;
            }
            worldName = world.getName();
            locationWorldNames.put(key, worldName);
        }

        World loadedWorld = getLoadedWorld(worldName);
        if (loadedWorld != null && !isCurrentLoadedWorld(getLocationWorld(location))) {
            location.setWorld(loadedWorld);
        }
        return location;
    }

    private boolean hasLoadedWorld(@NotNull String key, @Nullable Location location) {
        Location resolvedLocation = resolveLocationWorld(key, location);
        return isCurrentLoadedWorld(getLocationWorld(resolvedLocation));
    }

    private boolean isCurrentLoadedWorld(@Nullable World world) {
        return world != null && getLoadedWorld(world.getName()) == world;
    }

    private @Nullable World getLoadedWorld(@Nullable String worldName) {
        if (worldName == null) {
            return null;
        }

        try {
            return Bukkit.getWorld(worldName);
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException ignored) {
            return null;
        }
    }

    private @Nullable World getLocationWorld(@Nullable Location location) {
        if (location == null) {
            return null;
        }

        try {
            return location.getWorld();
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public Integer getPreparationTime() {
        return preparationTime;
    }

    public Integer getExpirationTime() {
        return expirationTime;
    }

    public Integer getDeathmatchAfterMinutes() {
        return deathmatchAfterMinutes;
    }

    public Integer getEarlyKillPointsBonus() {
        return earlyKillPointsBonus;
    }

    public Boolean isAntiCampEnabled() {
        return antiCampEnabled;
    }

    public Integer getAntiCampMinutesInactive() {
        return antiCampMinutesInactive;
    }

    public String getDeathmatchBossbarTitle() {
        return deathmatchBossbarTitle;
    }

    public Boolean isTeleportToArenaEntrances() {
        return teleportToArenaEntrances;
    }

    public @Nullable List<String> getCommandsOnStart() {
        return commandsOnStart;
    }

    public @Nullable List<String> getCommandsBeforeBattle() {
        return commandsBeforeBattle;
    }

    public @Nullable List<String> getCommandsAfterBattle() {
        return commandsAfterBattle;
    }

    public Boolean isAllowBlockPlace() {
        return allowBlockPlace;
    }

    public Boolean isAllowBlockBreak() {
        return allowBlockBreak;
    }

    public Boolean isAllowBreakOnlyPlacedBlocks() {
        return allowBreakOnlyPlacedBlocks;
    }

    public @NotNull List<String> getAutoRemoveBlocks() {
        if (autoRemoveBlocks == null) {
            autoRemoveBlocks = new ArrayList<>();
        }
        return autoRemoveBlocks;
    }

    public @Nullable List<String> getWhitelistedDropMaterials() {
        return whitelistedDropMaterials;
    }

    public Boolean isDropBrokenBlocks() {
        return dropBrokenBlocks;
    }

    public Boolean isWorldBorder() {
        return worldBorder;
    }

    public Integer getBorderInterval() {
        return borderInterval;
    }

    public Integer getBorderInitialSize() {
        return borderInitialSize;
    }

    public Integer getBorderFinalSize() {
        return borderFinalSize;
    }

    public Integer getBorderShrinkSize() {
        return borderShrink;
    }

    public Double getBorderDamage() {
        return borderDamage;
    }

    public Boolean isMinigameKillTheKillerEnabled() {
        return minigameKillTheKillerEnabled;
    }

    public Double getMinigameKillTheKillerChance() {
        return minigameKillTheKillerChance;
    }

    public Integer getMinigameKillTheKillerInterval() {
        return minigameKillTheKillerInterval;
    }

    public Integer getMinigameKillTheKillerDuration() {
        return minigameKillTheKillerDuration;
    }

    public Integer getMinigameKillTheKillerPoints() {
        return minigameKillTheKillerPoints;
    }

    public Prizes getPrizes(@NotNull Prize prize) {
        Prizes prizes = prizesMap.get(prize.name());
        if (prizes == null) {
            Logger.getLogger("TitansBattle").warning(String.format("Prizes not set for %s!", prize.name()));
            prizes = new Prizes();
        }
        return prizes;
    }

    private Map<String, Prizes> createPrizesMap() {
        LinkedHashMap<String, Prizes> map = new LinkedHashMap<>();
        for (Prize p : Prize.values()) {
            map.put(p.name(), new Prizes());
        }
        return map;
    }

    public enum Prize implements ConfigurationSerializable {
        FIRST, SECOND, THIRD, KILLER;

        @SuppressWarnings("unused")
        public static Prize deserialize(Map<String, Object> data) {
            return Prize.valueOf((String) data.get("prize"));
        }

        @Override
        public Map<String, Object> serialize() {
            return Collections.singletonMap("prize", this.name());
        }
    }
}
