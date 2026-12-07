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

### Task 11: Wire-up, reload, smoke verification

**Files:**
- Modify: `TitansBattle.java` — init order: ConfigManager → DatabaseManager → SelectedClanStore.setup → ClanInstanceRegistry → SelectedClanGroupManager → menus/listeners/bridge
- Modify: reload command path to rebuild registry from config
- Ensure getters: `getSelectedClanStore()`, `getClanInstanceRegistry()`, `getLeaguePointsBridge()`, `getClanSelectMenu()`

- [ ] **Step 1: Manual checklist as automated smoke where possible**

Run full suite:

```bash
mvn -q test
```

Expected: all tests PASS

- [ ] **Step 2: Grep confirmations**

```bash
rg "clanleague addevent" src/
rg "SelectedClan" src/main/java
```

Expected: no `clanleague addevent`; SelectedClan classes present.

- [ ] **Step 3: Commit** (if requested)

```bash
git commit -m "feat: wire multi-clan selection, league bridge, and chat on enable"
```

---

## Spec coverage checklist

| Spec requirement | Task |
|------------------|------|
| Configure MySQL per instance group | 2, 3 |
| Persist selected clan | 4 |
| Chest GUI `/tb clan` | 7 |
| Block groupMode join without selection | 5, 6 |
| ClanLeague API scoring | 8 |
| `@` clan chat server-wide | 9 |
| Placeholders name/tag/color_tag (+ group) | 10 |
| Auto-clear invalid selection | 4, 6 |
| Clan-lock `groupId:clanId` | 1, 5 (`getId()` = lockKey) |
| No console fallback | 8 |
| Skip failing instance DBs | 3 |

## Self-review notes

- Types consistent: `RemoteClanRef` → store → `SelectedClanGroup.getRemoteClanRef()` → `LeagueClanRef`.
- No TBD placeholders left in tasks.
- `deleteGroups` becomes a no-op disband under selected clans (acceptable per non-goals / event-core server).
- ClanLeague must be `mvn install`ed locally before TitansBattle compiles Task 8+.
