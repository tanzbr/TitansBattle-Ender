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

### Task 2: Config — load `clan-instances`

**Files:**
- Create: `src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceDefinition.java`
- Modify: `src/main/java/me/roinujnosde/titansbattle/managers/ConfigManager.java`
- Modify: `src/main/resources/config.yml`
- Test: `src/test/java/me/roinujnosde/titansbattle/managers/ConfigManagerClanInstancesTest.java`

**Interfaces:**
- Consumes: Bukkit `YamlConfiguration` / `ConfigurationSection`
- Produces: `ClanInstanceDefinition` fields: `groupId`, `displayName`, `tablePrefix`, `host`, `port`, `database`, `username`, `password`; `ConfigManager.getClanInstances()` → `List<ClanInstanceDefinition>`

- [ ] **Step 1: Write the failing test**

```java
package me.roinujnosde.titansbattle.managers;

import me.roinujnosde.titansbattle.clans.ClanInstanceDefinition;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ConfigManagerClanInstancesTest {
    @Test
    void loadsClanInstancesFromConfig() throws Exception {
        ConfigManager manager = new ConfigManager();
        YamlConfiguration config = new YamlConfiguration();
        config.set("clan-instances.survival.display-name", "Survival");
        config.set("clan-instances.survival.table-prefix", "sc_");
        config.set("clan-instances.survival.mysql.host", "db.example");
        config.set("clan-instances.survival.mysql.port", 3307);
        config.set("clan-instances.survival.mysql.database", "sc_survival");
        config.set("clan-instances.survival.mysql.username", "ro");
        config.set("clan-instances.survival.mysql.password", "secret");
        config.set("clan-instances.oneblock.display-name", "OneBlock");
        config.set("clan-instances.oneblock.table-prefix", "sc_");
        config.set("clan-instances.oneblock.mysql.host", "localhost");
        config.set("clan-instances.oneblock.mysql.port", 3306);
        config.set("clan-instances.oneblock.mysql.database", "sc_oneblock");
        config.set("clan-instances.oneblock.mysql.username", "ro");
        config.set("clan-instances.oneblock.mysql.password", "");
        Field field = ConfigManager.class.getDeclaredField("config");
        field.setAccessible(true);
        field.set(manager, config);
        manager.loadClanInstances(); // package-visible or public method called from load()

        List<ClanInstanceDefinition> list = manager.getClanInstances();
        assertEquals(2, list.size());
        ClanInstanceDefinition survival = list.stream().filter(i -> i.getGroupId().equals("survival")).findFirst().orElseThrow();
        assertEquals("Survival", survival.getDisplayName());
        assertEquals("sc_", survival.getTablePrefix());
        assertEquals("db.example", survival.getHost());
        assertEquals(3307, survival.getPort());
        assertEquals("sc_survival", survival.getDatabase());
        assertEquals("ro", survival.getUsername());
        assertEquals("secret", survival.getPassword());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -Dtest=ConfigManagerClanInstancesTest test`

Expected: FAIL

- [ ] **Step 3: Implement `ClanInstanceDefinition` + `ConfigManager` loading**

Add to `config.yml`:

```yaml
# Read-only SimpleClans MySQL per instance group (event/core server)
clan-instances:
  # survival:
  #   display-name: "Survival"
  #   table-prefix: "sc_"
  #   mysql:
  #     host: localhost
  #     port: 3306
  #     database: simpleclans_survival
  #     username: titansbattle_ro
  #     password: ""
  # oneblock:
  #   display-name: "OneBlock"
  #   table-prefix: "sc_"
  #   mysql:
  #     host: localhost
  #     port: 3306
  #     database: simpleclans_oneblock
  #     username: titansbattle_ro
  #     password: ""
```

In `ConfigManager.load()`, call `loadClanInstances()`. Parse `clan-instances` section keys as `groupId`; defaults: `table-prefix=sc_`, `port=3306`, empty strings for missing credentials.

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -Dtest=ConfigManagerClanInstancesTest test`

Expected: PASS

- [ ] **Step 5: Commit** (if requested)

```bash
git add src/main/java/me/roinujnosde/titansbattle/clans/ClanInstanceDefinition.java src/main/java/me/roinujnosde/titansbattle/managers/ConfigManager.java src/main/resources/config.yml src/test/java/me/roinujnosde/titansbattle/managers/ConfigManagerClanInstancesTest.java
git commit -m "feat: load clan-instances MySQL config for multi-group clans"
```

---
