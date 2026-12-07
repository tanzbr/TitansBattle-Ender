package me.roinujnosde.titansbattle.clans;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.managers.DatabaseManager;
import me.roinujnosde.titansbattle.managers.SelectedClanGroupManager;
import me.roinujnosde.titansbattle.types.Group;
import me.roinujnosde.titansbattle.types.GroupData;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SelectedClanJoinGateTest {

    @Test
    void validatedMissingSelectionMeansNoGroup() {
        SelectedClanStore store = storeWithRegistry(mock(ClanInstanceRegistry.class));
        SelectedClanGroupManager manager = managerFor(store);
        UUID player = UUID.randomUUID();

        applyJoinValidation(store, player);

        assertNull(manager.getGroup(player));
    }

    @Test
    void validatedInvalidClearsAndReturnsNull() {
        InMemoryRepo repo = new InMemoryRepo();
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        repo.save(player, ref);
        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
        when(registry.isMember(player, "survival", 1L)).thenReturn(false);
        SelectedClanStore store = new SelectedClanStore(repo, registry);
        store.setup();
        SelectedClanGroupManager manager = managerFor(store);

        applyJoinValidation(store, player);

        assertNull(manager.getGroup(player));
        assertTrue(store.get(player).isEmpty());
    }

    @Test
    void validatedValidSelectionKeepsGroup() {
        InMemoryRepo repo = new InMemoryRepo();
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        repo.save(player, ref);
        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
        when(registry.isMember(player, "survival", 1L)).thenReturn(true);
        SelectedClanStore store = new SelectedClanStore(repo, registry);
        store.setup();
        SelectedClanGroupManager manager = managerFor(store);

        applyJoinValidation(store, player);

        Group group = manager.getGroup(player);
        assertNotNull(group);
        assertEquals("survival:1", group.getId());
    }

    @Test
    void singleClanAutoSelectsOnJoinValidation() {
        InMemoryRepo repo = new InMemoryRepo();
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
        when(registry.listClans(player)).thenReturn(List.of(ref));
        SelectedClanStore store = new SelectedClanStore(repo, registry);
        store.setup();
        SelectedClanGroupManager manager = managerFor(store);

        Group group = manager.getGroup(player);

        assertNotNull(group);
        assertEquals("survival:1", group.getId());
        assertEquals(ref, store.get(player).orElseThrow());
    }

    private static void applyJoinValidation(SelectedClanStore store, UUID playerUuid) {
        store.getValidated(playerUuid);
    }

    private static SelectedClanStore storeWithRegistry(ClanInstanceRegistry registry) {
        SelectedClanStore store = new SelectedClanStore(new InMemoryRepo(), registry);
        store.setup();
        return store;
    }

    private static SelectedClanGroupManager managerFor(SelectedClanStore store) {
        TitansBattle plugin = mock(TitansBattle.class);
        DatabaseManager databaseManager = mock(DatabaseManager.class);
        when(databaseManager.getGroupData(anyString())).thenReturn(new GroupData());
        when(plugin.getDatabaseManager()).thenReturn(databaseManager);
        return new SelectedClanGroupManager(plugin, store);
    }

    private static final class InMemoryRepo implements SelectedClanRepository {
        private final Map<UUID, RemoteClanRef> data = new HashMap<>();

        @Override
        public void createTable() {
        }

        @Override
        public Map<UUID, RemoteClanRef> loadAll() {
            return new HashMap<>(data);
        }

        @Override
        public Optional<RemoteClanRef> find(UUID playerUuid) {
            return Optional.ofNullable(data.get(playerUuid));
        }

        @Override
        public void save(UUID playerUuid, RemoteClanRef ref) {
            data.put(playerUuid, ref);
        }

        @Override
        public void delete(UUID playerUuid) {
            data.remove(playerUuid);
        }
    }
}
