# Task 3 Report: ClanInstanceRegistry — list & membership

## Status
**Complete**

## Commits
- `feat: query player clans across SimpleClans instance databases` — adds `ClanInstanceRegistry`, `ClanInstanceQuery`, `ClanInstanceRegistryTest`

## Files
| File | Action |
|------|--------|
| `src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistry.java` | Created |
| `src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceQuery.java` | Created |
| `src/test/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistryTest.java` | Created |

## Test Summary
```
mvn -q -Dtest=ClanInstanceRegistryTest test
```
- `mergesClansFromAllInstancesAndSkipsFailures` — PASS
- `isMemberChecksSpecificClan` — PASS

## Implementation Notes
- `ClanSqlExecutor` functional interface injected via package-visible constructor for tests.
- `create(instances, Logger)` factory wires JDBC via `ClanInstanceQuery` (DriverManager, per-query connection).
- `listClans` merges results across instances; logs and skips failing DBs.
- `isMember` / `findClan` resolve by `groupId`, filter executor results by `clanId`.
- SQL matches brief: join `players` ↔ `clans` on tag; optional `AND c.id = ?` for membership queries in `ClanInstanceQuery`.

## Concerns
- `isMember`/`findClan` filter in-memory from full clan list when using injected executor; production `create()` path uses unfiltered SQL for executor — membership could use `ClanInstanceQuery.query(def, uuid, clanId)` directly for efficiency (future optimization).
- MySQL JDBC driver not in `pom.xml` (runtime-provided on server, same as existing `DatabaseManager`).
