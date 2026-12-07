package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SelectedClanStore {

    private final SelectedClanRepository repository;
    private ClanInstanceRegistry registry;
    private final Map<UUID, RemoteClanRef> cache = new ConcurrentHashMap<>();

    public SelectedClanStore(@NotNull SelectedClanRepository repository,
                             @Nullable ClanInstanceRegistry registry) {
        this.repository = repository;
        this.registry = registry;
    }

    public void setClanInstanceRegistry(@Nullable ClanInstanceRegistry registry) {
        this.registry = registry;
    }

    public void setup() {
        repository.createTable();
        cache.clear();
        cache.putAll(repository.loadAll());
    }

    public @NotNull Optional<RemoteClanRef> get(@NotNull UUID playerUuid) {
        return Optional.ofNullable(cache.get(playerUuid));
    }

    public @NotNull Optional<RemoteClanRef> getValidated(@NotNull UUID playerUuid) {
        Optional<RemoteClanRef> selection = get(playerUuid);
        if (selection.isPresent()) {
            if (registry == null) {
                return selection;
            }
            RemoteClanRef ref = selection.get();
            if (registry.isMember(playerUuid, ref.getGroupId(), ref.getClanId())) {
                return selection;
            }
            clear(playerUuid);
        }
        return autoSelectSingleClan(playerUuid);
    }

    private @NotNull Optional<RemoteClanRef> autoSelectSingleClan(@NotNull UUID playerUuid) {
        if (registry == null) {
            return Optional.empty();
        }
        List<RemoteClanRef> clans = registry.listClans(playerUuid);
        if (clans.size() != 1) {
            return Optional.empty();
        }
        RemoteClanRef ref = clans.get(0);
        set(playerUuid, ref);
        return Optional.of(ref);
    }

    public void set(@NotNull UUID playerUuid, @NotNull RemoteClanRef ref) {
        repository.save(playerUuid, ref);
        cache.put(playerUuid, ref);
    }

    public void clear(@NotNull UUID playerUuid) {
        repository.delete(playerUuid);
        cache.remove(playerUuid);
    }

    public @NotNull Collection<RemoteClanRef> getAllCachedSelections() {
        return Collections.unmodifiableCollection(cache.values());
    }
}
