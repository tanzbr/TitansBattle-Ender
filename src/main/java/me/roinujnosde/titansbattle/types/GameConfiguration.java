package me.roinujnosde.titansbattle.types;

import me.roinujnosde.titansbattle.BaseGameConfiguration;
import me.roinujnosde.titansbattle.serialization.ConfigUtils;
import me.roinujnosde.titansbattle.serialization.Path;
import org.bukkit.configuration.serialization.SerializableAs;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@SuppressWarnings({"FieldMayBeFinal", "FieldCanBeLocal", "unused"})
@SerializableAs("game")
public class GameConfiguration extends BaseGameConfiguration {

    private String type = "FreeForAllGame";
    private Boolean powerOfTwo = false;
    private Boolean killer = true;

    @Path("minimum.groups")
    private Integer minimumGroups = 2;
    @Path("maximum.groups")
    private Integer maximumGroups = 0;
    @Path("maximum.players_per_group")
    private Integer maximumPlayersPerGroup = 0;

    private Boolean deleteGroups = false;

    @Path("announcement.game_info.interval")
    private Integer announcementGameInfoInterval = 30;

    @Path("prefix.winner")
    private String winnerPrefix = "&a[Winner] ";
    @Path("prefix.killer")
    private String killerPrefix = "&c[Killer] ";
    @Path("prefix.killer_priority")
    private Boolean killerPriority = true;
    @Path("message.killer.join")
    private Boolean killerJoinMessage = false;
    @Path("message.winner.join")
    private Boolean winnerJoinMessage = false;
    @Path("message.killer.quit")
    private Boolean killerQuitMessage = false;
    @Path("message.winner.quit")
    private Boolean winnerQuitMessage = false;
    private String permission = "";

    @Path("leaguepoints.first")
    private Integer leaguePointsFirst = 0;
    @Path("leaguepoints.second")
    private Integer leaguePointsSecond = 0;
    @Path("leaguepoints.third")
    private Integer leaguePointsThird = 0;
    @Path("leaguepoints.kill")
    private Integer leaguePointsKill = 0;

    @Path("cage.enabled")
    private Boolean cageEnabled = false;
    @Path("cage.center_x")
    private Integer cageCenterX = 0;
    @Path("cage.center_z")
    private Integer cageCenterZ = 0;
    @Path("cage.size")
    private Integer cageSize = 20;
    @Path("cage.height")
    private Integer cageHeight = 4;
    @Path("cage.y_offset")
    private Integer cageYOffset = 10;
    @Path("cage.floor_material")
    private String cageFloorMaterial = "GLASS";
    @Path("cage.wall_material")
    private String cageWallMaterial = "GLASS";
    @Path("cage.ceiling_material")
    private String cageCeilingMaterial = "GLASS";

    @Path("random_kits.enabled")
    private Boolean randomKitsEnabled = false;
    @Path("random_kits.animation_seconds")
    private Integer randomKitsAnimationSeconds = 5;
    @Path("random_kits.kits")
    private Map<String, Kit> randomKits = new LinkedHashMap<>();

    @Path("deathmatch.cage.enabled")
    private Boolean deathmatchCageEnabled = false;
    @Path("deathmatch.cage.size")
    private Integer deathmatchCageSize = 20;
    @Path("time.deathmatch_preparation")
    private Integer deathmatchPreparationTime = 15;

    public Integer getLeaguePointsFirst() {
        return leaguePointsFirst;
    }
    public Integer getLeaguePointsSecond() {
        return leaguePointsSecond;
    }
    public Integer getLeaguePointsThird() {
        return leaguePointsThird;
    }
    public Integer getLeaguePointsKill() {
        return leaguePointsKill;
    }

    public Boolean isCageEnabled() {
        return cageEnabled;
    }

    public Integer getCageCenterX() {
        return cageCenterX;
    }

    public Integer getCageCenterZ() {
        return cageCenterZ;
    }

    public Integer getCageSize() {
        return cageSize;
    }

    public Integer getCageHeight() {
        return cageHeight;
    }

    public Integer getCageYOffset() {
        return cageYOffset;
    }

    public String getCageFloorMaterial() {
        return cageFloorMaterial;
    }

    public String getCageWallMaterial() {
        return cageWallMaterial;
    }

    public String getCageCeilingMaterial() {
        return cageCeilingMaterial;
    }

    public Boolean isRandomKitsEnabled() {
        return randomKitsEnabled;
    }

    public Integer getRandomKitsAnimationSeconds() {
        return randomKitsAnimationSeconds;
    }

    public Map<String, Kit> getRandomKits() {
        if (randomKits == null) {
            randomKits = new LinkedHashMap<>();
        }
        return randomKits;
    }

    public void setRandomKit(@NotNull String name, @NotNull Kit kit) {
        getRandomKits().put(name, kit);
    }

    public @Nullable Kit getRandomKit(@NotNull String name) {
        return getRandomKits().get(name);
    }

    public @Nullable Kit removeRandomKit(@NotNull String name) {
        return getRandomKits().remove(name);
    }

    public Boolean isDeathmatchCageEnabled() {
        return deathmatchCageEnabled;
    }

    public Integer getDeathmatchCageSize() {
        return deathmatchCageSize;
    }

    public Integer getDeathmatchPreparationTime() {
        return deathmatchPreparationTime;
    }

    public GameConfiguration() {
        this(Collections.emptyMap());
    }

    public GameConfiguration(@NotNull Map<String, Object> data) {
        ConfigUtils.deserialize(this, data);
        rememberConfiguredLocationWorlds();
    }

    @Override
    public Map<String, Object> serialize() {
        return ConfigUtils.serialize(this);
    }

    /**
     * The name of the class responsible for managing this game
     *
     * @return the class name
     */
    public String getType() {
        return type;
    }

    public void setName(@NotNull String name) {
        this.name = name;
    }

    @Override
    public Integer getMinimumGroups() {
        return Math.max(2, minimumGroups);
    }

    @Override
    public Integer getMaximumPlayersPerGroup() {
        return maximumPlayersPerGroup;
    }

    @Override
    public Integer getMaximumGroups() {
        return maximumGroups;
    }

    @Override
    public Integer getMinimumPlayers() {
        return Math.max(2, minimumPlayers);
    }

    public Integer getPreparationTime() {
        return preparationTime;
    }

    public Integer getExpirationTime() {
        return expirationTime;
    }

    public Integer getAnnouncementGameInfoInterval() {
        return announcementGameInfoInterval;
    }

    public Boolean isPowerOfTwo() {
        return powerOfTwo;
    }

    public Boolean isKiller() {
        return killer;
    }

    public Boolean isDeleteGroups() {
        return deleteGroups;
    }

    public Boolean isKillerPriority() {
        return killerPriority;
    }

    public Boolean isWinnerJoinMessage() {
        return winnerJoinMessage;
    }

    public Boolean isWinnerQuitMessage() {
        return winnerQuitMessage;
    }

    public Boolean isKillerJoinMessage() {
        return killerJoinMessage;
    }

    public Boolean isKillerQuitMessage() {
        return killerQuitMessage;
    }

    public String getKillerPrefix() {
        return killerPrefix;
    }

    public String getWinnerPrefix() {
        return winnerPrefix;
    }

    public String getPermission() {
        return permission;
    }

    @Override
    public int hashCode() {
        return getName().hashCode();
    }

    @Override
    public boolean equals(@Nullable Object other) {
        if (other instanceof GameConfiguration) {
            return getName().equals(((GameConfiguration) other).getName());
        }
        return false;
    }
}
