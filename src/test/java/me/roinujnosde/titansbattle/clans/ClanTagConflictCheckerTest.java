package me.roinujnosde.titansbattle.clans;

import me.roinujnosde.titansbattle.types.Group;
import me.roinujnosde.titansbattle.types.GroupData;
import me.roinujnosde.titansbattle.types.SelectedClanGroup;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ClanTagConflictCheckerTest {

    @Test
    void detectsConflictForSameTagAcrossDifferentInstances() {
        SelectedClanGroup survival = group("survival", 1L, "sv");
        SelectedClanGroup oneblock = group("oneblock", 1L, "sv");

        assertTrue(ClanTagConflictChecker.hasConflictingTag(oneblock, Set.of(survival)));
    }

    @Test
    void allowsJoiningSameGroup() {
        SelectedClanGroup survival = group("survival", 1L, "sv");

        assertFalse(ClanTagConflictChecker.hasConflictingTag(survival, Set.of(survival)));
    }

    @Test
    void allowsDifferentTags() {
        SelectedClanGroup survival = group("survival", 1L, "sv");
        SelectedClanGroup oneblock = group("oneblock", 2L, "ob");

        assertFalse(ClanTagConflictChecker.hasConflictingTag(oneblock, Set.of(survival)));
    }

    @Test
    void comparesTagsCaseInsensitively() {
        SelectedClanGroup survival = group("survival", 1L, "abc");
        SelectedClanGroup oneblock = group("oneblock", 1L, "ABC");

        assertTrue(ClanTagConflictChecker.hasConflictingTag(oneblock, Set.of(survival)));
    }

    @Test
    void ignoresBlankJoiningTag() {
        Group joining = mock(Group.class);
        whenJoiningTag(joining, "   ");
        SelectedClanGroup existing = group("survival", 1L, "sv");

        assertFalse(ClanTagConflictChecker.hasConflictingTag(joining, List.of(existing)));
    }

    private static SelectedClanGroup group(String groupId, long clanId, String tag) {
        RemoteClanRef ref = new RemoteClanRef(groupId, clanId, tag, tag, tag, groupId);
        return new SelectedClanGroup(ref, new GroupData(), mock(SelectedClanStore.class));
    }

    private static void whenJoiningTag(Group joining, String tag) {
        org.mockito.Mockito.when(joining.getUniqueName()).thenReturn(tag);
    }
}
