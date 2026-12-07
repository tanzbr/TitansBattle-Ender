# Task 2 Report: Config — load `clan-instances`

## Status: DONE

## Summary

Added `ClanInstanceDefinition` and taught `ConfigManager` to parse the `clan-instances` section from `config.yml`, with defaults (`table-prefix=sc_`, `port=3306`, empty strings for missing credential fields). `loadClanInstances()` is package-visible and invoked from `load()`.

## Files Changed

| File | Purpose |
|------|---------|
| `src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceDefinition.java` | Immutable config DTO |
| `src/main/java/me/roinujnosde/titansbattle/managers/ConfigManager.java` | `loadClanInstances()`, `getClanInstances()`, wired into `load()` |
| `src/main/resources/config.yml` | Commented `clan-instances` template |
| `src/test/java/me/roinujnosde/titansbattle/managers/ConfigManagerClanInstancesTest.java` | TDD test (reflection inject + parse) |

## TDD Evidence

### RED — Failing test

**Command:** `mvn -q -Dtest=ConfigManagerClanInstancesTest test`

**Exit code:** 1 — compilation errors: `ClanInstanceDefinition` not found, `loadClanInstances()` / `getClanInstances()` missing.

### GREEN — Passing test

**Command:** `mvn -q -Dtest=ConfigManagerClanInstancesTest test`

**Exit code:** 0 — `loadsClanInstancesFromConfig` passes (2 instances, survival fields asserted).

## Commit

| SHA | Subject |
|-----|---------|
| `60763ac` | feat: load clan-instances MySQL config for multi-group clans |

**Files committed:** Only the four task files above (`.superpowers/` left untracked).

## Self-Review

| Requirement | Met? |
|-------------|------|
| `ClanInstanceDefinition` fields + getters | Yes |
| Parse `clan-instances` keys as `groupId` | Yes |
| Defaults: `sc_`, `3306`, empty credential strings | Yes |
| `loadClanInstances()` from `load()` | Yes |
| Package-visible loader for test | Yes |
| Commented `config.yml` template | Yes |

## Concerns

- `getClanInstances()` returns the internal list (mutable if callers modify it); acceptable for now, same pattern as `getEvents()`.
- No test for empty/missing `clan-instances` section (defaults to empty list via early return).
- No validation of required fields at load time (credentials may be blank until operators configure).
