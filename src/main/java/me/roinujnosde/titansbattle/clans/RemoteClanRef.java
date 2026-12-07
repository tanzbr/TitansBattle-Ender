package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.NotNull;
import java.util.Objects;

public final class RemoteClanRef {
    private final String groupId;
    private final long clanId;
    private final String tag;
    private final String colorTag;
    private final String name;
    private final String instanceDisplayName;

    public RemoteClanRef(@NotNull String groupId, long clanId, @NotNull String tag,
                         @NotNull String colorTag, @NotNull String name,
                         @NotNull String instanceDisplayName) {
        this.groupId = groupId;
        this.clanId = clanId;
        this.tag = tag;
        this.colorTag = colorTag;
        this.name = name;
        this.instanceDisplayName = instanceDisplayName;
    }

    public @NotNull String getGroupId() { return groupId; }
    public long getClanId() { return clanId; }
    public @NotNull String getTag() { return tag; }
    public @NotNull String getColorTag() { return colorTag; }
    public @NotNull String getName() { return name; }
    public @NotNull String getInstanceDisplayName() { return instanceDisplayName; }

    public @NotNull String lockKey() {
        return groupId + ":" + clanId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RemoteClanRef)) return false;
        RemoteClanRef that = (RemoteClanRef) o;
        return clanId == that.clanId && groupId.equals(that.groupId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(groupId, clanId);
    }
}
