# Review Package Task 3
Base: 60763ac6109e4059e0dcd51671097ee24da5e399
Head: f99fda32ae1f36475bfd9309fd3ef267fd48943a

## Commits
f99fda3 feat: query player clans across SimpleClans instance databases

## Stat
 .../titansbattle/clans/ClanInstanceQuery.java      | 70 +++++++++++++++++++++
 .../titansbattle/clans/ClanInstanceRegistry.java   | 71 ++++++++++++++++++++++
 .../clans/ClanInstanceRegistryTest.java            | 49 +++++++++++++++
 3 files changed, 190 insertions(+)

## Diff
```diff
diff --git a/src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceQuery.java b/src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceQuery.java
new file mode 100644
index 0000000..e0f7c45
--- /dev/null
+++ b/src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceQuery.java
@@ -0,0 +1,70 @@
+package me.roinujnosde.titansbattle.clans;
+
+import org.jetbrains.annotations.NotNull;
+import org.jetbrains.annotations.Nullable;
+
+import java.sql.Connection;
+import java.sql.DriverManager;
+import java.sql.PreparedStatement;
+import java.sql.ResultSet;
+import java.sql.SQLException;
+import java.util.ArrayList;
+import java.util.List;
+import java.util.UUID;
+
+final class ClanInstanceQuery {
+
+    private ClanInstanceQuery() {
+    }
+
+    static @NotNull String jdbcUrl(@NotNull ClanInstanceDefinition def) {
+        return "jdbc:mysql://" + def.getHost() + ":" + def.getPort() + "/" + def.getDatabase()
+               + "?useSSL=false&allowPublicKeyRetrieval=true";
+    }
+
+    static @NotNull String sql(@NotNull String tablePrefix, boolean filterByClanId) {
+        String query = "SELECT c.id, c.tag, c.color_tag, c.name"
+                       + " FROM `" + tablePrefix + "players` p"
+                       + " INNER JOIN `" + tablePrefix + "clans` c ON p.tag = c.tag"
+                       + " WHERE p.uuid = ?"
+                       + " AND p.tag IS NOT NULL"
+                       + " AND p.tag <> ''";
+        if (filterByClanId) {
+            query += " AND c.id = ?";
+        }
+        return query;
+    }
+
+    static @NotNull List<RemoteClanRef> query(@NotNull ClanInstanceDefinition def,
+                                              @NotNull UUID playerUuid,
+                                              @Nullable Long clanId) throws SQLException {
+        boolean filterByClanId = clanId != null;
+        String url = jdbcUrl(def);
+        List<RemoteClanRef> clans = new ArrayList<>();
+        try (Connection connection = DriverManager.getConnection(url, def.getUsername(), def.getPassword());
+             PreparedStatement statement = connection.prepareStatement(sql(def.getTablePrefix(), filterByClanId))) {
+            statement.setString(1, playerUuid.toString());
+            if (filterByClanId) {
+                statement.setLong(2, clanId);
+            }
+            try (ResultSet resultSet = statement.executeQuery()) {
+                while (resultSet.next()) {
+                    clans.add(mapRow(resultSet, def));
+                }
+            }
+        }
+        return clans;
+    }
+
+    static @NotNull RemoteClanRef mapRow(@NotNull ResultSet resultSet,
+                                         @NotNull ClanInstanceDefinition def) throws SQLException {
+        return new RemoteClanRef(
+                def.getGroupId(),
+                resultSet.getLong("id"),
+                resultSet.getString("tag"),
+                resultSet.getString("color_tag"),
+                resultSet.getString("name"),
+                def.getDisplayName()
+        );
+    }
+}
diff --git a/src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistry.java b/src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistry.java
new file mode 100644
index 0000000..36af341
--- /dev/null
+++ b/src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistry.java
@@ -0,0 +1,71 @@
+package me.roinujnosde.titansbattle.clans;
+
+import org.jetbrains.annotations.NotNull;
+
+import java.util.ArrayList;
+import java.util.List;
+import java.util.Optional;
+import java.util.UUID;
+import java.util.function.Consumer;
+import java.util.logging.Logger;
+
+public final class ClanInstanceRegistry {
+
+    @FunctionalInterface
+    public interface ClanSqlExecutor {
+        @NotNull List<RemoteClanRef> query(@NotNull ClanInstanceDefinition def, @NotNull UUID uuid) throws Exception;
+    }
+
+    private final List<ClanInstanceDefinition> instances;
+    private final ClanSqlExecutor executor;
+    private final Consumer<String> log;
+
+    ClanInstanceRegistry(@NotNull List<ClanInstanceDefinition> instances,
+                         @NotNull ClanSqlExecutor executor,
+                         @NotNull Consumer<String> log) {
+        this.instances = List.copyOf(instances);
+        this.executor = executor;
+        this.log = log;
+    }
+
+    public static @NotNull ClanInstanceRegistry create(@NotNull List<ClanInstanceDefinition> instances,
+                                                       @NotNull Logger logger) {
+        ClanSqlExecutor executor = (def, uuid) -> ClanInstanceQuery.query(def, uuid, null);
+        return new ClanInstanceRegistry(instances, executor, msg -> logger.warning(msg));
+    }
+
+    public @NotNull List<RemoteClanRef> listClans(@NotNull UUID playerUuid) {
+        List<RemoteClanRef> merged = new ArrayList<>();
+        for (ClanInstanceDefinition instance : instances) {
+            try {
+                merged.addAll(executor.query(instance, playerUuid));
+            } catch (Exception ex) {
+                log.accept("Failed to query clan instance '" + instance.getGroupId() + "': " + ex.getMessage());
+            }
+        }
+        return merged;
+    }
+
+    public boolean isMember(@NotNull UUID playerUuid, @NotNull String groupId, long clanId) {
+        return findClan(playerUuid, groupId, clanId).isPresent();
+    }
+
+    public @NotNull Optional<RemoteClanRef> findClan(@NotNull UUID playerUuid,
+                                                     @NotNull String groupId,
+                                                     long clanId) {
+        for (ClanInstanceDefinition instance : instances) {
+            if (!instance.getGroupId().equals(groupId)) {
+                continue;
+            }
+            try {
+                return executor.query(instance, playerUuid).stream()
+                        .filter(clan -> clan.getClanId() == clanId)
+                        .findFirst();
+            } catch (Exception ex) {
+                log.accept("Failed to query clan instance '" + instance.getGroupId() + "': " + ex.getMessage());
+                return Optional.empty();
+            }
+        }
+        return Optional.empty();
+    }
+}
diff --git a/src/test/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistryTest.java b/src/test/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistryTest.java
new file mode 100644
index 0000000..4947f4c
--- /dev/null
+++ b/src/test/java/me/roinujnosde/titansbattle/clans/ClanInstanceRegistryTest.java
@@ -0,0 +1,49 @@
+package me.roinujnosde.titansbattle.clans;
+
+import org.junit.jupiter.api.Test;
+import java.util.*;
+import java.util.UUID;
+import static org.junit.jupiter.api.Assertions.*;
+
+class ClanInstanceRegistryTest {
+    @Test
+    void mergesClansFromAllInstancesAndSkipsFailures() {
+        ClanInstanceDefinition survival = def("survival", "Survival");
+        ClanInstanceDefinition oneblock = def("oneblock", "OneBlock");
+        ClanInstanceDefinition broken = def("broken", "Broken");
+
+        ClanInstanceRegistry.ClanSqlExecutor executor = (def, uuid) -> {
+            if (def.getGroupId().equals("broken")) {
+                throw new RuntimeException("db down");
+            }
+            if (def.getGroupId().equals("survival")) {
+                return List.of(new RemoteClanRef("survival", 1L, "sv", "sv", "SurvClan", "Survival"));
+            }
+            return List.of(new RemoteClanRef("oneblock", 9L, "ob", "ob", "OBClan", "OneBlock"));
+        };
+
+        ClanInstanceRegistry registry = new ClanInstanceRegistry(
+                List.of(survival, oneblock, broken), executor, msg -> {});
+
+        List<RemoteClanRef> clans = registry.listClans(UUID.randomUUID());
+        assertEquals(2, clans.size());
+        assertTrue(clans.stream().anyMatch(c -> c.getGroupId().equals("survival")));
+        assertTrue(clans.stream().anyMatch(c -> c.getGroupId().equals("oneblock")));
+    }
+
+    @Test
+    void isMemberChecksSpecificClan() {
+        ClanInstanceDefinition survival = def("survival", "Survival");
+        ClanInstanceRegistry.ClanSqlExecutor executor = (def, uuid) ->
+                List.of(new RemoteClanRef("survival", 1L, "sv", "sv", "SurvClan", "Survival"));
+        ClanInstanceRegistry registry = new ClanInstanceRegistry(List.of(survival), executor, msg -> {});
+        UUID player = UUID.randomUUID();
+        assertTrue(registry.isMember(player, "survival", 1L));
+        assertFalse(registry.isMember(player, "survival", 2L));
+        assertFalse(registry.isMember(player, "oneblock", 1L));
+    }
+
+    private static ClanInstanceDefinition def(String id, String name) {
+        return new ClanInstanceDefinition(id, name, "sc_", "localhost", 3306, "db", "u", "p");
+    }
+}

```
