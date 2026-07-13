## Global Constraints

- One config entry per SimpleClans **instance group** (`survival`, `oneblock`), not per Bungee server.
- Selected clan required **only** when `groupMode: true`.
- Invalid membership → auto-clear selection on menu/join/placeholder validation.
- Clan-lock identity key = `groupId + ":" + clanId` (never tag alone).
- League scoring uses `LeagueScope.BOTH`, `createdBy = "titansbattle"`, deterministic `operationKey`; no console-command fallback.
- `@` chat is server-wide to online players with the same selected `groupId` + `clanId`.
- Do not install SimpleClans as membership authority on the event server.
- Prefer TDD: failing test → implement → pass → commit per task.
- Do not commit unless the user asked for commits in the session; if commits are requested, use the messages in each task.

---

### Task 3: `ClanInstanceRegistry` — list & membership (testable JDBC)

**Files:**
- Create: `src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistry.java`
- Create: `src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceQuery.java` (functional interface / package helper for SQL mapping)
- Test: `src/test/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistryTest.java`

**Interfaces:**
- Consumes: `List<ClanInstanceDefinition>`, `java.util.logging.Logger` (or TitansBattle logger)
- Produces:
  - `List<RemoteClanRef> listClans(UUID playerUuid)` — merge all instances; skip failing DBs
  - `boolean isMember(UUID playerUuid, String groupId, long clanId)`
  - `Optional<RemoteClanRef> findClan(UUID playerUuid, String groupId, long clanId)`
  - Package-visible constructor accepting a `ClanSqlExecutor` so tests never open real MySQL

SQL (per instance):

```sql
SELECT c.id, c.tag, c.color_tag, c.name
FROM `{prefix}players` p
INNER JOIN `{prefix}clans` c ON p.tag = c.tag
WHERE p.uuid = ?
  AND p.tag IS NOT NULL
  AND p.tag <> ''
```

For membership, add `AND c.id = ?`.

- [ ] **Step 1: Write the failing test**

```java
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

    private static ClanInstanceDefinition def(String id, String name) {
        return new ClanInstanceDefinition(id, name, "sc_", "localhost", 3306, "db", "u", "p");
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -Dtest=ClanInstanceRegistryTest test`

Expected: FAIL

- [ ] **Step 3: Implement registry**

- `ClanSqlExecutor` = `@FunctionalInterface List<RemoteClanRef> query(ClanInstanceDefinition def, UUID uuid) throws Exception`
- Production factory method `ClanInstanceRegistry.create(List<ClanInstanceDefinition>, Logger)` uses `DriverManager.getConnection` with URL `jdbc:mysql://host:port/database?useSSL=false&allowPublicKeyRetrieval=true`, prepared statement, maps rows to `RemoteClanRef` using `def.getGroupId()` / `def.getDisplayName()`.
- Open/close connection per query (no new pool dependency).
- Log and continue on per-instance failure.

- [ ] **Step 4: Run tests**

Run: `mvn -q -Dtest=ClanInstanceRegistryTest test`

Expected: PASS

- [ ] **Step 5: Commit** (if requested)

```bash
git add src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistry.java src/test/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistryTest.java
git commit -m "feat: query player clans across SimpleClans instance databases"
```

---
