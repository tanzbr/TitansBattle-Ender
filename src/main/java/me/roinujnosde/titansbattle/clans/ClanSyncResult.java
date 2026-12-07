package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class ClanSyncResult {

    public enum Outcome {
        NONE,
        CLEARED,
        AUTO_SELECTED,
        SELECTED,
        UNCHANGED,
        PENDING
    }

    private final UUID playerUuid;
    private final String playerName;
    private final @Nullable RemoteClanRef previousSelection;
    private final @Nullable RemoteClanRef currentSelection;
    private final List<ClanInstanceQueryResult> instanceResults;
    private final Outcome outcome;

    public ClanSyncResult(@NotNull UUID playerUuid,
                          @NotNull String playerName,
                          @Nullable RemoteClanRef previousSelection,
                          @Nullable RemoteClanRef currentSelection,
                          @NotNull List<ClanInstanceQueryResult> instanceResults,
                          @NotNull Outcome outcome) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;
        this.previousSelection = previousSelection;
        this.currentSelection = currentSelection;
        this.instanceResults = List.copyOf(instanceResults);
        this.outcome = outcome;
    }

    public @NotNull UUID getPlayerUuid() {
        return playerUuid;
    }

    public @NotNull String getPlayerName() {
        return playerName;
    }

    public @NotNull Optional<RemoteClanRef> getPreviousSelection() {
        return Optional.ofNullable(previousSelection);
    }

    public @NotNull Optional<RemoteClanRef> getCurrentSelection() {
        return Optional.ofNullable(currentSelection);
    }

    public @NotNull List<ClanInstanceQueryResult> getInstanceResults() {
        return instanceResults;
    }

    public @NotNull Outcome getOutcome() {
        return outcome;
    }

    public int getTotalRemoteClans() {
        return instanceResults.stream()
                .filter(ClanInstanceQueryResult::isSuccess)
                .mapToInt(result -> result.getClans().size())
                .sum();
    }
}
