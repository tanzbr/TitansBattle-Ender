package me.roinujnosde.titansbattle.league;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import me.roinujnosde.titansbattle.types.Group;
import me.roinujnosde.titansbattle.types.SelectedClanGroup;
import net.endercraft.clanleague.api.LeagueClanRef;
import net.endercraft.clanleague.api.LeaguePointsRequest;
import net.endercraft.clanleague.api.LeaguePointsResult;
import net.endercraft.clanleague.api.LeaguePointsService;
import net.endercraft.clanleague.api.LeaguePointsStatus;
import net.endercraft.clanleague.api.LeagueScope;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class LeaguePointsBridge {

  /** Sentinel victim UUID for end-of-game kill batch awards (one award per killer). */
  public static final UUID BATCH_KILL_VICTIM = new UUID(0L, 0L);

  private final TitansBattle plugin;
  private final @Nullable LeaguePointsService serviceOverride;

  public LeaguePointsBridge(@NotNull TitansBattle plugin) {
    this(plugin, null);
  }

  LeaguePointsBridge(@NotNull TitansBattle plugin, @Nullable LeaguePointsService serviceOverride) {
    this.plugin = plugin;
    this.serviceOverride = serviceOverride;
  }

  public static @NotNull String leagueDate() {
    return LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
  }

  public static @NotNull String placeKey(@NotNull String game, @NotNull String date, int place,
                                         @NotNull String groupId, long clanId) {
    return String.format("tb:%s:%s:place:%d:%s:%d", game, date, place, groupId, clanId);
  }

  public static @NotNull String killKey(@NotNull String game, @NotNull String date,
                                        @NotNull String groupId, long clanId,
                                        @NotNull UUID killer, @NotNull UUID victim) {
    return String.format("tb:%s:%s:kill:%s:%d:%s:%s", game, date, groupId, clanId, killer, victim);
  }

  public static @NotNull String ktkKey(@NotNull String game, @NotNull String date,
                                       @NotNull String groupId, long clanId,
                                       @NotNull UUID killer, @NotNull UUID victim) {
    return String.format("tb:%s:%s:ktk:%s:%d:%s:%s", game, date, groupId, clanId, killer, victim);
  }

  public void awardFromGroup(@Nullable Group group, int points, @NotNull String reason,
                             @NotNull String operationKey) {
    if (points <= 0 || group == null) {
      return;
    }
    if (!(group instanceof SelectedClanGroup selected)) {
      plugin.getLogger().warning("Skipping league points for non-selected-clan group: " + group.getName());
      return;
    }
    award(selected.getRemoteClanRef(), points, reason, operationKey);
  }

  public void award(@NotNull RemoteClanRef clan, int points, @NotNull String reason,
                    @NotNull String operationKey) {
    if (points <= 0) {
      return;
    }
    LeaguePointsService service = resolveService();
    if (service == null) {
      plugin.getLogger().warning("ClanLeague not available; skipping league points");
      return;
    }
    LeagueClanRef ref = new LeagueClanRef(clan.getGroupId(), clan.getClanId(), clan.getTag(), clan.getName());
    LeaguePointsRequest request = new LeaguePointsRequest(
        ref, points, LeagueScope.BOTH, reason, "titansbattle", operationKey);
    service.submit(request).whenComplete((result, err) -> {
      if (err != null) {
        plugin.getLogger().warning("League points failed: " + err.getMessage());
        return;
      }
      LeaguePointsStatus status = result.getStatus();
      if (status != LeaguePointsStatus.APPLIED && status != LeaguePointsStatus.ALREADY_APPLIED) {
        plugin.getLogger().warning("League points status " + status + " for " + operationKey);
      }
    });
  }

  private @Nullable LeaguePointsService resolveService() {
    if (serviceOverride != null) {
      return serviceOverride;
    }
    RegisteredServiceProvider<LeaguePointsService> reg =
        Bukkit.getServicesManager().getRegistration(LeaguePointsService.class);
    return reg != null ? reg.getProvider() : null;
  }
}
