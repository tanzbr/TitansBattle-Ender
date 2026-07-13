package me.roinujnosde.titansbattle.managers;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import me.roinujnosde.titansbattle.clans.SelectedClanStore;
import me.roinujnosde.titansbattle.types.Group;
import me.roinujnosde.titansbattle.types.GroupData;
import me.roinujnosde.titansbattle.types.SelectedClanGroup;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SelectedClanGroupManagerTest {

    @Test
    void sameGroupRequiresMatchingGroupIdAndClanId() {
        SelectedClanStore store = mock(SelectedClanStore.class);
        TitansBattle plugin = pluginWithDatabase();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        RemoteClanRef surv = new RemoteClanRef("survival", 1L, "sv", "sv", "S", "Survival");
        RemoteClanRef ob = new RemoteClanRef("oneblock", 1L, "sv", "sv", "S", "OneBlock");
        when(store.get(a)).thenReturn(Optional.of(surv));
        when(store.get(b)).thenReturn(Optional.of(surv));
        when(store.get(c)).thenReturn(Optional.of(ob));

        SelectedClanGroupManager gm = new SelectedClanGroupManager(plugin, store);
        assertTrue(gm.sameGroup(a, b));
        assertFalse(gm.sameGroup(a, c));
    }

    @Test
    void getGroupReturnsSelectedClanGroupWithLockKeyId() {
        SelectedClanStore store = mock(SelectedClanStore.class);
        TitansBattle plugin = pluginWithDatabase();
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "SurvClan", "Survival");
        when(store.getValidated(player)).thenReturn(Optional.of(ref));

        SelectedClanGroupManager gm = new SelectedClanGroupManager(plugin, store);
        Group group = gm.getGroup(player);

        assertNotNull(group);
        assertInstanceOf(SelectedClanGroup.class, group);
        assertEquals("survival:1", group.getId());
        assertEquals("SurvClan", group.getName());
        assertEquals("sv", group.getUniqueName());
    }

    @Test
    void getGroupReturnsNullWhenNoSelection() {
        SelectedClanStore store = mock(SelectedClanStore.class);
        TitansBattle plugin = pluginWithDatabase();
        UUID player = UUID.randomUUID();
        when(store.getValidated(player)).thenReturn(Optional.empty());

        SelectedClanGroupManager gm = new SelectedClanGroupManager(plugin, store);
        assertNull(gm.getGroup(player));
    }

    @Test
    void getGroupsReturnsDistinctGroupsFromCachedSelections() {
        SelectedClanStore store = mock(SelectedClanStore.class);
        TitansBattle plugin = pluginWithDatabase();
        RemoteClanRef surv = new RemoteClanRef("survival", 1L, "sv", "sv", "S", "Survival");
        RemoteClanRef ob = new RemoteClanRef("oneblock", 2L, "ob", "ob", "O", "OneBlock");
        when(store.getAllCachedSelections()).thenReturn(List.of(surv, surv, ob));

        SelectedClanGroupManager gm = new SelectedClanGroupManager(plugin, store);
        Set<Group> groups = gm.getGroups();

        assertEquals(2, groups.size());
        assertTrue(groups.stream().anyMatch(g -> "survival:1".equals(g.getId())));
        assertTrue(groups.stream().anyMatch(g -> "oneblock:2".equals(g.getId())));
    }

    @Test
    void buildStringFromUsesClanTagNotLockKey() {
        SelectedClanStore store = mock(SelectedClanStore.class);
        RemoteClanRef surv = new RemoteClanRef("survival", 1L, "TnT", "TnT", "Titans", "Survival");
        RemoteClanRef ob = new RemoteClanRef("oneblock", 2L, "KoL", "KoL", "Kings", "OneBlock");
        Group survGroup = new SelectedClanGroup(surv, new GroupData(), store);
        Group obGroup = new SelectedClanGroup(ob, new GroupData(), store);

        List<String> displayNames = List.of(survGroup, obGroup).stream()
                .filter(Objects::nonNull)
                .map(Group::getUniqueName)
                .collect(Collectors.toList());

        assertEquals(List.of("TnT", "KoL"), displayNames);
        assertNotEquals("survival:1", survGroup.getUniqueName());
        assertNotEquals("oneblock:2", obGroup.getUniqueName());
        assertEquals("survival:1", survGroup.getId());
        assertEquals("oneblock:2", obGroup.getId());
    }

    @Test
    void isMemberMatchesStoreSelectionForThisRef() {
        SelectedClanStore store = mock(SelectedClanStore.class);
        TitansBattle plugin = pluginWithDatabase();
        UUID member = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "S", "Survival");
        when(store.get(member)).thenReturn(Optional.of(ref));
        when(store.get(other)).thenReturn(Optional.empty());

        SelectedClanGroup group = new SelectedClanGroup(ref, new GroupData(), store);
        assertTrue(group.isMember(member));
        assertFalse(group.isMember(other));
    }

    @Test
    void disbandIsNoOp() {
        SelectedClanStore store = mock(SelectedClanStore.class);
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "S", "Survival");
        SelectedClanGroup group = new SelectedClanGroup(ref, new GroupData(), store);
        assertDoesNotThrow(group::disband);
    }

    private static TitansBattle pluginWithDatabase() {
        TitansBattle plugin = mock(TitansBattle.class);
        DatabaseManager databaseManager = mock(DatabaseManager.class);
        when(databaseManager.getGroupData(anyString())).thenReturn(new GroupData());
        when(plugin.getDatabaseManager()).thenReturn(databaseManager);
        return plugin;
    }
}
