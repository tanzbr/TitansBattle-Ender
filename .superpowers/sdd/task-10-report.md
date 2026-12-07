# Task 10 Report: Placeholders for selected clan

## Status: Complete

## What was implemented

### `TBExpansion`
- Added placeholders via `store.getValidated(player)`:
  - `selected_clan_name` → `RemoteClanRef.getName()`
  - `selected_clan_tag` → `getTag()`
  - `selected_clan_color_tag` → `getColorTag()`
  - `selected_clan_group` → `getInstanceDisplayName()`
- `player_group_name` now prefers validated selected-clan name over `warrior.getGroup().getName()` when the store is present.
- Registered new identifiers in `getPlaceholders()`.

### `TBExpansionPlaceholderTest`
- Extended `expansionWith` helper to mock `getSelectedClanStore()` and default `DatabaseManager`.
- Added 5 tests for selected-clan fields, empty states, and `player_group_name` preference/fallback.

## Tests

```bash
mvn -q test "-Dtest=TBExpansionPlaceholderTest"  # 13/13 PASS
```

## Files changed

| File | Action |
|------|--------|
| `src/main/java/.../hooks/papi/TBExpansion.java` | Modified |
| `src/test/java/.../hooks/papi/TBExpansionPlaceholderTest.java` | Modified |

## Concerns / deferred

- **`selected_clan_group` fallback** — design doc mentions `groupId` fallback when display name missing; brief uses `instanceDisplayName` only.
- **Other live group placeholders** (`player_group_remaining`, `player_group_kills`) unchanged; only `player_group_name` updated per brief.

## Commit

```
feat: add placeholders for selected multi-instance clan
```
