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

### Task 8: ClanLeague dependency + `LeaguePointsBridge`

**Files:**
- Modify: `pom.xml` — add ClanLeague provided dependency
- Create: `src/main/java/me/roinujnosde/titansbattle/league/LeaguePointsBridge.java`
- Modify: `plugin.yml` — softdepend `ClanLeague`
- Modify: `FreeForAllGame.java`, `EliminationTournamentGame.java`, `BaseGame.java` — replace dispatchCommand
- Test: `src/test/java/me/roinujnosde/titansbattle/league/LeaguePointsBridgeTest.java`

**Prerequisite:** Install ClanLeague into local Maven from sibling repo:

```bash
cd ../SimpleClans-Ender/clanleague && mvn -q install -DskipTests
```

`pom.xml`:

```xml
<dependency>
  <groupId>net.endercraft.clanleague</groupId>
  <artifactId>ClanLeague</artifactId>
  <version>2.19.3-SNAPSHOT</version>
  <scope>provided</scope>
</dependency>
```

**Interfaces:**
- Consumes: `RemoteClanRef` or `SelectedClanGroup` / snapshot fields; Bukkit `ServicesManager`
- Produces:
  - `void award(RemoteClanRef clan, int points, String reason, String operationKey)`
  - `static String placeKey(String game, String date, int place, String groupId, long clanId)`
  - `static String killKey(String game, String date, String groupId, long clanId, UUID killer, UUID victim)`
  - `static String ktkKey(...)` same shape with `:ktk:`

Implementation:

```java
RegisteredServiceProvider<LeaguePointsService> reg =
    Bukkit.getServicesManager().getRegistration(LeaguePointsService.class);
if (reg == null) {
    plugin.getLogger().warning("ClanLeague not available; skipping league points");
    return;
}
LeagueClanRef ref = new LeagueClanRef(clan.getGroupId(), clan.getClanId(), clan.getTag(), clan.getName());
LeaguePointsRequest request = new LeaguePointsRequest(
    ref, points, LeagueScope.BOTH, reason, "titansbattle", operationKey);
reg.getProvider().submit(request).whenComplete((result, err) -> {
    if (err != null) {
        plugin.getLogger().warning("League points failed: " + err.getMessage());
        return;
    }
    LeaguePointsStatus status = result.getStatus();
    if (status != LeaguePointsStatus.APPLIED && status != LeaguePointsStatus.ALREADY_APPLIED) {
        plugin.getLogger().warning("League points status " + status + " for " + operationKey);
    }
});
```

Replace every:

```java
Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
    String.format("clanleague addevent %s %d %s", ...));
```

with bridge calls. Groups passed in must expose `groupId`/`clanId` — add getters on `SelectedClanGroup` (`getRemoteClanRef()`). When awarding from event snapshot `Group`, cast/check `instanceof SelectedClanGroup`.

- [ ] **Step 1: Failing tests for operationKey builders + mock submit**

```java
@Test
void placeOperationKeyIsDeterministic() {
    assertEquals("tb:Gladiador:2026-07-12:place:1:survival:42",
        LeaguePointsBridge.placeKey("Gladiador", "2026-07-12", 1, "survival", 42L));
}

@Test
void awardSubmitsBothScopeRequest() {
    LeaguePointsService service = mock(LeaguePointsService.class);
    when(service.submit(any())).thenReturn(CompletableFuture.completedFuture(
        LeaguePointsResult.applied(List.of())));
    // inject service into bridge, call award, verify request fields
}
```

- [ ] **Step 2–4: Implement bridge; replace all addevent sites; add softdepend**

Grep to confirm zero remaining `clanleague addevent` strings.

- [ ] **Step 5: Commit** (if requested)

```bash
git commit -m "feat: award ClanLeague points via LeaguePointsService API"
```

---
