package me.roinujnosde.titansbattle.clans;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SelectedClanStoreTest {

    @Test
    void getValidatedClearsWhenNotMember() {
        InMemoryRepo repo = new InMemoryRepo();
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        repo.save(player, ref);
        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
        when(registry.isMember(player, "survival", 1L)).thenReturn(false);

        SelectedClanStore store = new SelectedClanStore(repo, registry);
        store.setup();
        assertTrue(store.getValidated(player).isEmpty());
        assertTrue(store.get(player).isEmpty());
        assertTrue(repo.find(player).isEmpty());
    }

    @Test
    void setAndGetRoundTrip() {
        InMemoryRepo repo = new InMemoryRepo();
        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
        SelectedClanStore store = new SelectedClanStore(repo, registry);
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("oneblock", 9L, "ob", "&cob", "OB", "OneBlock");
        store.set(player, ref);
        assertEquals(ref, store.get(player).orElseThrow());
        assertEquals(ref, repo.find(player).orElseThrow());
    }

    @Test
    void clearRemovesFromCacheAndRepository() {
        InMemoryRepo repo = new InMemoryRepo();
        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
        SelectedClanStore store = new SelectedClanStore(repo, registry);
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        store.set(player, ref);
        store.clear(player);
        assertTrue(store.get(player).isEmpty());
        assertTrue(repo.find(player).isEmpty());
    }

    @Test
    void getValidatedPreservesSelectionWhenRegistryNull() {
        InMemoryRepo repo = new InMemoryRepo();
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        repo.save(player, ref);

        SelectedClanStore store = new SelectedClanStore(repo, null);
        store.setup();
        assertEquals(ref, store.getValidated(player).orElseThrow());
        assertEquals(ref, store.get(player).orElseThrow());
        assertEquals(ref, repo.find(player).orElseThrow());
    }

    @Test
    void getValidatedReturnsSelectionWhenMember() {
        InMemoryRepo repo = new InMemoryRepo();
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        repo.save(player, ref);
        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
        when(registry.isMember(player, "survival", 1L)).thenReturn(true);

        SelectedClanStore store = new SelectedClanStore(repo, registry);
        store.setup();
        assertEquals(ref, store.getValidated(player).orElseThrow());
    }

    @Test
    void getValidatedAutoSelectsWhenPlayerHasSingleClan() {
        InMemoryRepo repo = new InMemoryRepo();
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
        when(registry.listClans(player)).thenReturn(List.of(ref));

        SelectedClanStore store = new SelectedClanStore(repo, registry);
        store.setup();

        assertEquals(ref, store.getValidated(player).orElseThrow());
        assertEquals(ref, store.get(player).orElseThrow());
        assertEquals(ref, repo.find(player).orElseThrow());
    }

    @Test
    void getValidatedDoesNotAutoSelectWhenPlayerHasMultipleClans() {
        InMemoryRepo repo = new InMemoryRepo();
        UUID player = UUID.randomUUID();
        RemoteClanRef surv = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        RemoteClanRef ob = new RemoteClanRef("oneblock", 2L, "ob", "ob", "OB", "OneBlock");
        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
        when(registry.listClans(player)).thenReturn(List.of(surv, ob));

        SelectedClanStore store = new SelectedClanStore(repo, registry);
        store.setup();

        assertTrue(store.getValidated(player).isEmpty());
        assertTrue(store.get(player).isEmpty());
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
