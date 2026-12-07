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
