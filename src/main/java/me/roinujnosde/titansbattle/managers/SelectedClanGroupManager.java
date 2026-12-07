package me.roinujnosde.titansbattle.managers;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import me.roinujnosde.titansbattle.clans.SelectedClanStore;
import me.roinujnosde.titansbattle.types.Group;
import me.roinujnosde.titansbattle.types.SelectedClanGroup;
import me.roinujnosde.titansbattle.utils.Helper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class SelectedClanGroupManager extends GroupManager {

    private final SelectedClanStore store;

    public SelectedClanGroupManager(@NotNull TitansBattle plugin, @NotNull SelectedClanStore store) {
        super(plugin);
        this.store = store;
    }

    @Override
    public @NotNull Set<Group> getGroups() {
        return store.getAllCachedSelections().stream()
                .map(this::toGroup)
                .collect(Collectors.toSet());
    }

    @Override
    public @Nullable Group getGroup(@NotNull UUID uuid) {
        return store.getValidated(uuid).map(this::toGroup).orElse(null);
    }

    @Override
    public boolean sameGroup(@NotNull UUID player1, @NotNull UUID player2) {
        return store.get(player1)
                .flatMap(ref1 -> store.get(player2).map(ref1::equals))
                .orElse(false);
    }

    @Override
    public @NotNull String buildStringFrom(@NotNull Collection<Group> groups) {
        return Helper.buildStringFrom(groups.stream()
                .filter(Objects::nonNull)
                .map(Group::getUniqueName)
                .collect(Collectors.toList()));
    }

    private @NotNull SelectedClanGroup toGroup(@NotNull RemoteClanRef ref) {
        return new SelectedClanGroup(ref, idToData.apply(ref.lockKey()), store);
    }
}
