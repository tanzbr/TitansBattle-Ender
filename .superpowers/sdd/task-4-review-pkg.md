# Review Package Task 4
Base: f99fda32ae1f36475bfd9309fd3ef267fd48943a
Head: 96fbac501e37fb1062bd134cf9993bdd78037b3b

## Commits
96fbac5 feat: persist and validate selected clan in TitansBattle DB

## Stat
 .../titansbattle/clans/SelectedClanRepository.java |  20 +++
 .../titansbattle/clans/SelectedClanStore.java      |  65 +++++++++
 .../titansbattle/managers/DatabaseManager.java     |   9 ++
 .../managers/JdbcSelectedClanRepository.java       | 145 +++++++++++++++++++++
 .../titansbattle/clans/SelectedClanStoreTest.java  |  97 ++++++++++++++
 5 files changed, 336 insertions(+)

## Diff
```diff
diff --git a/src/main/java/me/roinujnosde/titansbattle/clans/SelectedClanRepository.java b/src/main/java/me/roinujnosde/titansbattle/clans/SelectedClanRepository.java
new file mode 100644
index 0000000..4f96203
--- /dev/null
+++ b/src/main/java/me/roinujnosde/titansbattle/clans/SelectedClanRepository.java
@@ -0,0 +1,20 @@
+package me.roinujnosde.titansbattle.clans;
+
+import org.jetbrains.annotations.NotNull;
+
+import java.util.Map;
+import java.util.Optional;
+import java.util.UUID;
+
+public interface SelectedClanRepository {
+
+    void createTable();
+
+    @NotNull Map<UUID, RemoteClanRef> loadAll();
+
+    @NotNull Optional<RemoteClanRef> find(@NotNull UUID playerUuid);
+
+    void save(@NotNull UUID playerUuid, @NotNull RemoteClanRef ref);
+
+    void delete(@NotNull UUID playerUuid);
+}
diff --git a/src/main/java/me/roinujnosde/titansbattle/clans/SelectedClanStore.java b/src/main/java/me/roinujnosde/titansbattle/clans/SelectedClanStore.java
new file mode 100644
index 0000000..b1734c6
--- /dev/null
+++ b/src/main/java/me/roinujnosde/titansbattle/clans/SelectedClanStore.java
@@ -0,0 +1,65 @@
+package me.roinujnosde.titansbattle.clans;
+
+import org.jetbrains.annotations.NotNull;
+import org.jetbrains.annotations.Nullable;
+
+import java.util.Collection;
+import java.util.Collections;
+import java.util.Map;
+import java.util.Optional;
+import java.util.UUID;
+import java.util.concurrent.ConcurrentHashMap;
+
+public final class SelectedClanStore {
+
+    private final SelectedClanRepository repository;
+    private ClanInstanceRegistry registry;
+    private final Map<UUID, RemoteClanRef> cache = new ConcurrentHashMap<>();
+
+    public SelectedClanStore(@NotNull SelectedClanRepository repository,
+                             @Nullable ClanInstanceRegistry registry) {
+        this.repository = repository;
+        this.registry = registry;
+    }
+
+    public void setClanInstanceRegistry(@Nullable ClanInstanceRegistry registry) {
+        this.registry = registry;
+    }
+
+    public void setup() {
+        repository.createTable();
+        cache.clear();
+        cache.putAll(repository.loadAll());
+    }
+
+    public @NotNull Optional<RemoteClanRef> get(@NotNull UUID playerUuid) {
+        return Optional.ofNullable(cache.get(playerUuid));
+    }
+
+    public @NotNull Optional<RemoteClanRef> getValidated(@NotNull UUID playerUuid) {
+        Optional<RemoteClanRef> selection = get(playerUuid);
+        if (selection.isEmpty()) {
+            return Optional.empty();
+        }
+        RemoteClanRef ref = selection.get();
+        if (registry == null || !registry.isMember(playerUuid, ref.getGroupId(), ref.getClanId())) {
+            clear(playerUuid);
+            return Optional.empty();
+        }
+        return selection;
+    }
+
+    public void set(@NotNull UUID playerUuid, @NotNull RemoteClanRef ref) {
+        repository.save(playerUuid, ref);
+        cache.put(playerUuid, ref);
+    }
+
+    public void clear(@NotNull UUID playerUuid) {
+        repository.delete(playerUuid);
+        cache.remove(playerUuid);
+    }
+
+    public @NotNull Collection<RemoteClanRef> getAllCachedSelections() {
+        return Collections.unmodifiableCollection(cache.values());
+    }
+}
diff --git a/src/main/java/me/roinujnosde/titansbattle/managers/DatabaseManager.java b/src/main/java/me/roinujnosde/titansbattle/managers/DatabaseManager.java
index 06265ff..e913ca1 100644
--- a/src/main/java/me/roinujnosde/titansbattle/managers/DatabaseManager.java
+++ b/src/main/java/me/roinujnosde/titansbattle/managers/DatabaseManager.java
@@ -23,12 +23,13 @@
  */
 package me.roinujnosde.titansbattle.managers;
 
 import com.google.gson.Gson;
 import com.google.gson.JsonArray;
 import me.roinujnosde.titansbattle.TitansBattle;
+import me.roinujnosde.titansbattle.clans.SelectedClanStore;
 import me.roinujnosde.titansbattle.types.GameConfiguration;
 import me.roinujnosde.titansbattle.types.GroupData;
 import me.roinujnosde.titansbattle.types.Warrior;
 import me.roinujnosde.titansbattle.types.Winners;
 import me.roinujnosde.titansbattle.utils.Helper;
 import org.bukkit.Bukkit;
@@ -70,12 +71,13 @@ public class DatabaseManager {
 
     private final Map<String, GroupData> groups = new HashMap<>();
     private final Map<UUID, Warrior> warriors = new HashMap<>();
     private final List<Winners> winners = new ArrayList<>();
 
     private ClanLockManager clanLockManager;
+    private SelectedClanStore selectedClanStore;
 
     private enum CountType {
         KILLS, DEATHS, VICTORIES, DEFEATS
     }
 
     private enum WinnerType {
@@ -134,12 +136,15 @@ public class DatabaseManager {
             plugin.debug("Error while creating the tables: " + ex.getMessage(), false);
         }
 
         // Setup clan lock history table
         clanLockManager = new ClanLockManager(plugin, this);
         clanLockManager.setup();
+
+        selectedClanStore = new SelectedClanStore(new JdbcSelectedClanRepository(plugin, this), null);
+        selectedClanStore.setup();
     }
 
     private void start() throws SQLException {
         ConfigManager cm = plugin.getConfigManager();
         String database = cm.getSqlDatabase();
         if (cm.isSqlUseMysql()) {
@@ -163,12 +168,16 @@ public class DatabaseManager {
     }
 
     public ClanLockManager getClanLockManager() {
         return clanLockManager;
     }
 
+    public SelectedClanStore getSelectedClanStore() {
+        return selectedClanStore;
+    }
+
     public void close() {
         if (connection == null) {
             return;
         }
         try {
             if (connection.isClosed()) {
diff --git a/src/main/java/me/roinujnosde/titansbattle/managers/JdbcSelectedClanRepository.java b/src/main/java/me/roinujnosde/titansbattle/managers/JdbcSelectedClanRepository.java
new file mode 100644
index 0000000..80c23f7
--- /dev/null
+++ b/src/main/java/me/roinujnosde/titansbattle/managers/JdbcSelectedClanRepository.java
@@ -0,0 +1,145 @@
+package me.roinujnosde.titansbattle.managers;
+
+import me.roinujnosde.titansbattle.TitansBattle;
+import me.roinujnosde.titansbattle.clans.RemoteClanRef;
+import me.roinujnosde.titansbattle.clans.SelectedClanRepository;
+import org.jetbrains.annotations.NotNull;
+
+import java.sql.Connection;
+import java.sql.PreparedStatement;
+import java.sql.ResultSet;
+import java.sql.SQLException;
+import java.sql.Statement;
+import java.util.HashMap;
+import java.util.Map;
+import java.util.Optional;
+import java.util.UUID;
+
+public final class JdbcSelectedClanRepository implements SelectedClanRepository {
+
+    private static final String CREATE_TABLE_SQL =
+            "CREATE TABLE IF NOT EXISTS tb_selected_clan ("
+                    + "uuid VARCHAR(36) NOT NULL PRIMARY KEY,"
+                    + "group_id VARCHAR(64) NOT NULL,"
+                    + "clan_id BIGINT NOT NULL,"
+                    + "clan_tag VARCHAR(25) NOT NULL,"
+                    + "clan_name VARCHAR(100) NOT NULL,"
+                    + "color_tag VARCHAR(255) NOT NULL,"
+                    + "updated_at BIGINT NOT NULL);";
+
+    private final TitansBattle plugin;
+    private final DatabaseManager databaseManager;
+
+    public JdbcSelectedClanRepository(@NotNull TitansBattle plugin, @NotNull DatabaseManager databaseManager) {
+        this.plugin = plugin;
+        this.databaseManager = databaseManager;
+    }
+
+    @Override
+    public void createTable() {
+        try (Statement statement = getConnection().createStatement()) {
+            statement.execute(CREATE_TABLE_SQL);
+        } catch (SQLException ex) {
+            plugin.debug("Error while creating tb_selected_clan table: " + ex.getMessage(), false);
+        }
+    }
+
+    @Override
+    public @NotNull Map<UUID, RemoteClanRef> loadAll() {
+        Map<UUID, RemoteClanRef> loaded = new HashMap<>();
+        String sql = "SELECT uuid, group_id, clan_id, clan_tag, clan_name, color_tag FROM tb_selected_clan;";
+        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
+            ResultSet rs = statement.executeQuery();
+            while (rs.next()) {
+                UUID uuid = UUID.fromString(rs.getString("uuid"));
+                loaded.put(uuid, mapRow(rs));
+            }
+        } catch (SQLException ex) {
+            plugin.debug("Error while loading selected clans: " + ex.getMessage(), false);
+        }
+        return loaded;
+    }
+
+    @Override
+    public @NotNull Optional<RemoteClanRef> find(@NotNull UUID playerUuid) {
+        String sql = "SELECT group_id, clan_id, clan_tag, clan_name, color_tag FROM tb_selected_clan WHERE uuid = ?;";
+        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
+            statement.setString(1, playerUuid.toString());
+            ResultSet rs = statement.executeQuery();
+            if (rs.next()) {
+                return Optional.of(mapRow(rs));
+            }
+        } catch (SQLException ex) {
+            plugin.debug("Error while finding selected clan: " + ex.getMessage(), false);
+        }
+        return Optional.empty();
+    }
+
+    @Override
+    public void save(@NotNull UUID playerUuid, @NotNull RemoteClanRef ref) {
+        long updatedAt = System.currentTimeMillis();
+        String update = "UPDATE tb_selected_clan SET group_id = ?, clan_id = ?, clan_tag = ?,"
+                + " clan_name = ?, color_tag = ?, updated_at = ? WHERE uuid = ?;";
+        try (PreparedStatement statement = getConnection().prepareStatement(update)) {
+            statement.setString(1, ref.getGroupId());
+            statement.setLong(2, ref.getClanId());
+            statement.setString(3, ref.getTag());
+            statement.setString(4, ref.getName());
+            statement.setString(5, ref.getColorTag());
+            statement.setLong(6, updatedAt);
+            statement.setString(7, playerUuid.toString());
+            if (statement.executeUpdate() > 0) {
+                return;
+            }
+        } catch (SQLException ex) {
+            plugin.debug("Error while updating selected clan: " + ex.getMessage(), false);
+        }
+
+        String insert = "INSERT INTO tb_selected_clan"
+                + " (uuid, group_id, clan_id, clan_tag, clan_name, color_tag, updated_at)"
+                + " VALUES (?, ?, ?, ?, ?, ?, ?);";
+        try (PreparedStatement statement = getConnection().prepareStatement(insert)) {
+            bindRow(statement, playerUuid, ref, updatedAt);
+            statement.executeUpdate();
+        } catch (SQLException ex) {
+            plugin.debug("Error while inserting selected clan: " + ex.getMessage(), false);
+        }
+    }
+
+    @Override
+    public void delete(@NotNull UUID playerUuid) {
+        String sql = "DELETE FROM tb_selected_clan WHERE uuid = ?;";
+        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
+            statement.setString(1, playerUuid.toString());
+            statement.executeUpdate();
+        } catch (SQLException ex) {
+            plugin.debug("Error while deleting selected clan: " + ex.getMessage(), false);
+        }
+    }
+
+    private static void bindRow(PreparedStatement statement, UUID playerUuid, RemoteClanRef ref, long updatedAt)
+            throws SQLException {
+        statement.setString(1, playerUuid.toString());
+        statement.setString(2, ref.getGroupId());
+        statement.setLong(3, ref.getClanId());
+        statement.setString(4, ref.getTag());
+        statement.setString(5, ref.getName());
+        statement.setString(6, ref.getColorTag());
+        statement.setLong(7, updatedAt);
+    }
+
+    private static @NotNull RemoteClanRef mapRow(ResultSet rs) throws SQLException {
+        String groupId = rs.getString("group_id");
+        return new RemoteClanRef(
+                groupId,
+                rs.getLong("clan_id"),
+                rs.getString("clan_tag"),
+                rs.getString("color_tag"),
+                rs.getString("clan_name"),
+                groupId);
+    }
+
+    private Connection getConnection() throws SQLException {
+        return databaseManager.getConnection();
+    }
+}
diff --git a/src/test/java/me/roinujnosde/titansbattle/clans/SelectedClanStoreTest.java b/src/test/java/me/roinujnosde/titansbattle/clans/SelectedClanStoreTest.java
new file mode 100644
index 0000000..7bf17d8
--- /dev/null
+++ b/src/test/java/me/roinujnosde/titansbattle/clans/SelectedClanStoreTest.java
@@ -0,0 +1,97 @@
+package me.roinujnosde.titansbattle.clans;
+
+import org.junit.jupiter.api.Test;
+
+import java.util.HashMap;
+import java.util.Map;
+import java.util.Optional;
+import java.util.UUID;
+
+import static org.junit.jupiter.api.Assertions.*;
+import static org.mockito.Mockito.*;
+
+class SelectedClanStoreTest {
+
+    @Test
+    void getValidatedClearsWhenNotMember() {
+        InMemoryRepo repo = new InMemoryRepo();
+        UUID player = UUID.randomUUID();
+        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
+        repo.save(player, ref);
+        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
+        when(registry.isMember(player, "survival", 1L)).thenReturn(false);
+
+        SelectedClanStore store = new SelectedClanStore(repo, registry);
+        store.setup();
+        assertTrue(store.getValidated(player).isEmpty());
+        assertTrue(store.get(player).isEmpty());
+        assertTrue(repo.find(player).isEmpty());
+    }
+
+    @Test
+    void setAndGetRoundTrip() {
+        InMemoryRepo repo = new InMemoryRepo();
+        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
+        SelectedClanStore store = new SelectedClanStore(repo, registry);
+        UUID player = UUID.randomUUID();
+        RemoteClanRef ref = new RemoteClanRef("oneblock", 9L, "ob", "&cob", "OB", "OneBlock");
+        store.set(player, ref);
+        assertEquals(ref, store.get(player).orElseThrow());
+        assertEquals(ref, repo.find(player).orElseThrow());
+    }
+
+    @Test
+    void clearRemovesFromCacheAndRepository() {
+        InMemoryRepo repo = new InMemoryRepo();
+        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
+        SelectedClanStore store = new SelectedClanStore(repo, registry);
+        UUID player = UUID.randomUUID();
+        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
+        store.set(player, ref);
+        store.clear(player);
+        assertTrue(store.get(player).isEmpty());
+        assertTrue(repo.find(player).isEmpty());
+    }
+
+    @Test
+    void getValidatedReturnsSelectionWhenMember() {
+        InMemoryRepo repo = new InMemoryRepo();
+        UUID player = UUID.randomUUID();
+        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "Surv", "Survival");
+        repo.save(player, ref);
+        ClanInstanceRegistry registry = mock(ClanInstanceRegistry.class);
+        when(registry.isMember(player, "survival", 1L)).thenReturn(true);
+
+        SelectedClanStore store = new SelectedClanStore(repo, registry);
+        store.setup();
+        assertEquals(ref, store.getValidated(player).orElseThrow());
+    }
+
+    private static final class InMemoryRepo implements SelectedClanRepository {
+        private final Map<UUID, RemoteClanRef> data = new HashMap<>();
+
+        @Override
+        public void createTable() {
+        }
+
+        @Override
+        public Map<UUID, RemoteClanRef> loadAll() {
+            return new HashMap<>(data);
+        }
+
+        @Override
+        public Optional<RemoteClanRef> find(UUID playerUuid) {
+            return Optional.ofNullable(data.get(playerUuid));
+        }
+
+        @Override
+        public void save(UUID playerUuid, RemoteClanRef ref) {
+            data.put(playerUuid, ref);
+        }
+
+        @Override
+        public void delete(UUID playerUuid) {
+            data.remove(playerUuid);
+        }
+    }
+}

```
