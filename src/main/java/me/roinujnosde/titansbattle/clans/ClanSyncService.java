package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class ClanSyncService {

    private final ClanInstanceRegistry registry;
    private final SelectedClanStore store;

    public ClanSyncService(@NotNull ClanInstanceRegistry registry, @NotNull SelectedClanStore store) {
        this.registry = registry;
        this.store = store;
    }

    public @NotNull ClanSyncResult resync(@NotNull UUID playerUuid, @NotNull String playerName) {
        Optional<RemoteClanRef> previous = store.get(playerUuid);
        List<ClanInstanceQueryResult> instanceResults = registry.listClansPerInstance(playerUuid);
        int totalRemoteClans = countRemoteClans(instanceResults);
        Optional<RemoteClanRef> current = store.getValidated(playerUuid);
        ClanSyncResult.Outcome outcome = resolveOutcome(previous, current, totalRemoteClans);
        return new ClanSyncResult(
                playerUuid,
                playerName,
                previous.orElse(null),
                current.orElse(null),
                instanceResults,
                outcome);
    }

    private static int countRemoteClans(@NotNull List<ClanInstanceQueryResult> instanceResults) {
        return instanceResults.stream()
                .filter(ClanInstanceQueryResult::isSuccess)
                .mapToInt(result -> result.getClans().size())
                .sum();
    }

    static @NotNull ClanSyncResult.Outcome resolveOutcome(@NotNull Optional<RemoteClanRef> previous,
                                                          @NotNull Optional<RemoteClanRef> current,
                                                          int totalRemoteClans) {
        if (totalRemoteClans == 0) {
            return previous.isPresent() && current.isEmpty()
                    ? ClanSyncResult.Outcome.CLEARED
                    : ClanSyncResult.Outcome.NONE;
        }
        if (current.isEmpty()) {
            return ClanSyncResult.Outcome.PENDING;
        }
        if (previous.isEmpty()) {
            return totalRemoteClans == 1
                    ? ClanSyncResult.Outcome.AUTO_SELECTED
                    : ClanSyncResult.Outcome.SELECTED;
        }
        if (previous.get().equals(current.get())) {
            return ClanSyncResult.Outcome.UNCHANGED;
        }
        return ClanSyncResult.Outcome.SELECTED;
    }
}
