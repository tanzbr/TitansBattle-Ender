# Task 7 Report: Chest GUI + `/tb clan` command

## Status: Complete

## What was implemented

### `ClanSelectMenu`
- Constructor injection: `TitansBattle`, nullable `ClanInstanceRegistry`, `SelectedClanStore`.
- `open(Player)` — async `registry.listClans`, sync chest open (27 slots).
- Pure helpers: `mapSlots`, `buildDisplayName`.
- `Holder` implements `InventoryHolder` with slot→`RemoteClanRef` map.
- Registry fallback: creates from `ConfigManager.getClanInstances()` on demand when injected registry is null.
- Items: PAPER, display `&a[{instance}] &f{tag}`, lore name/groupId/selected marker.

### `ClanSelectMenuListener`
- Cancels clicks on menu inventory; click → `store.set`, close, confirm message.

### `/tb clan|selectclan`
- Permission `titansbattle.clan`; calls `plugin.getClanSelectMenu().open(sender)`.

### Wiring
- `TitansBattle`: `getClanSelectMenu` / `setClanSelectMenu`; menu created when clan instances configured.
- `ListenerManager.registerGeneralListeners`: registers `ClanSelectMenuListener` when menu present.
- `plugin.yml`: `titansbattle.clan` under `titansbattle.player` children.

### Language (en + pt_BR)
- `command.description.clan`, `clan-select-title`, `clan-select-empty`, `clan-select-selected`, `clan-select-selected-marker`, `clan-select-unavailable`

## Tests

`ClanSelectMenuTest` — 2 tests, all PASS:
- `mapsSlotsToClansInOrder`
- `buildDisplayNameFormatsInstanceAndTag`

```bash
mvn -q test "-Dtest=ClanSelectMenuTest,SelectedClanStoreTest,SelectedClanJoinGateTest"  # 11/11 PASS
```

## Files changed

| File | Action |
|------|--------|
| `src/main/java/.../clans/ClanSelectMenu.java` | Created |
| `src/main/java/.../listeners/ClanSelectMenuListener.java` | Created |
| `src/main/java/.../commands/TBCommands.java` | Added `selectClan` subcommand |
| `src/main/java/.../managers/ListenerManager.java` | Register menu listener |
| `src/main/java/.../TitansBattle.java` | Menu getter/setter + init on clan instances |
| `src/main/resources/plugin.yml` | `titansbattle.clan` permission |
| `src/main/resources/language-en.yml` | Menu/command keys |
| `src/main/resources/language-pt_BR.yml` | Menu/command keys |
| `src/test/java/.../clans/ClanSelectMenuTest.java` | Created |

## Concerns / deferred

- **Shared registry until Task 11** — menu builds ephemeral registry from config when injected registry is null; `SelectedClanStore` registry still unwired for `getValidated` membership checks.
- **No Bukkit integration test** — click/open flow not covered; slot/display helpers unit-tested only.
- **Reload** — menu/registry not rebuilt on `/tb reload` until Task 11.

## Commit

```
feat: add /tb clan chest menu for multi-instance clan selection
```
