# Task 8 Report: ClanLeague dependency + LeaguePointsBridge

## Status: Complete

## What was implemented

### Dependency & plugin.yml
- `pom.xml`: `net.endercraft.clanleague:ClanLeague:2.19.3-SNAPSHOT` (provided)
- `plugin.yml`: softdepend `ClanLeague`

### `LeaguePointsBridge`
- `award(RemoteClanRef, points, reason, operationKey)` → `LeaguePointsService.submit` with `LeagueScope.BOTH`, `createdBy = "titansbattle"`
- Static keys: `placeKey`, `killKey`, `ktkKey`, `leagueDate()` (`yyyy-MM-dd`)
- `awardFromGroup(Group, ...)` — skips + warns when group is not `SelectedClanGroup`
- `BATCH_KILL_VICTIM` nil UUID for end-of-game kill batch idempotency
- Test-injectable `LeaguePointsService` via package-private constructor

### Wiring
- `TitansBattle`: `leaguePointsBridge` init in `onEnable`, `getLeaguePointsBridge()`

### Replaced `clanleague addevent` (6 sites → 0)
- `BaseGame.processKillTheKillerDeath` → `ktkKey`
- `FreeForAllGame` podium (1st/2nd/3rd) → `placeKey`; kill batch → `killKey`
- `EliminationTournamentGame` kill batch → `killKey`
- Non-`SelectedClanGroup` snapshots log warning and skip (no console fallback)

### `SelectedClanGroup.getRemoteClanRef()`
- Already present from Task 5 — no change needed

## Tests

`LeaguePointsBridgeTest` — 4 tests, all PASS:
- `placeOperationKeyIsDeterministic`
- `killOperationKeyIsDeterministic`
- `ktkOperationKeyIsDeterministic`
- `awardSubmitsBothScopeRequest`

```bash
mvn -q test "-Dtest=LeaguePointsBridgeTest"  # 4/4 PASS
```

Grep: zero `clanleague addevent` in `src/`.

## Files changed

| File | Action |
|------|--------|
| `pom.xml` | ClanLeague provided dependency |
| `src/main/resources/plugin.yml` | softdepend ClanLeague |
| `src/main/java/.../league/LeaguePointsBridge.java` | Created |
| `src/test/java/.../league/LeaguePointsBridgeTest.java` | Created |
| `src/main/java/.../TitansBattle.java` | Bridge init + getter |
| `src/main/java/.../BaseGame.java` | ktk bridge call |
| `src/main/java/.../games/FreeForAllGame.java` | place + kill bridge calls |
| `src/main/java/.../games/EliminationTournamentGame.java` | kill bridge call |

## Concerns / deferred

- **SimpleClans fallback path** — league awards skipped with warning when groups are not `SelectedClanGroup` (expected for event-core; legacy SimpleClans servers won't get league points until Task 11 full wiring).
- **Kill batch key** — uses nil victim UUID per killer per game-day; per-victim keys not used for end-of-game batch awards.
- **Async completion** — failures logged only; no retry (matches brief).

## Commit

```
feat: award ClanLeague points via LeaguePointsService API
```
