## Global Constraints

- One config entry per SimpleClans **instance group** (`survival`, `oneblock`), not per Bungee server.
- Selected clan required **only** when `groupMode: true`.
- Invalid membership → auto-clear selection on menu/join/placeholder validation.
- Clan-lock identity key = `groupId + ":" + clanId` (never tag alone).
- League scoring uses `LeagueScope.BOTH`, `createdBy = "titansbattle"`, deterministic `operationKey`; no console-command fallback.
- `@` chat is server-wide to online players with the same selected `groupId` + `clanId`.
- Do not install SimpleClans as membership authority on the event server.
- Prefer TDD: failing test → implement → pass → commit per task.
- Do not commit unless the user asked for commits in the session; if commits are requested, use the messages in each task.

---

### Task 1: Domain model — `RemoteClanRef` + lock key

**Files:**
- Create: `src/main/java/me/roinujnosde/titansbattle/clans/RemoteClanRef.java`
- Test: `src/test/java/me/roinujnosde/titansbattle/clans/RemoteClanRefTest.java`

**Interfaces:**
- Consumes: nothing
- Produces: `RemoteClanRef(String groupId, long clanId, String tag, String colorTag, String name, String instanceDisplayName)` with getters; `String lockKey()` → `groupId + ":" + clanId`; `equals`/`hashCode` on `groupId` + `clanId`

- [ ] **Step 1: Write the failing test**

```java
package me.roinujnosde.titansbattle.clans;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RemoteClanRefTest {
    @Test
    void lockKeyCombinesGroupIdAndClanId() {
        RemoteClanRef ref = new RemoteClanRef("survival", 42L, "abc", "&cabc", "Alpha", "Survival");
        assertEquals("survival:42", ref.lockKey());
    }

    @Test
    void equalityIgnoresDisplaySnapshots() {
        RemoteClanRef a = new RemoteClanRef("survival", 42L, "abc", "&cabc", "Alpha", "Survival");
        RemoteClanRef b = new RemoteClanRef("survival", 42L, "xyz", "&axyz", "Beta", "Survival");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void differentGroupIdsAreNotEqual() {
        RemoteClanRef a = new RemoteClanRef("survival", 42L, "abc", "abc", "A", "Survival");
        RemoteClanRef b = new RemoteClanRef("oneblock", 42L, "abc", "abc", "A", "OneBlock");
        assertNotEquals(a, b);
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -Dtest=RemoteClanRefTest test`

Expected: FAIL (class not found)

- [ ] **Step 3: Write minimal implementation**

```java
package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.NotNull;
import java.util.Objects;

public final class RemoteClanRef {
    private final String groupId;
    private final long clanId;
    private final String tag;
    private final String colorTag;
    private final String name;
    private final String instanceDisplayName;

    public RemoteClanRef(@NotNull String groupId, long clanId, @NotNull String tag,
                         @NotNull String colorTag, @NotNull String name,
                         @NotNull String instanceDisplayName) {
        this.groupId = groupId;
        this.clanId = clanId;
        this.tag = tag;
        this.colorTag = colorTag;
        this.name = name;
        this.instanceDisplayName = instanceDisplayName;
    }

    public @NotNull String getGroupId() { return groupId; }
    public long getClanId() { return clanId; }
    public @NotNull String getTag() { return tag; }
    public @NotNull String getColorTag() { return colorTag; }
    public @NotNull String getName() { return name; }
    public @NotNull String getInstanceDisplayName() { return instanceDisplayName; }

    public @NotNull String lockKey() {
        return groupId + ":" + clanId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RemoteClanRef)) return false;
        RemoteClanRef that = (RemoteClanRef) o;
        return clanId == that.clanId && groupId.equals(that.groupId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(groupId, clanId);
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -Dtest=RemoteClanRefTest test`

Expected: PASS

- [ ] **Step 5: Commit** (only if user requested commits)

```bash
git add src/main/java/me/roinujnosde/titansbattle/clans/RemoteClanRef.java src/test/java/me/roinujnosde/titansbattle/clans/RemoteClanRefTest.java
git commit -m "feat: add RemoteClanRef domain model for multi-instance clans"
```

---
