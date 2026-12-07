package me.roinujnosde.titansbattle.league;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import net.endercraft.clanleague.api.LeaguePointsRequest;
import net.endercraft.clanleague.api.LeaguePointsResult;
import net.endercraft.clanleague.api.LeaguePointsService;
import net.endercraft.clanleague.api.LeagueScope;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LeaguePointsBridgeTest {

    @Test
    void placeOperationKeyIsDeterministic() {
        assertEquals("tb:Gladiador:2026-07-12:place:1:survival:42",
                LeaguePointsBridge.placeKey("Gladiador", "2026-07-12", 1, "survival", 42L));
    }

    @Test
    void killOperationKeyIsDeterministic() {
        UUID killer = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID victim = UUID.fromString("22222222-2222-2222-2222-222222222222");
        assertEquals("tb:Gladiador:2026-07-12:kill:survival:42:11111111-1111-1111-1111-111111111111:22222222-2222-2222-2222-222222222222",
                LeaguePointsBridge.killKey("Gladiador", "2026-07-12", "survival", 42L, killer, victim));
    }

    @Test
    void ktkOperationKeyIsDeterministic() {
        UUID killer = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID victim = UUID.fromString("22222222-2222-2222-2222-222222222222");
        assertEquals("tb:Gladiador:2026-07-12:ktk:survival:42:11111111-1111-1111-1111-111111111111:22222222-2222-2222-2222-222222222222",
                LeaguePointsBridge.ktkKey("Gladiador", "2026-07-12", "survival", 42L, killer, victim));
    }

    @Test
    void awardSubmitsBothScopeRequest() {
        LeaguePointsService service = mock(LeaguePointsService.class);
        when(service.submit(any())).thenReturn(CompletableFuture.completedFuture(
                LeaguePointsResult.applied(List.of())));

        TitansBattle plugin = mock(TitansBattle.class);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));

        LeaguePointsBridge bridge = new LeaguePointsBridge(plugin, service);
        RemoteClanRef clan = new RemoteClanRef("survival", 42L, "tag", "ctag", "Name", "Survival");
        bridge.award(clan, 100, "test reason", "tb:key");

        ArgumentCaptor<LeaguePointsRequest> captor = ArgumentCaptor.forClass(LeaguePointsRequest.class);
        verify(service).submit(captor.capture());
        LeaguePointsRequest request = captor.getValue();
        assertEquals(100, request.getPointsDelta());
        assertEquals(LeagueScope.BOTH, request.getScope());
        assertEquals("test reason", request.getReason());
        assertEquals("titansbattle", request.getCreatedBy());
        assertEquals("tb:key", request.getOperationKey());
        assertEquals("survival", request.getClan().getGroupId());
        assertEquals(42L, request.getClan().getClanId());
        assertEquals("tag", request.getClan().getClanTagSnapshot());
        assertEquals("Name", request.getClan().getClanNameSnapshot());
    }
}
