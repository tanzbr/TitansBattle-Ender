package me.roinujnosde.titansbattle.types;

import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import me.roinujnosde.titansbattle.clans.SelectedClanStore;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class SelectedClanGroup extends Group {

    private final RemoteClanRef ref;
    private final SelectedClanStore store;

    public SelectedClanGroup(@NotNull RemoteClanRef ref, @NotNull GroupData data,
                           @NotNull SelectedClanStore store) {
        super(data);
        this.ref = ref;
        this.store = store;
    }

    public @NotNull RemoteClanRef getRemoteClanRef() {
        return ref;
    }

    @Override
    public @NotNull String getName() {
        return ref.getName();
    }

    @Override
    public @NotNull String getUniqueName() {
        return ref.getTag();
    }

    @Override
    public @NotNull String getId() {
        return ref.lockKey();
    }

    @Override
    public void disband() {
        // no-op: remote clans are not disbanded from the event server
    }

    @Override
    public boolean isMember(@NotNull UUID uuid) {
        return store.get(uuid).map(ref::equals).orElse(false);
    }

    @Override
    public boolean isLeaderOrOfficer(@NotNull UUID uuid) {
        return false;
    }
}
