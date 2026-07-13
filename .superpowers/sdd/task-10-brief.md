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

### Task 10: Placeholders

**Files:**
- Modify: `src/main/java/me/roinujnosde/titansbattle/hooks/papi/TBExpansion.java`
- Modify: `src/test/java/me/roinujnosde/titansbattle/hooks/papi/TBExpansionPlaceholderTest.java`

**Placeholders:**

| Identifier | Source |
|------------|--------|
| `selected_clan_name` | `store.getValidated` → name |
| `selected_clan_tag` | tag |
| `selected_clan_color_tag` | colorTag |
| `selected_clan_group` | instanceDisplayName |

Also change `player_group_name` to prefer selected clan name when store present (so scoreboards match competition identity).

- [ ] **Step 1: Extend existing placeholder tests with new cases (mock store on plugin if needed)**

- [ ] **Step 2–4: Implement switch cases; run `TBExpansionPlaceholderTest`**

- [ ] **Step 5: Commit** (if requested)

```bash
git commit -m "feat: add placeholders for selected multi-instance clan"
```

---
