# Task 5 Report: SelectedClanGroup + SelectedClanGroupManager

## Status: Complete

## What was implemented

### `SelectedClanGroup`
- `getId()` → `ref.lockKey()` (`groupId:clanId`)
- `getName()` → `ref.getName()` (clan name from remote DB)
- `getUniqueName()` → `ref.getTag()`
- `disband()` → no-op
- `isMember(uuid)` → store selection equals this ref
- `isLeaderOrOfficer(uuid)` → `false` (no leader data on event server)
- `getRemoteClanRef()` exposed for downstream tasks (league bridge, placeholders)

### `SelectedClanGroupManager`
- `getGroup(uuid)` → `store.get(uuid)` mapped to `SelectedClanGroup` (unvalidated)
- `sameGroup(u1,u2)` → both have selection and refs are equal
- `getGroups()` → distinct `SelectedClanGroup` from `store.getAllCachedSelections()`
- `buildStringFrom` uses lock-key ids (matches `SimpleClansGroupManager` pattern)
- `GroupData` keyed by `ref.lockKey()`

### `TitansBattle.loadGroupsPlugin()`
- If `clan-instances` non-empty → `SelectedClanGroupManager(this, getDatabaseManager().getSelectedClanStore())`
- Else fall back to `SimpleClansGroupManager` when SimpleClans plugin present
- Safe to wire now: `databaseManager.setup()` runs before `loadGroupsPlugin()` in `onEnable`, so store exists

## Tests

`SelectedClanGroupManagerTest` — 6 tests, all PASS:
- `sameGroupRequiresMatchingGroupIdAndClanId`
- `getGroupReturnsSelectedClanGroupWithLockKeyId`
- `getGroupReturnsNullWhenNoSelection`
- `getGroupsReturnsDistinctGroupsFromCachedSelections`
- `isMemberMatchesStoreSelectionForThisRef`
- `disbandIsNoOp`

```bash
mvn -q test -Dtest=SelectedClanGroupManagerTest  # 6/6 PASS
mvn -q test                                       # full suite PASS
```

## Files changed

| File | Action |
|------|--------|
| `src/main/java/.../types/SelectedClanGroup.java` | Created |
| `src/main/java/.../managers/SelectedClanGroupManager.java` | Created |
| `src/main/java/.../TitansBattle.java` | Modified `loadGroupsPlugin` |
| `src/test/java/.../managers/SelectedClanGroupManagerTest.java` | Created |

## Concerns / deferred to Task 11

- **Registry not wired to store yet** — `SelectedClanStore` registry is still `null` at setup; `getValidated()` won't clear stale selections until Task 11 wires `ClanInstanceRegistry` into the store after registry init.
- **Reload path** — config reload should rebuild registry and re-set group manager; Task 11 covers this.
- **`isLeaderOrOfficer` always false** — acceptable for event server; no remote leader query in scope.
- **Deferred enable hook not needed** — store is ready at `loadGroupsPlugin()` time given current `onEnable` order.

## Commit

```
feat: use selected clan as TitansBattle group identity
```
