# Task 1 Report: Domain model — RemoteClanRef + lock key

## Status: DONE

## Summary

Implemented the immutable `RemoteClanRef` domain type in `me.roinujnosde.titansbattle.clans` with:
- Constructor and getters for `groupId`, `clanId`, `tag`, `colorTag`, `name`, `instanceDisplayName`
- `lockKey()` returning `groupId + ":" + clanId`
- `equals`/`hashCode` based solely on `groupId` + `clanId` (display snapshots ignored)

## Files Created

| File | Purpose |
|------|---------|
| `src/main/java/me/roinujnosde/titansbattle/clans/RemoteClanRef.java` | Domain model |
| `src/test/java/me/roinujnosde/titansbattle/clans/RemoteClanRefTest.java` | Unit tests (3 cases) |

## TDD Evidence

### RED — Failing test (class not found)

**Command:**
```
mvn -q -Dtest=RemoteClanRefTest test
```

**Exit code:** 1

**Output (excerpt):**
```
[ERROR] COMPILATION ERROR :
[ERROR] .../RemoteClanRefTest.java:[9,9] cannot find symbol
  symbol:   class RemoteClanRef
  location: class me.roinujnosde.titansbattle.clans.RemoteClanRefTest
...
[ERROR] Failed to execute goal ... maven-compiler-plugin:3.11.0:testCompile
```

**Result:** FAIL as expected — `RemoteClanRef` did not exist.

### GREEN — Passing tests

**Command:**
```
mvn -q -Dtest=RemoteClanRefTest test
```

**Exit code:** 0

**Output:** (no errors; all 3 tests passed silently with `-q`)

**Result:** PASS — all tests green.

## Commit

| SHA | Subject |
|-----|---------|
| `d0ab0f4` | feat: add RemoteClanRef domain model for multi-instance clans |

**Files committed:** Only `RemoteClanRef.java` and `RemoteClanRefTest.java` (`.superpowers/` left untracked).

## Self-Review

### Requirements coverage

| Requirement | Met? | Notes |
|-------------|------|-------|
| Immutable `final` class | Yes | All fields `private final` |
| Getters for all 6 fields | Yes | `getGroupId`, `getClanId`, `getTag`, `getColorTag`, `getName`, `getInstanceDisplayName` |
| `lockKey()` → `groupId + ":" + clanId` | Yes | Tested with `"survival:42"` |
| `equals`/`hashCode` on `groupId` + `clanId` only | Yes | Display fields ignored in equality test |
| Different `groupId` → not equal | Yes | Dedicated test |
| `@NotNull` annotations | Yes | Matches project JetBrains style |

### Test coverage

- `lockKeyCombinesGroupIdAndClanId` — lock key format
- `equalityIgnoresDisplaySnapshots` — identity vs display data
- `differentGroupIdsAreNotEqual` — cross-group isolation

### Minor gaps (non-blocking)

- No test for different `clanId` with same `groupId` (implied by equality contract but not explicit)
- No `toString()` (not required by brief; may help debugging later)
- Constructor does not validate null `groupId`/strings (consistent with brief; callers responsible)

### Code quality

- Matches brief verbatim
- Follows existing package layout under `me.roinujnosde.titansbattle.clans`
- No unrelated changes in commit

## Concerns

None.
