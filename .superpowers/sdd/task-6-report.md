# Task 6 Report: Join gate + language for missing selection

## Status: Complete

## What was implemented

### `BaseGame.canJoin` (group mode)
- Before clan-lock and `PlayerJoinGameEvent`, calls `plugin.getSelectedClanStore().ifPresent(store -> store.getValidated(warrior.getUniqueId()))`.
- Invalid or missing selection is cleared; `warrior.getGroup()` is null → existing `JoinGameListener.groupMode` cancels with `not_in_a_group`.

### `TitansBattle.getSelectedClanStore()`
- Returns `Optional<SelectedClanStore>` when `groupManager` is `SelectedClanGroupManager`; empty for SimpleClans fallback.

### Language
- `not_in_a_group` updated in `language-en.yml` and `language-pt_BR.yml` to mention `/tb clan`.

## Tests

`SelectedClanJoinGateTest` — 3 tests, all PASS:
- `validatedMissingSelectionMeansNoGroup`
- `validatedInvalidClearsAndReturnsNull`
- `validatedValidSelectionKeepsGroup`

```bash
mvn -q test "-Dtest=SelectedClanJoinGateTest,SelectedClanStoreTest,SelectedClanGroupManagerTest"  # 14/14 PASS
```

## Files changed

| File | Action |
|------|--------|
| `src/main/java/.../BaseGame.java` | Modified `canJoin` validation hook |
| `src/main/java/.../TitansBattle.java` | Added `getSelectedClanStore()` |
| `src/main/resources/language-en.yml` | Updated `not_in_a_group` |
| `src/main/resources/language-pt_BR.yml` | Updated `not_in_a_group` |
| `src/test/java/.../clans/SelectedClanJoinGateTest.java` | Created |

## Concerns / deferred

- **Registry still null until Task 11** — `getValidated` only clears stale selections when `ClanInstanceRegistry` is wired; until then invalid membership is not detected at join (selection still required if present).
- **pl/ru language** — not updated (optional per brief; Task 7 may add keys).
- **No BaseGame integration test** — join gate covered via store + manager contract; full `canJoin` path relies on existing `JoinGameListener` tests + event flow.

## Commit

```
feat: require validated selected clan to join groupMode events
```
