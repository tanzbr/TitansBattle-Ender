# Task 11 Report: Wire-up, reload, smoke verification

## Status: Complete

## What was implemented

### `TitansBattle.wireClanInfrastructure()`
Replaces `loadGroupsPlugin()` with full multi-clan wiring:

1. `configManager.load()` already ran (clan-instances available)
2. `databaseManager.setup()` already created `SelectedClanStore`
3. When `clan-instances` non-empty:
   - `ClanInstanceRegistry.create(instances, logger)` → field `clanInstanceRegistry`
   - `store.setClanInstanceRegistry(registry)`
   - `SelectedClanGroupManager` + `ClanSelectMenu(plugin, registry, store)` (shared registry, not ephemeral)
   - `listenerManager.registerClanListenersIfAbsent()`
4. When empty: clear registry/menu; fall back to `SimpleClansGroupManager` if SimpleClans present

### Init order (`onEnable`)
`configManager.load()` → `databaseManager.setup()` → `wireClanInfrastructure()` → `LeaguePointsBridge` → `registerGeneralListeners()` (clan listeners via `registerClanListenersIfAbsent`)

### Reload path (`/tb reload`)
After `configManager.load()`, calls `plugin.wireClanInfrastructure()` to rebuild registry and re-bind store + menu.

### Getters
- `getSelectedClanStore()` — existing (when `SelectedClanGroupManager` active)
- `getClanInstanceRegistry()` — **added**
- `getLeaguePointsBridge()` — existing
- `getClanSelectMenu()` — existing

### Reload-safe menu listener
`ClanSelectMenuListener` resolves `plugin.getClanSelectMenu()` per click (not cached at construction) so `/tb reload` picks up the new menu instance.

### `ListenerManager`
- `registerClanListenersIfAbsent()` — idempotent clan listener registration (enable + reload when instances added)

## Verification

### `mvn -q clean test`
**PASS** — 23 test classes, 77 tests, 0 failures, 0 errors

```
mvn -q clean test
# exit code 0
```

### Grep: `clanleague addevent`
```
rg "clanleague addevent" src/
# No matches found
```

### Grep: `SelectedClan` classes in `src/main/java`
Present in 15 files including:
- `SelectedClanStore`, `SelectedClanRepository`, `JdbcSelectedClanRepository`
- `SelectedClanGroup`, `SelectedClanGroupManager`
- `SelectedClanChatListener`, `SelectedClanChatShortcut`
- `ClanSelectMenu`, `ClanInstanceRegistry`

## Files changed (committed)

| File | Change |
|------|--------|
| `TitansBattle.java` | `wireClanInfrastructure()`, `getClanInstanceRegistry()`, registry field |
| `TBCommands.java` | reload calls `wireClanInfrastructure()` |
| `ListenerManager.java` | `registerClanListenersIfAbsent()` |
| `ClanSelectMenuListener.java` | dynamic menu lookup on click |

## Concerns

- **TBExpansionPlaceholderTest compile fix (local, not committed):** HEAD was missing `import org.junit.jupiter.api.Test` and had ambiguous `getWarrior(any(...))` mock; fixed locally so `mvn clean test` passes. Recommend cherry-picking into a task-10 follow-up commit.
- **Reload toggling clan mode:** listeners registered when instances become non-empty on reload; not unregistered when instances cleared (chat/menu handlers no-op when menu/store absent).
- **Manual smoke on event server** still needed: `/tb clan` GUI, `@` chat, join gate with `groupMode`, league scoring after game end.

## Commit

```
feat: wire multi-clan selection, league bridge, and chat on enable
```
