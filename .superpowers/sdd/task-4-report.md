# Task 4 Report: SelectedClanStore — persist + validate

## Status
**Complete**

## Commits
- `feat: persist and validate selected clan in TitansBattle DB` — adds `SelectedClanStore`, `SelectedClanRepository`, `JdbcSelectedClanRepository`, `SelectedClanStoreTest`; wires store in `DatabaseManager`

## Files
| File | Action |
|------|--------|
| `src/main/java/me/roinujnosde/titansbattle/clans/SelectedClanRepository.java` | Created |
| `src/main/java/me/roinujnosde/titansbattle/clans/SelectedClanStore.java` | Created |
| `src/main/java/me/roinujnosde/titansbattle/managers/JdbcSelectedClanRepository.java` | Created |
| `src/main/java/me/roinujnosde/titansbattle/managers/DatabaseManager.java` | Modified |
| `src/test/java/me/roinujnosde/titansbattle/clans/SelectedClanStoreTest.java` | Created |

## Implementation Notes
- `SelectedClanRepository` interface with injectable persistence; tests use in-memory impl.
- `JdbcSelectedClanRepository` lives in `managers` package to access package-private `DatabaseManager.getConnection()` (same pattern as `ClanLockManager`).
- `SelectedClanStore` maintains in-memory cache; `setup()` creates `tb_selected_clan` and loads all rows.
- `getValidated` clears cache + DB only when registry is wired and `ClanInstanceRegistry.isMember` returns false; when registry is null, returns selection unchanged (validation unavailable until Task 11).
- `DatabaseManager.setup()` constructs store (registry null until Task 11 wires it) and calls `store.setup()` after clan lock setup.
- `instanceDisplayName` not persisted per DDL; JDBC load uses `groupId` as fallback.

## Fix (review finding)
- **Bug:** `getValidated` cleared selection when `registry == null`, wiping DB rows before Task 11 wires the registry.
- **Fix:** Only clear when `registry != null && !registry.isMember(...)`; null registry returns `get(playerUuid)` without clearing.
- **Commit:** `fix: do not clear selected clan when registry is not wired` (`872ebb5`)

## Test Summary (post-fix)
```
mvn -q -Dtest=SelectedClanStoreTest test
```
- `getValidatedClearsWhenNotMember` — PASS
- `getValidatedPreservesSelectionWhenRegistryNull` — PASS
- `setAndGetRoundTrip` — PASS
- `clearRemovesFromCacheAndRepository` — PASS
- `getValidatedReturnsSelectionWhenMember` — PASS

## Concerns
- `setClanInstanceRegistry` must be called from `TitansBattle` init (Task 11) before validation is meaningful in production.
- `instanceDisplayName` snapshot lost on reload — menu/registry can refresh display name from config when listing clans.
