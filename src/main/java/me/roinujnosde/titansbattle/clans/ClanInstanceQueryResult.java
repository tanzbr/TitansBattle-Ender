package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public final class ClanInstanceQueryResult {

    private final String groupId;
    private final List<RemoteClanRef> clans;
    private final @Nullable String errorMessage;

    private ClanInstanceQueryResult(@NotNull String groupId,
                                    @NotNull List<RemoteClanRef> clans,
                                    @Nullable String errorMessage) {
        this.groupId = groupId;
        this.clans = List.copyOf(clans);
        this.errorMessage = errorMessage;
    }

    public static @NotNull ClanInstanceQueryResult success(@NotNull String groupId,
                                                           @NotNull List<RemoteClanRef> clans) {
        return new ClanInstanceQueryResult(groupId, clans, null);
    }

    public static @NotNull ClanInstanceQueryResult failure(@NotNull String groupId,
                                                           @NotNull String errorMessage) {
        return new ClanInstanceQueryResult(groupId, Collections.emptyList(), errorMessage);
    }

    public @NotNull String getGroupId() {
        return groupId;
    }

    public @NotNull List<RemoteClanRef> getClans() {
        return clans;
    }

    public @Nullable String getErrorMessage() {
        return errorMessage;
    }

    public boolean isSuccess() {
        return errorMessage == null;
    }
}
