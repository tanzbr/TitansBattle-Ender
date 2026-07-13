# Review Package Task 2
Base: d0ab0f4dd270570895f3f3084d9108d10215d6ea
Head: 60763ac6109e4059e0dcd51671097ee24da5e399

## Commits
60763ac feat: load clan-instances MySQL config for multi-group clans

## Stat
 .../titansbattle/clans/ClanInstanceDefinition.java | 37 ++++++++++++++++++
 .../titansbattle/managers/ConfigManager.java       | 27 +++++++++++++
 src/main/resources/config.yml                      | 21 ++++++++++
 .../managers/ConfigManagerClanInstancesTest.java   | 45 ++++++++++++++++++++++
 4 files changed, 130 insertions(+)

## Diff
```diff
diff --git a/src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceDefinition.java b/src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceDefinition.java
new file mode 100644
index 0000000..a86c8d4
--- /dev/null
+++ b/src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceDefinition.java
@@ -0,0 +1,37 @@
+package me.roinujnosde.titansbattle.clans;
+
+import org.jetbrains.annotations.NotNull;
+
+public final class ClanInstanceDefinition {
+    private final String groupId;
+    private final String displayName;
+    private final String tablePrefix;
+    private final String host;
+    private final int port;
+    private final String database;
+    private final String username;
+    private final String password;
+
+    public ClanInstanceDefinition(@NotNull String groupId, @NotNull String displayName,
+                                  @NotNull String tablePrefix, @NotNull String host, int port,
+                                  @NotNull String database, @NotNull String username,
+                                  @NotNull String password) {
+        this.groupId = groupId;
+        this.displayName = displayName;
+        this.tablePrefix = tablePrefix;
+        this.host = host;
+        this.port = port;
+        this.database = database;
+        this.username = username;
+        this.password = password;
+    }
+
+    public @NotNull String getGroupId() { return groupId; }
+    public @NotNull String getDisplayName() { return displayName; }
+    public @NotNull String getTablePrefix() { return tablePrefix; }
+    public @NotNull String getHost() { return host; }
+    public int getPort() { return port; }
+    public @NotNull String getDatabase() { return database; }
+    public @NotNull String getUsername() { return username; }
+    public @NotNull String getPassword() { return password; }
+}
diff --git a/src/main/java/me/roinujnosde/titansbattle/managers/ConfigManager.java b/src/main/java/me/roinujnosde/titansbattle/managers/ConfigManager.java
index e4e4b9d..472d117 100644
--- a/src/main/java/me/roinujnosde/titansbattle/managers/ConfigManager.java
+++ b/src/main/java/me/roinujnosde/titansbattle/managers/ConfigManager.java
@@ -17,20 +17,21 @@
  * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
  * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
  * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
  * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
  * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
  * THE SOFTWARE.
  */
 package me.roinujnosde.titansbattle.managers;
 
 import me.roinujnosde.titansbattle.TitansBattle;
+import me.roinujnosde.titansbattle.clans.ClanInstanceDefinition;
 import me.roinujnosde.titansbattle.types.Event;
 import me.roinujnosde.titansbattle.types.Event.Frequency;
 import me.roinujnosde.titansbattle.utils.Helper;
 import org.bukkit.Location;
 import org.bukkit.configuration.ConfigurationSection;
 import org.bukkit.configuration.file.FileConfiguration;
 import org.jetbrains.annotations.NotNull;
 
 import java.util.ArrayList;
 import java.util.List;
@@ -43,20 +44,21 @@ import static java.lang.String.format;
 /**
  *
  * @author RoinujNosde
  */
 public final class ConfigManager {
 
     private final TitansBattle plugin = TitansBattle.getInstance();
     private FileConfiguration config;
 
     private final List<Event> events = new ArrayList<>();
+    private final List<ClanInstanceDefinition> clanInstances = new ArrayList<>();
     private List<UUID> respawn = new ArrayList<>();
     private List<UUID> clearInventory = new ArrayList<>();
 
     public void save() {
         config.set("data.respawn", Helper.uuidListToStringList(respawn));
         config.set("data.clear_inv", Helper.uuidListToStringList(clearInventory));
         plugin.saveConfig();
     }
 
     public void load() {
@@ -78,20 +80,45 @@ public final class ConfigManager {
                         int minute = config.getInt(pathPrefix + id + ".minute");
                         events.add(new Event(game, frequency, day, hour, minute));
                     } catch (IllegalArgumentException ex) {
                         plugin.getLogger().log(Level.SEVERE, format("Invalid event configuration for ID %s: %s", id, ex.getMessage()));
                     }
                 }
             }
         }
         clearInventory = Helper.stringListToUuidList(config.getStringList("data.clear_inv"));
         respawn = Helper.stringListToUuidList(config.getStringList("data.respawn"));
+        loadClanInstances();
+    }
+
+    void loadClanInstances() {
+        clanInstances.clear();
+        ConfigurationSection section = config.getConfigurationSection("clan-instances");
+        if (section == null) {
+            return;
+        }
+        for (String groupId : section.getKeys(false)) {
+            String pathPrefix = "clan-instances." + groupId + ".";
+            String displayName = config.getString(pathPrefix + "display-name", "");
+            String tablePrefix = config.getString(pathPrefix + "table-prefix", "sc_");
+            String host = config.getString(pathPrefix + "mysql.host", "");
+            int port = config.getInt(pathPrefix + "mysql.port", 3306);
+            String database = config.getString(pathPrefix + "mysql.database", "");
+            String username = config.getString(pathPrefix + "mysql.username", "");
+            String password = config.getString(pathPrefix + "mysql.password", "");
+            clanInstances.add(new ClanInstanceDefinition(
+                    groupId, displayName, tablePrefix, host, port, database, username, password));
+        }
+    }
+
+    public List<ClanInstanceDefinition> getClanInstances() {
+        return clanInstances;
     }
 
     public void setGeneralExit(Location generalExit) {
         config.set("destinations.general_exit", generalExit);
     }
 
     public boolean isDebug() {
         return config.getBoolean("debug");
     }
 
diff --git a/src/main/resources/config.yml b/src/main/resources/config.yml
index ae8570c..d8a39b8 100644
--- a/src/main/resources/config.yml
+++ b/src/main/resources/config.yml
@@ -128,14 +128,35 @@ scheduler:
       day: 1
       hour: 18
       minute: 30
     4:
       game: gladiador
       frequency: MONTHLY
       day: 15
       hour: 18
       minute: 30
           
+# Read-only SimpleClans MySQL per instance group (event/core server)
+clan-instances:
+  # survival:
+  #   display-name: "Survival"
+  #   table-prefix: "sc_"
+  #   mysql:
+  #     host: localhost
+  #     port: 3306
+  #     database: simpleclans_survival
+  #     username: titansbattle_ro
+  #     password: ""
+  # oneblock:
+  #   display-name: "OneBlock"
+  #   table-prefix: "sc_"
+  #   mysql:
+  #     host: localhost
+  #     port: 3306
+  #     database: simpleclans_oneblock
+  #     username: titansbattle_ro
+  #     password: ""
+
 #Data used by the plugin, don't edit it.
 data:
     respawn: []
     clear_inv: []
diff --git a/src/test/java/me/roinujnosde/titansbattle/managers/ConfigManagerClanInstancesTest.java b/src/test/java/me/roinujnosde/titansbattle/managers/ConfigManagerClanInstancesTest.java
new file mode 100644
index 0000000..8f2f7fa
--- /dev/null
+++ b/src/test/java/me/roinujnosde/titansbattle/managers/ConfigManagerClanInstancesTest.java
@@ -0,0 +1,45 @@
+package me.roinujnosde.titansbattle.managers;
+
+import me.roinujnosde.titansbattle.clans.ClanInstanceDefinition;
+import org.bukkit.configuration.file.YamlConfiguration;
+import org.junit.jupiter.api.Test;
+import java.lang.reflect.Field;
+import java.util.List;
+import static org.junit.jupiter.api.Assertions.*;
+
+class ConfigManagerClanInstancesTest {
+    @Test
+    void loadsClanInstancesFromConfig() throws Exception {
+        ConfigManager manager = new ConfigManager();
+        YamlConfiguration config = new YamlConfiguration();
+        config.set("clan-instances.survival.display-name", "Survival");
+        config.set("clan-instances.survival.table-prefix", "sc_");
+        config.set("clan-instances.survival.mysql.host", "db.example");
+        config.set("clan-instances.survival.mysql.port", 3307);
+        config.set("clan-instances.survival.mysql.database", "sc_survival");
+        config.set("clan-instances.survival.mysql.username", "ro");
+        config.set("clan-instances.survival.mysql.password", "secret");
+        config.set("clan-instances.oneblock.display-name", "OneBlock");
+        config.set("clan-instances.oneblock.table-prefix", "sc_");
+        config.set("clan-instances.oneblock.mysql.host", "localhost");
+        config.set("clan-instances.oneblock.mysql.port", 3306);
+        config.set("clan-instances.oneblock.mysql.database", "sc_oneblock");
+        config.set("clan-instances.oneblock.mysql.username", "ro");
+        config.set("clan-instances.oneblock.mysql.password", "");
+        Field field = ConfigManager.class.getDeclaredField("config");
+        field.setAccessible(true);
+        field.set(manager, config);
+        manager.loadClanInstances();
+
+        List<ClanInstanceDefinition> list = manager.getClanInstances();
+        assertEquals(2, list.size());
+        ClanInstanceDefinition survival = list.stream().filter(i -> i.getGroupId().equals("survival")).findFirst().orElseThrow();
+        assertEquals("Survival", survival.getDisplayName());
+        assertEquals("sc_", survival.getTablePrefix());
+        assertEquals("db.example", survival.getHost());
+        assertEquals(3307, survival.getPort());
+        assertEquals("sc_survival", survival.getDatabase());
+        assertEquals("ro", survival.getUsername());
+        assertEquals("secret", survival.getPassword());
+    }
+}

```
