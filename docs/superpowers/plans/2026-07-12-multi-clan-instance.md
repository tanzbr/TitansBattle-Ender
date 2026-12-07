# Multi-clan / multi-instance Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Let TitansBattle on the event/core server discover clans from multiple SimpleClans MySQL instance groups, persist a player-selected clan, require it for `groupMode` joins, award ClanLeague points via the Bukkit API, provide `@` clan chat, and expose selected-clan placeholders.

**Architecture:** TitansBattle owns read-only JDBC access to each configured instance DB, stores selection in `tb_selected_clan`, replaces `SimpleClansGroupManager` with `SelectedClanGroupManager` when instances are configured, and awards points through `LeaguePointsService` (no console `clanleague addevent`).

**Tech Stack:** Java 17, Paper API, Maven, JUnit 5, Mockito, JDBC/MySQL, ClanLeague API (`net.endercraft.clanleague:ClanLeague:2.19.3-SNAPSHOT`, provided), PlaceholderAPI (soft).

**Spec:** `docs/superpowers/specs/2026-07-12-multi-clan-instance-design.md`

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

## File structure

| Path | Responsibility |
|------|----------------|
| `.../clans/RemoteClanRef.java` | Immutable clan identity from a remote instance DB |
| `.../clans/ClanInstanceDefinition.java` | Parsed config for one instance group |
| `.../clans/ClanInstanceRegistry.java` | Read-only JDBC listing/membership across instances |
| `.../clans/SelectedClanStore.java` | Persist/validate `tb_selected_clan` |
| `.../types/SelectedClanGroup.java` | `Group` adapter over `RemoteClanRef` |
| `.../managers/SelectedClanGroupManager.java` | `GroupManager` backed by selected clans |
| `.../clans/ClanSelectMenu.java` | Chest GUI |
| `.../listeners/ClanSelectMenuListener.java` | Click/drag cancel + select |
| `.../listeners/SelectedClanChatListener.java` | `@` clan chat |
| `.../clans/SelectedClanChatShortcut.java` | Pure `@` parsing helper (testable) |
| `.../league/LeaguePointsBridge.java` | ClanLeague submit + operation keys |
| `.../managers/ConfigManager.java` | Load `clan-instances` |
| `.../managers/DatabaseManager.java` | Call `SelectedClanStore.setup()` |
| `.../managers/ClanLockManager.java` | Document that `clan_id` stores `groupId:clanId` |
| `.../TitansBattle.java` | Wire registry/store/group manager/listeners |
| `.../commands/TBCommands.java` | `/tb clan` |
| `.../hooks/papi/TBExpansion.java` | Selected-clan placeholders |
| `.../games/FreeForAllGame.java`, `EliminationTournamentGame.java`, `BaseGame.java` | Replace `clanleague addevent` |
| `src/main/resources/config.yml`, `language-*.yml`, `plugin.yml`, `pom.xml` | Config, messages, softdepend, ClanLeague dep |

---

### Task 1: Domain model — `RemoteClanRef` + lock key

**Files:**
- Create: `src/main/java/me/roinujnosde/titansbattle/clans/RemoteClanRef.java`
- Test: `src/test/java/me/roinujnosde/titansbattle/clans/RemoteClanRefTest.java`

**Interfaces:**
- Consumes: nothing
- Produces: `RemoteClanRef(String groupId, long clanId, String tag, String colorTag, String name, String instanceDisplayName)` with getters; `String lockKey()` → `groupId + ":" + clanId`; `equals`/`hashCode` on `groupId` + `clanId`

- [ ] **Step 1: Write the failing test**

```java
package me.roinujnosde.titansbattle.clans;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RemoteClanRefTest {
    @Test
    void lockKeyCombinesGroupIdAndClanId() {
        RemoteClanRef ref = new RemoteClanRef("survival", 42L, "abc", "&cabc", "Alpha", "Survival");
        assertEquals("survival:42", ref.lockKey());
    }

    @Test
    void equalityIgnoresDisplaySnapshots() {
        RemoteClanRef a = new RemoteClanRef("survival", 42L, "abc", "&cabc", "Alpha", "Survival");
        RemoteClanRef b = new RemoteClanRef("survival", 42L, "xyz", "&axyz", "Beta", "Survival");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void differentGroupIdsAreNotEqual() {
        RemoteClanRef a = new RemoteClanRef("survival", 42L, "abc", "abc", "A", "Survival");
        RemoteClanRef b = new RemoteClanRef("oneblock", 42L, "abc", "abc", "A", "OneBlock");
        assertNotEquals(a, b);
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -Dtest=RemoteClanRefTest test`

Expected: FAIL (class not found)

- [ ] **Step 3: Write minimal implementation**

```java
package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.NotNull;
import java.util.Objects;

public final class RemoteClanRef {
    private final String groupId;
    private final long clanId;
    private final String tag;
    private final String colorTag;
    private final String name;
    private final String instanceDisplayName;

    public RemoteClanRef(@NotNull String groupId, long clanId, @NotNull String tag,
                         @NotNull String colorTag, @NotNull String name,
                         @NotNull String instanceDisplayName) {
        this.groupId = groupId;
        this.clanId = clanId;
        this.tag = tag;
        this.colorTag = colorTag;
        this.name = name;
        this.instanceDisplayName = instanceDisplayName;
    }

    public @NotNull String getGroupId() { return groupId; }
    public long getClanId() { return clanId; }
    public @NotNull String getTag() { return tag; }
    public @NotNull String getColorTag() { return colorTag; }
    public @NotNull String getName() { return name; }
    public @NotNull String getInstanceDisplayName() { return instanceDisplayName; }

    public @NotNull String lockKey() {
        return groupId + ":" + clanId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RemoteClanRef)) return false;
        RemoteClanRef that = (RemoteClanRef) o;
        return clanId == that.clanId && groupId.equals(that.groupId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(groupId, clanId);
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -Dtest=RemoteClanRefTest test`

Expected: PASS

- [ ] **Step 5: Commit** (only if user requested commits)

```bash
git add src/main/java/me/roinujnosde/titansbattle/clans/RemoteClanRef.java src/test/java/me/roinujnosde/titansbattle/clans/RemoteClanRefTest.java
git commit -m "feat: add RemoteClanRef domain model for multi-instance clans"
```

---

### Task 2: Config — load `clan-instances`

**Files:**
- Create: `src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceDefinition.java`
- Modify: `src/main/java/me/roinujnosde/titansbattle/managers/ConfigManager.java`
- Modify: `src/main/resources/config.yml`
- Test: `src/test/java/me/roinujnosde/titansbattle/managers/ConfigManagerClanInstancesTest.java`

**Interfaces:**
- Consumes: Bukkit `YamlConfiguration` / `ConfigurationSection`
- Produces: `ClanInstanceDefinition` fields: `groupId`, `displayName`, `tablePrefix`, `host`, `port`, `database`, `username`, `password`; `ConfigManager.getClanInstances()` → `List<ClanInstanceDefinition>`

- [ ] **Step 1: Write the failing test**

```java
package me.roinujnosde.titansbattle.managers;

import me.roinujnosde.titansbattle.clans.ClanInstanceDefinition;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ConfigManagerClanInstancesTest {
    @Test
    void loadsClanInstancesFromConfig() throws Exception {
        ConfigManager manager = new ConfigManager();
        YamlConfiguration config = new YamlConfiguration();
        config.set("clan-instances.survival.display-name", "Survival");
        config.set("clan-instances.survival.table-prefix", "sc_");
        config.set("clan-instances.survival.mysql.host", "db.example");
        config.set("clan-instances.survival.mysql.port", 3307);
        config.set("clan-instances.survival.mysql.database", "sc_survival");
        config.set("clan-instances.survival.mysql.username", "ro");
        config.set("clan-instances.survival.mysql.password", "secret");
        config.set("clan-instances.oneblock.display-name", "OneBlock");
        config.set("clan-instances.oneblock.table-prefix", "sc_");
        config.set("clan-instances.oneblock.mysql.host", "localhost");
        config.set("clan-instances.oneblock.mysql.port", 3306);
        config.set("clan-instances.oneblock.mysql.database", "sc_oneblock");
        config.set("clan-instances.oneblock.mysql.username", "ro");
        config.set("clan-instances.oneblock.mysql.password", "");
        Field field = ConfigManager.class.getDeclaredField("config");
        field.setAccessible(true);
        field.set(manager, config);
        manager.loadClanInstances(); // package-visible or public method called from load()

        List<ClanInstanceDefinition> list = manager.getClanInstances();
        assertEquals(2, list.size());
        ClanInstanceDefinition survival = list.stream().filter(i -> i.getGroupId().equals("survival")).findFirst().orElseThrow();
        assertEquals("Survival", survival.getDisplayName());
        assertEquals("sc_", survival.getTablePrefix());
        assertEquals("db.example", survival.getHost());
        assertEquals(3307, survival.getPort());
        assertEquals("sc_survival", survival.getDatabase());
        assertEquals("ro", survival.getUsername());
        assertEquals("secret", survival.getPassword());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -Dtest=ConfigManagerClanInstancesTest test`

Expected: FAIL

- [ ] **Step 3: Implement `ClanInstanceDefinition` + `ConfigManager` loading**

Add to `config.yml`:

```yaml
# Read-only SimpleClans MySQL per instance group (event/core server)
clan-instances:
  # survival:
  #   display-name: "Survival"
  #   table-prefix: "sc_"
  #   mysql:
  #     host: localhost
  #     port: 3306
  #     database: simpleclans_survival
  #     username: titansbattle_ro
  #     password: ""
  # oneblock:
  #   display-name: "OneBlock"
  #   table-prefix: "sc_"
  #   mysql:
  #     host: localhost
  #     port: 3306
  #     database: simpleclans_oneblock
  #     username: titansbattle_ro
  #     password: ""
```

In `ConfigManager.load()`, call `loadClanInstances()`. Parse `clan-instances` section keys as `groupId`; defaults: `table-prefix=sc_`, `port=3306`, empty strings for missing credentials.

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -Dtest=ConfigManagerClanInstancesTest test`

Expected: PASS

- [ ] **Step 5: Commit** (if requested)

```bash
git add src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceDefinition.java src/main/java/me/roinujnosde/titansbattle/managers/ConfigManager.java src/main/resources/config.yml src/test/java/me/roinujnosde/titansbattle/managers/ConfigManagerClanInstancesTest.java
git commit -m "feat: load clan-instances MySQL config for multi-group clans"
```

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

### Task 5: `SelectedClanGroup` + `SelectedClanGroupManager`

**Files:**
- Create: `src/main/java/me/roinujnosde/titansbattle/types/SelectedClanGroup.java`
- Create: `src/main/java/me/roinujnosde/titansbattle/managers/SelectedClanGroupManager.java`
- Modify: `src/main/java/me/roinujnosde/titansbattle/TitansBattle.java` (`loadGroupsPlugin`)
- Test: `src/test/java/me/roinujnosde/titansbattle/managers/SelectedClanGroupManagerTest.java`

**Interfaces:**
- Consumes: `SelectedClanStore`, `GroupData` via existing `idToData`
- Produces:
  - `SelectedClanGroup.getId()` → `ref.lockKey()` (`groupId:clanId`)
  - `getName()` → clan name; `getUniqueName()` → tag; `disband()` no-op
  - `isMember(uuid)` → store’s selection equals this ref
  - `SelectedClanGroupManager.getGroup(uuid)` → from `store.get(uuid)` (not validated — validation at join)
  - `sameGroup(u1,u2)` → both have selection and equal refs
  - `getGroups()` → distinct groups from `store.getAllCachedSelections()`

- [ ] **Step 1: Write failing tests**

```java
@Test
void sameGroupRequiresMatchingGroupIdAndClanId() {
    SelectedClanStore store = mock(SelectedClanStore.class);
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
    // assert getId() equals "survival:1"
}
```

Use a minimal mock/`TitansBattle` stub if needed; if constructing GroupManager requires live plugin, extract `idToData` usage carefully or pass `Function<String, GroupData>` like parent.

- [ ] **Step 2: Run — expect FAIL**

- [ ] **Step 3: Implement group + manager; change `TitansBattle.loadGroupsPlugin()`**

```java
private void loadGroupsPlugin() {
    if (!getConfigManager().getClanInstances().isEmpty()) {
        // SelectedClanGroupManager set later after store is ready, OR create placeholders here
        return;
    }
    if (getServer().getPluginManager().getPlugin("SimpleClans") != null) {
        setGroupManager(new SimpleClansGroupManager(this));
    }
}
```

Prefer: after `DatabaseManager` + store + registry init, if `clan-instances` non-empty → `setGroupManager(new SelectedClanGroupManager(this, store))`; else fall back to SimpleClans. Group-mode games still require a non-null GroupManager.

- [ ] **Step 4: Run tests — PASS**

- [ ] **Step 5: Commit** (if requested)

```bash
git commit -m "feat: use selected clan as TitansBattle group identity"
```

---

### Task 6: Join gate + language for missing selection

**Files:**
- Modify: `src/main/java/me/roinujnosde/titansbattle/listeners/JoinGameListener.java` (message key only if needed)
- Modify: `src/main/resources/language-en.yml`, `language-pt_BR.yml` (and optionally pl/ru)
- Modify: `src/main/java/me/roinujnosde/titansbattle/BaseGame.java` — clan-lock already uses `getId()`; ensure join uses selected group
- Test: `src/test/java/me/roinujnosde/titansbattle/clans/SelectedClanJoinGateTest.java`

**Behavior:**
- `JoinGameListener.groupMode` already cancels when `warrior.getGroup() == null` with `not_in_a_group`.
- Update language strings to mention `/tb clan`.
- Before `onJoin` / in `canJoin`, call `store.getValidated(uuid)` so invalid membership clears and `getGroup()` returns null.
- Hook validation in `SelectedClanGroupManager.getGroup` **or** explicitly in `BaseGame.canJoin` / `TBCommands.join` — prefer validating inside `getGroup` only when a flag is set is messy; **prefer** `BaseGame.canJoin` for groupMode:

```java
if (getConfig().isGroupMode()) {
    plugin.getSelectedClanStore().ifPresent(store -> store.getValidated(warrior.getUniqueId()));
}
```

Then existing `JoinGameListener` + clan-lock paths work.

- [ ] **Step 1: Failing unit test for validation-before-join helper**

```java
@Test
void validatedMissingSelectionMeansNoGroup() {
    // store empty → manager.getGroup returns null
}
@Test
void validatedInvalidClearsAndReturnsNull() { ... }
```

- [ ] **Step 2–4: Implement validation call site + update messages**

`not_in_a_group` (en): `"&b» You must select a clan with /tb clan before joining!"`  
(pt): `"&b» Você precisa selecionar um clan com /tb clan antes de entrar!"`

Add keys for menu/chat later in Task 7/9, or add all language keys in Task 7.

- [ ] **Step 5: Commit** (if requested)

```bash
git commit -m "feat: require validated selected clan to join groupMode events"
```

---

### Task 7: Chest GUI + `/tb clan` command

**Files:**
- Create: `src/main/java/me/roinujnosde/titansbattle/clans/ClanSelectMenu.java`
- Create: `src/main/java/me/roinujnosde/titansbattle/listeners/ClanSelectMenuListener.java`
- Modify: `src/main/java/me/roinujnosde/titansbattle/commands/TBCommands.java`
- Modify: `src/main/java/me/roinujnosde/titansbattle/managers/ListenerManager.java` (register listener)
- Modify: `src/main/resources/plugin.yml` — add `titansbattle.clan` under `titansbattle.player` children
- Modify: language files — menu titles, empty list, selected confirm
- Test: `src/test/java/me/roinujnosde/titansbattle/clans/ClanSelectMenuTest.java` (item naming / slot mapping without Bukkit if possible)

**Interfaces:**
- Consumes: `ClanInstanceRegistry.listClans`, `SelectedClanStore`
- Produces: `ClanSelectMenu.open(Player)` async fetch then sync open; inventory holder class identifying the menu; click → `store.set` + close

Command:

```java
@Subcommand("clan|selectclan")
@CommandPermission("titansbattle.clan")
@Description("...")
public void selectClan(Player sender) {
    plugin.getClanSelectMenu().open(sender);
}
```

GUI: size 27; title from language; each clan = PAPER or BANNER named `&a[{display}] &f{tag}` lore: name, groupId, selected marker.

- [ ] **Step 1: Write test for building display lines / slot→ref map from a list of `RemoteClanRef`**

```java
@Test
void mapsSlotsToClansInOrder() {
    List<RemoteClanRef> clans = List.of(
        new RemoteClanRef("survival", 1L, "a", "a", "A", "Survival"),
        new RemoteClanRef("oneblock", 2L, "b", "b", "B", "OneBlock"));
    Map<Integer, RemoteClanRef> map = ClanSelectMenu.mapSlots(clans);
    assertEquals("survival", map.get(0).getGroupId());
    assertEquals("oneblock", map.get(1).getGroupId());
}
```

- [ ] **Step 2–4: Implement menu, listener, command, languages, register listener**

Async pattern:

```java
Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
    List<RemoteClanRef> clans = registry.listClans(player.getUniqueId());
    Bukkit.getScheduler().runTask(plugin, () -> openInventory(player, clans));
});
```

- [ ] **Step 5: Commit** (if requested)

```bash
git commit -m "feat: add /tb clan chest menu for multi-instance clan selection"
```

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

### Task 9: `@` clan chat

**Files:**
- Create: `src/main/java/me/roinujnosde/titansbattle/clans/SelectedClanChatShortcut.java`
- Create: `src/main/java/me/roinujnosde/titansbattle/listeners/SelectedClanChatListener.java`
- Modify: `ListenerManager.java`
- Modify: language files — format + deny
- Test: `src/test/java/me/roinujnosde/titansbattle/clans/SelectedClanChatShortcutTest.java`

**Interfaces:**
- Produces: `static String getClanChatShortcutMessage(String message)` — same rules as SimpleClans (skip leading `§`/`&` color pairs; require `@`; strip `@`; empty content → null)

- [ ] **Step 1: Failing tests**

```java
@Test
void stripsAtPrefix() {
    assertEquals("hello", SelectedClanChatShortcut.getClanChatShortcutMessage("@hello"));
}
@Test
void skipsLeadingColorCodes() {
    assertEquals("§chello", SelectedClanChatShortcut.getClanChatShortcutMessage("§c@hello"));
}
@Test
void returnsNullWhenNoAt() {
    assertNull(SelectedClanChatShortcut.getClanChatShortcutMessage("hello"));
}
@Test
void returnsNullWhenEmptyAfterAt() {
    assertNull(SelectedClanChatShortcut.getClanChatShortcutMessage("@   "));
}
```

- [ ] **Step 2–4: Implement parser + listener**

Listener (`AsyncPlayerChatEvent`, priority HIGH):

1. Parse shortcut; if null, return.
2. `store.getValidated(player)` — if empty, cancel, send deny, return.
3. Cancel event; format message; for each online player, if their `store.get(uuid)` equals sender’s ref, send message.

Format key example: `selected-clan-chat: "&7[{0}&7] &f{1}: &7{2}"` with colorTag, player name, message.

- [ ] **Step 5: Commit** (if requested)

```bash
git commit -m "feat: add @ selected-clan chat on the event server"
```

---

### Task 10: Placeholders

**Files:**
- Modify: `src/main/java/me/roinujnosde/titansbattle/hooks/papi/TBExpansion.java`
- Modify: `src/test/java/me/roinujnosde/titansbattle/hooks/papi/TBExpansionPlaceholderTest.java`

**Placeholders:**

| Identifier | Source |
|------------|--------|
| `selected_clan_name` | `store.getValidated` → name |
| `selected_clan_tag` | tag |
| `selected_clan_color_tag` | colorTag |
| `selected_clan_group` | instanceDisplayName |

Also change `player_group_name` to prefer selected clan name when store present (so scoreboards match competition identity).

- [ ] **Step 1: Extend existing placeholder tests with new cases (mock store on plugin if needed)**

- [ ] **Step 2–4: Implement switch cases; run `TBExpansionPlaceholderTest`**

- [ ] **Step 5: Commit** (if requested)

```bash
git commit -m "feat: add placeholders for selected multi-instance clan"
```

---

### Task 11: Wire-up, reload, smoke verification

**Files:**
- Modify: `TitansBattle.java` — init order: ConfigManager → DatabaseManager → SelectedClanStore.setup → ClanInstanceRegistry → SelectedClanGroupManager → menus/listeners/bridge
- Modify: reload command path to rebuild registry from config
- Ensure getters: `getSelectedClanStore()`, `getClanInstanceRegistry()`, `getLeaguePointsBridge()`, `getClanSelectMenu()`

- [ ] **Step 1: Manual checklist as automated smoke where possible**

Run full suite:

```bash
mvn -q test
```

Expected: all tests PASS

- [ ] **Step 2: Grep confirmations**

```bash
rg "clanleague addevent" src/
rg "SelectedClan" src/main/java
```

Expected: no `clanleague addevent`; SelectedClan classes present.

- [ ] **Step 3: Commit** (if requested)

```bash
git commit -m "feat: wire multi-clan selection, league bridge, and chat on enable"
```

---

## Spec coverage checklist

| Spec requirement | Task |
|------------------|------|
| Configure MySQL per instance group | 2, 3 |
| Persist selected clan | 4 |
| Chest GUI `/tb clan` | 7 |
| Block groupMode join without selection | 5, 6 |
| ClanLeague API scoring | 8 |
| `@` clan chat server-wide | 9 |
| Placeholders name/tag/color_tag (+ group) | 10 |
| Auto-clear invalid selection | 4, 6 |
| Clan-lock `groupId:clanId` | 1, 5 (`getId()` = lockKey) |
| No console fallback | 8 |
| Skip failing instance DBs | 3 |

## Self-review notes

- Types consistent: `RemoteClanRef` → store → `SelectedClanGroup.getRemoteClanRef()` → `LeagueClanRef`.
- No TBD placeholders left in tasks.
- `deleteGroups` becomes a no-op disband under selected clans (acceptable per non-goals / event-core server).
- ClanLeague must be `mvn install`ed locally before TitansBattle compiles Task 8+.
