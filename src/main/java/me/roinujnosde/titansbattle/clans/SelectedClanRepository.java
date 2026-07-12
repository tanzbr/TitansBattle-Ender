package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface SelectedClanRepository {

    void createTable();

    @NotNull Map<UUID, RemoteClanRef> loadAll();

    @NotNull Optional<RemoteClanRef> find(@NotNull UUID playerUuid);

    void save(@NotNull UUID playerUuid, @NotNull RemoteClanRef ref);

    void delete(@NotNull UUID playerUuid);
}
