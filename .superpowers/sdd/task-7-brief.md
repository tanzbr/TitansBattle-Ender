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

### Task 7: Chest GUI + `/tb clan` command

**Files:**
- Create: `src/main/java/me/roinujnosde/titansbattle/clans/ClanSelectMenu.java`
- Create: `src/main/java/me/roinujnosde/titansbattle/listeners/ClanSelectMenuListener.java`
- Modify: `src/main/java/me/roinujnosde/titansbattle/commands/TBCommands.java`
- Modify: `src/main/java/me/roinujnosde/titansbattle/managers/ListenerManager.java` (register listener)
- Modify: `src/main/resources/plugin.yml` — add `titansbattle.clan` under `titansbattle.player` children
- Modify: language files — menu titles, empty list, selected confirm
- Test: `src/test/java/me/roinujnosde/titansbattle/clans/ClanSelectMenuTest.java` (item naming / slot mapping without Bukkit if possible)

**Interfaces:**
- Consumes: `ClanInstanceRegistry.listClans`, `SelectedClanStore`
- Produces: `ClanSelectMenu.open(Player)` async fetch then sync open; inventory holder class identifying the menu; click → `store.set` + close

Command:

```java
@Subcommand("clan|selectclan")
@CommandPermission("titansbattle.clan")
@Description("...")
public void selectClan(Player sender) {
    plugin.getClanSelectMenu().open(sender);
}
```

GUI: size 27; title from language; each clan = PAPER or BANNER named `&a[{display}] &f{tag}` lore: name, groupId, selected marker.

- [ ] **Step 1: Write test for building display lines / slot→ref map from a list of `RemoteClanRef`**

```java
@Test
void mapsSlotsToClansInOrder() {
    List<RemoteClanRef> clans = List.of(
        new RemoteClanRef("survival", 1L, "a", "a", "A", "Survival"),
        new RemoteClanRef("oneblock", 2L, "b", "b", "B", "OneBlock"));
    Map<Integer, RemoteClanRef> map = ClanSelectMenu.mapSlots(clans);
    assertEquals("survival", map.get(0).getGroupId());
    assertEquals("oneblock", map.get(1).getGroupId());
}
```

- [ ] **Step 2–4: Implement menu, listener, command, languages, register listener**

Async pattern:

```java
Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
    List<RemoteClanRef> clans = registry.listClans(player.getUniqueId());
    Bukkit.getScheduler().runTask(plugin, () -> openInventory(player, clans));
});
```

- [ ] **Step 5: Commit** (if requested)

```bash
git commit -m "feat: add /tb clan chest menu for multi-instance clan selection"
```

---
