package me.roinujnosde.titansbattle.clans;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClanSyncServiceTest {

    @Test
    void resyncAutoSelectsSingleClan() {
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        ClanInstanceRegistry registry = registryReturning(List.of(
                ClanInstanceQueryResult.success("survival", List.of(ref))));
        SelectedClanStore store = new SelectedClanStore(new InMemoryRepo(), registry);
        store.setup();
        ClanSyncService service = new ClanSyncService(registry, store);

        ClanSyncResult result = service.resync(player, "Player");

        assertEquals(ClanSyncResult.Outcome.AUTO_SELECTED, result.getOutcome());
        assertEquals(ref, result.getCurrentSelection().orElseThrow());
        assertEquals(ref, store.get(player).orElseThrow());
    }

    @Test
    void resyncReportsPendingWhenMultipleClansAndNoSelection() {
        UUID player = UUID.randomUUID();
        RemoteClanRef surv = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        RemoteClanRef ob = new RemoteClanRef("oneblock", 2L, "ob", "ob", "OB", "OneBlock");
        ClanInstanceRegistry registry = registryReturning(List.of(
                ClanInstanceQueryResult.success("survival", List.of(surv)),
                ClanInstanceQueryResult.success("oneblock", List.of(ob))));
        SelectedClanStore store = new SelectedClanStore(new InMemoryRepo(), registry);
        store.setup();
        ClanSyncService service = new ClanSyncService(registry, store);

        ClanSyncResult result = service.resync(player, "Player");

        assertEquals(ClanSyncResult.Outcome.PENDING, result.getOutcome());
        assertTrue(result.getCurrentSelection().isEmpty());
        assertEquals(2, result.getTotalRemoteClans());
    }

    @Test
    void resyncClearsStaleSelectionWhenMembershipGone() {
        UUID player = UUID.randomUUID();
        RemoteClanRef stale = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        InMemoryRepo repo = new InMemoryRepo();
        repo.save(player, stale);
        ClanInstanceRegistry registry = registryReturning(List.of(
                ClanInstanceQueryResult.success("survival", List.of())));
        SelectedClanStore store = new SelectedClanStore(repo, registry);
        store.setup();
        ClanSyncService service = new ClanSyncService(registry, store);

        ClanSyncResult result = service.resync(player, "Player");

        assertEquals(ClanSyncResult.Outcome.CLEARED, result.getOutcome());
        assertTrue(store.get(player).isEmpty());
        assertEquals(stale, result.getPreviousSelection().orElseThrow());
    }

    @Test
    void resyncKeepsValidSelection() {
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        InMemoryRepo repo = new InMemoryRepo();
        repo.save(player, ref);
        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
        when(registry.listClansPerInstance(player)).thenReturn(List.of(
                ClanInstanceQueryResult.success("survival", List.of(ref))));
        when(registry.isMember(player, "survival", 1L)).thenReturn(true);
        SelectedClanStore store = new SelectedClanStore(repo, registry);
        store.setup();
        ClanSyncService service = new ClanSyncService(registry, store);

        ClanSyncResult result = service.resync(player, "Player");

        assertEquals(ClanSyncResult.Outcome.UNCHANGED, result.getOutcome());
        assertEquals(ref, result.getCurrentSelection().orElseThrow());
    }

    @Test
    void resyncReportsInstanceErrors() {
        UUID player = UUID.randomUUID();
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
        ClanInstanceRegistry registry = registryReturning(List.of(
                ClanInstanceQueryResult.success("survival", List.of(ref)),
                ClanInstanceQueryResult.failure("broken", "db down")));
        SelectedClanStore store = new SelectedClanStore(new InMemoryRepo(), registry);
        store.setup();
        ClanSyncService service = new ClanSyncService(registry, store);

        ClanSyncResult result = service.resync(player, "Player");

        assertEquals(1, result.getTotalRemoteClans());
        assertTrue(result.getInstanceResults().stream()
                .anyMatch(r -> r.getGroupId().equals("broken") && !r.isSuccess()));
    }

    @Test
    void resolveOutcomeNoneWhenNoRemoteClansAndNoPreviousSelection() {
        assertEquals(ClanSyncResult.Outcome.NONE,
                ClanSyncService.resolveOutcome(Optional.empty(), Optional.empty(), 0));
    }

    private static ClanInstanceRegistry registryReturning(List<ClanInstanceQueryResult> results) {
        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
        when(registry.listClansPerInstance(any())).thenReturn(results);
        when(registry.listClans(any())).thenAnswer(invocation -> {
            UUID uuid = invocation.getArgument(0);
            return registry.listClansPerInstance(uuid).stream()
                    .filter(ClanInstanceQueryResult::isSuccess)
                    .flatMap(result -> result.getClans().stream())
                    .toList();
        });
        when(registry.isMember(any(), anyString(), anyLong())).thenAnswer(invocation -> {
            UUID uuid = invocation.getArgument(0);
            String groupId = invocation.getArgument(1);
            long clanId = invocation.getArgument(2);
            return registry.listClansPerInstance(uuid).stream()
                    .filter(ClanInstanceQueryResult::isSuccess)
                    .flatMap(result -> result.getClans().stream())
                    .anyMatch(clan -> clan.getGroupId().equals(groupId) && clan.getClanId() == clanId);
        });
        return registry;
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
