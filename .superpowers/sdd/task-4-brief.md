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

### Task 4: `SelectedClanStore` — persist + validate

**Files:**
- Create: `src/main/java/me/roinujnosde/titansbattle/clans/SelectedClanStore.java`
- Modify: `src/main/java/me/roinujnosde/titansbattle/managers/DatabaseManager.java` (call `store.setup()` after clan lock setup; expose store getter if needed)
- Test: `src/test/java/me/roinujnosde/titansbattle/clans/SelectedClanStoreTest.java`

**Interfaces:**
- Consumes: `Connection` supplier / `DatabaseManager.getConnection()`, `ClanInstanceRegistry`
- Produces:
  - `void setup()` — create `tb_selected_clan`
  - `Optional<RemoteClanRef> get(UUID)` — cached, no remote check
  - `Optional<RemoteClanRef> getValidated(UUID)` — clear if `!registry.isMember(...)`
  - `void set(UUID, RemoteClanRef)`
  - `void clear(UUID)`
  - `Collection<RemoteClanRef> getAllCachedSelections()` — for GroupManager listing

Table DDL:

```sql
CREATE TABLE IF NOT EXISTS tb_selected_clan (
  uuid VARCHAR(36) NOT NULL PRIMARY KEY,
  group_id VARCHAR(64) NOT NULL,
  clan_id BIGINT NOT NULL,
  clan_tag VARCHAR(25) NOT NULL,
  clan_name VARCHAR(100) NOT NULL,
  color_tag VARCHAR(255) NOT NULL,
  updated_at BIGINT NOT NULL
);
```

- [ ] **Step 1: Write the failing test** (in-memory fake connection optional — prefer store with injectable `Map` cache + mock registry + mock JDBC via package methods)

Simplest approach: make `SelectedClanStore` accept a `SelectedClanRepository` interface for persistence; production uses JDBC; tests use an in-memory map repository.

```java
@Test
void getValidatedClearsWhenNotMember() {
    InMemoryRepo repo = new InMemoryRepo();
    UUID player = UUID.randomUUID();
    RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
    repo.save(player, ref);
    ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
    when(registry.isMember(player, "survival", 1L)).thenReturn(false);

    SelectedClanStore store = new SelectedClanStore(repo, registry);
    assertTrue(store.getValidated(player).isEmpty());
    assertTrue(store.get(player).isEmpty());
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
}
```

- [ ] **Step 2: Run test — expect FAIL**

- [ ] **Step 3: Implement store + JDBC repository + `DatabaseManager` wiring**

Create table in `setup()`. On plugin enable after DB setup, construct store with real JDBC repo using `DatabaseManager` connection.

- [ ] **Step 4: Run tests — expect PASS**

- [ ] **Step 5: Commit** (if requested)

```bash
git commit -m "feat: persist and validate selected clan in TitansBattle DB"
```

---
