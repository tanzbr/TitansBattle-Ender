package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Logger;

public final class ClanInstanceRegistry {

    @FunctionalInterface
    public interface ClanSqlExecutor {
        @NotNull List<RemoteClanRef> query(@NotNull ClanInstanceDefinition def, @NotNull UUID uuid) throws Exception;
    }

    private final List<ClanInstanceDefinition> instances;
    private final ClanSqlExecutor executor;
    private final Consumer<String> log;

    ClanInstanceRegistry(@NotNull List<ClanInstanceDefinition> instances,
                         @NotNull ClanSqlExecutor executor,
                         @NotNull Consumer<String> log) {
        this.instances = List.copyOf(instances);
        this.executor = executor;
        this.log = log;
    }

    public static @NotNull ClanInstanceRegistry create(@NotNull List<ClanInstanceDefinition> instances,
                                                       @NotNull Logger logger) {
        ClanSqlExecutor executor = (def, uuid) -> ClanInstanceQuery.query(def, uuid, null);
        return new ClanInstanceRegistry(instances, executor, msg -> logger.warning(msg));
    }

    public @NotNull List<RemoteClanRef> listClans(@NotNull UUID playerUuid) {
        List<RemoteClanRef> merged = new ArrayList<>();
        for (ClanInstanceQueryResult result : listClansPerInstance(playerUuid)) {
            if (result.isSuccess()) {
                merged.addAll(result.getClans());
            }
        }
        return merged;
    }

    public @NotNull List<ClanInstanceQueryResult> listClansPerInstance(@NotNull UUID playerUuid) {
        List<ClanInstanceQueryResult> results = new ArrayList<>();
        for (ClanInstanceDefinition instance : instances) {
            try {
                results.add(ClanInstanceQueryResult.success(
                        instance.getGroupId(), executor.query(instance, playerUuid)));
            } catch (Exception ex) {
                String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                log.accept("Failed to query clan instance '" + instance.getGroupId() + "': " + message);
                results.add(ClanInstanceQueryResult.failure(instance.getGroupId(), message));
            }
        }
        return results;
    }

    public boolean isMember(@NotNull UUID playerUuid, @NotNull String groupId, long clanId) {
        return findClan(playerUuid, groupId, clanId).isPresent();
    }

    public @NotNull Optional<RemoteClanRef> findClan(@NotNull UUID playerUuid,
                                                     @NotNull String groupId,
                                                     long clanId) {
        for (ClanInstanceDefinition instance : instances) {
            if (!instance.getGroupId().equals(groupId)) {
                continue;
            }
            try {
                return executor.query(instance, playerUuid).stream()
                        .filter(clan -> clan.getClanId() == clanId)
                        .findFirst();
            } catch (Exception ex) {
                log.accept("Failed to query clan instance '" + instance.getGroupId() + "': " + ex.getMessage());
                return Optional.empty();
            }
        }
        return Optional.empty();
    }
}
