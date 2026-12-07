# Review Package Task 1
Base: f1ed1368c8604e7f5e020d484a347b4cbc66f93f
Head: d0ab0f4dd270570895f3f3084d9108d10215d6ea

## Commits
d0ab0f4 feat: add RemoteClanRef domain model for multi-instance clans


## Stat
 .../titansbattle/clans/RemoteClanRef.java          | 48 ++++++++++++++++++++++
 .../titansbattle/clans/RemoteClanRefTest.java      | 27 ++++++++++++
 2 files changed, 75 insertions(+)


## Diff
```diff
diff --git a/src/main/java/me/roinujnosde/titansbattle/clans/RemoteClanRef.java b/src/main/java/me/roinujnosde/titansbattle/clans/RemoteClanRef.java
new file mode 100644
index 0000000..1fe5659
--- /dev/null
+++ b/src/main/java/me/roinujnosde/titansbattle/clans/RemoteClanRef.java
@@ -0,0 +1,48 @@
+package me.roinujnosde.titansbattle.clans;
+
+import org.jetbrains.annotations.NotNull;
+import java.util.Objects;
+
+public final class RemoteClanRef {
+    private final String groupId;
+    private final long clanId;
+    private final String tag;
+    private final String colorTag;
+    private final String name;
+    private final String instanceDisplayName;
+
+    public RemoteClanRef(@NotNull String groupId, long clanId, @NotNull String tag,
+                         @NotNull String colorTag, @NotNull String name,
+                         @NotNull String instanceDisplayName) {
+        this.groupId = groupId;
+        this.clanId = clanId;
+        this.tag = tag;
+        this.colorTag = colorTag;
+        this.name = name;
+        this.instanceDisplayName = instanceDisplayName;
+    }
+
+    public @NotNull String getGroupId() { return groupId; }
+    public long getClanId() { return clanId; }
+    public @NotNull String getTag() { return tag; }
+    public @NotNull String getColorTag() { return colorTag; }
+    public @NotNull String getName() { return name; }
+    public @NotNull String getInstanceDisplayName() { return instanceDisplayName; }
+
+    public @NotNull String lockKey() {
+        return groupId + ":" + clanId;
+    }
+
+    @Override
+    public boolean equals(Object o) {
+        if (this == o) return true;
+        if (!(o instanceof RemoteClanRef)) return false;
+        RemoteClanRef that = (RemoteClanRef) o;
+        return clanId == that.clanId && groupId.equals(that.groupId);
+    }
+
+    @Override
+    public int hashCode() {
+        return Objects.hash(groupId, clanId);
+    }
+}
diff --git a/src/test/java/me/roinujnosde/titansbattle/clans/RemoteClanRefTest.java b/src/test/java/me/roinujnosde/titansbattle/clans/RemoteClanRefTest.java
new file mode 100644
index 0000000..dbb3c50
--- /dev/null
+++ b/src/test/java/me/roinujnosde/titansbattle/clans/RemoteClanRefTest.java
@@ -0,0 +1,27 @@
+package me.roinujnosde.titansbattle.clans;
+
+import org.junit.jupiter.api.Test;
+import static org.junit.jupiter.api.Assertions.*;
+
+class RemoteClanRefTest {
+    @Test
+    void lockKeyCombinesGroupIdAndClanId() {
+        RemoteClanRef ref = new RemoteClanRef("survival", 42L, "abc", "&cabc", "Alpha", "Survival");
+        assertEquals("survival:42", ref.lockKey());
+    }
+
+    @Test
+    void equalityIgnoresDisplaySnapshots() {
+        RemoteClanRef a = new RemoteClanRef("survival", 42L, "abc", "&cabc", "Alpha", "Survival");
+        RemoteClanRef b = new RemoteClanRef("survival", 42L, "xyz", "&axyz", "Beta", "Survival");
+        assertEquals(a, b);
+        assertEquals(a.hashCode(), b.hashCode());
+    }
+
+    @Test
+    void differentGroupIdsAreNotEqual() {
+        RemoteClanRef a = new RemoteClanRef("survival", 42L, "abc", "abc", "A", "Survival");
+        RemoteClanRef b = new RemoteClanRef("oneblock", 42L, "abc", "abc", "A", "OneBlock");
+        assertNotEquals(a, b);
+    }
+}

```
