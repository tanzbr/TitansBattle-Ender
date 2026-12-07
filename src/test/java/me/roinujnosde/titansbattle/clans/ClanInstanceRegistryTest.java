package me.roinujnosde.titansbattle.clans;

import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ClanInstanceRegistryTest {
    @Test
    void mergesClansFromAllInstancesAndSkipsFailures() {
        ClanInstanceDefinition survival = def("survival", "Survival");
        ClanInstanceDefinition oneblock = def("oneblock", "OneBlock");
        ClanInstanceDefinition broken = def("broken", "Broken");

        ClanInstanceRegistry.ClanSqlExecutor executor = (def, uuid) -> {
            if (def.getGroupId().equals("broken")) {
                throw new RuntimeException("db down");
            }
            if (def.getGroupId().equals("survival")) {
                return List.of(new RemoteClanRef("survival", 1L, "sv", "sv", "SurvClan", "Survival"));
            }
            return List.of(new RemoteClanRef("oneblock", 9L, "ob", "ob", "OBClan", "OneBlock"));
        };

        ClanInstanceRegistry registry = new ClanInstanceRegistry(
                List.of(survival, oneblock, broken), executor, msg -> {});

        List<RemoteClanRef> clans = registry.listClans(UUID.randomUUID());
        assertEquals(2, clans.size());
        assertTrue(clans.stream().anyMatch(c -> c.getGroupId().equals("survival")));
        assertTrue(clans.stream().anyMatch(c -> c.getGroupId().equals("oneblock")));
    }

    @Test
    void isMemberChecksSpecificClan() {
        ClanInstanceDefinition survival = def("survival", "Survival");
        ClanInstanceRegistry.ClanSqlExecutor executor = (def, uuid) ->
                List.of(new RemoteClanRef("survival", 1L, "sv", "sv", "SurvClan", "Survival"));
        ClanInstanceRegistry registry = new ClanInstanceRegistry(List.of(survival), executor, msg -> {});
        UUID player = UUID.randomUUID();
        assertTrue(registry.isMember(player, "survival", 1L));
        assertFalse(registry.isMember(player, "survival", 2L));
        assertFalse(registry.isMember(player, "oneblock", 1L));
    }

    @Test
    void listClansPerInstanceReportsFailuresWithoutBlockingOthers() {
        ClanInstanceDefinition survival = def("survival", "Survival");
        ClanInstanceDefinition broken = def("broken", "Broken");
        ClanInstanceRegistry.ClanSqlExecutor executor = (def, uuid) -> {
            if (def.getGroupId().equals("broken")) {
                throw new RuntimeException("db down");
            }
            return List.of(new RemoteClanRef("survival", 1L, "sv", "sv", "SurvClan", "Survival"));
        };
        ClanInstanceRegistry registry = new ClanInstanceRegistry(
                List.of(survival, broken), executor, msg -> {});

        List<ClanInstanceQueryResult> results = registry.listClansPerInstance(UUID.randomUUID());
        assertEquals(2, results.size());
        assertTrue(results.stream().anyMatch(r -> r.getGroupId().equals("survival") && r.isSuccess()));
        assertTrue(results.stream().anyMatch(r -> r.getGroupId().equals("broken") && !r.isSuccess()));
        assertEquals("db down", results.stream()
                .filter(r -> r.getGroupId().equals("broken"))
                .findFirst()
                .orElseThrow()
                .getErrorMessage());
    }

    private static ClanInstanceDefinition def(String id, String name) {
        return new ClanInstanceDefinition(id, name, "sc_", "localhost", 3306, "db", "u", "p");
    }
}
