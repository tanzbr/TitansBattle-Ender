package me.roinujnosde.titansbattle.clans;

import me.roinujnosde.titansbattle.types.Group;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

public final class ClanTagConflictChecker {

    private ClanTagConflictChecker() {
    }

    public static boolean hasConflictingTag(@NotNull Group joining, @NotNull Collection<Group> existingGroups) {
        String joiningTag = joining.getUniqueName();
        if (joiningTag == null || joiningTag.isBlank()) {
            return false;
        }
        for (Group existing : existingGroups) {
            if (!existing.equals(joining)
                    && existing.getUniqueName() != null
                    && existing.getUniqueName().equalsIgnoreCase(joiningTag)) {
                return true;
            }
        }
        return false;
    }
}
